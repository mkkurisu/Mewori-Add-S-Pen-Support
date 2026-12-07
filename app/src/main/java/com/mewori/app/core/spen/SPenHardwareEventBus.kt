package com.mewori.app.core.spen

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.runtime.compositionLocalOf
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

val LocalSPenEnabled = compositionLocalOf { true }

data class SPenButtonSignal(
    val isPressed: Boolean,
    val isTouching: Boolean,
    val timestampMillis: Long,
)

data class SPenTelemetry(
    val stylusNear: Boolean = false,
    val stylusTouching: Boolean = false,
    val buttonPressed: Boolean = false,
    val pressure: Float = 0f,
    val lastRawEvent: String = "-",
)

/**
 * Captures raw Android stylus [MotionEvent] and [KeyEvent] signals directly from [MainActivity]
 * so EMR S-Pen side-button presses and hover states are never dropped by Compose wrappers or
 * OEM window decorations.
 */
object SPenHardwareEventBus {

    private val _buttonSignals = MutableSharedFlow<SPenButtonSignal>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val buttonSignals: SharedFlow<SPenButtonSignal> = _buttonSignals.asSharedFlow()

    private val _telemetry = MutableStateFlow(SPenTelemetry())
    val telemetry: StateFlow<SPenTelemetry> = _telemetry.asStateFlow()

    private var lastButtonPressed = false
    private var lastTouching = false
    private val activeWritingScreens = AtomicInteger(0)

    @Volatile
    var isButtonCurrentlyPressed: Boolean = false
        private set

    val isWritingScreenActive: Boolean
        get() = activeWritingScreens.get() > 0

    fun enterWritingScreen() {
        activeWritingScreens.incrementAndGet()
    }

    fun exitWritingScreen() {
        activeWritingScreens.updateAndGet { cur -> if (cur > 0) cur - 1 else 0 }
    }

    private const val STYLUS_BUTTON_MASK =
        MotionEvent.BUTTON_STYLUS_PRIMARY or
            MotionEvent.BUTTON_STYLUS_SECONDARY or
            MotionEvent.BUTTON_SECONDARY

    /**
     * Processes a raw [MotionEvent] for S-Pen telemetry and button signals.
     * @return true if a stylus side-button press/release event should be consumed so system
     * shortcuts (such as Samsung Air Command) do not intercept while inside a writing screen.
     */
    fun onMotionEvent(ev: MotionEvent): Boolean {
        val pointerCount = ev.pointerCount
        val hasStylusTool = (0 until pointerCount).any { i ->
            val t = ev.getToolType(i)
            t == MotionEvent.TOOL_TYPE_STYLUS || t == MotionEvent.TOOL_TYPE_ERASER
        }
        val fromStylusSource = ev.isFromSource(InputDevice.SOURCE_STYLUS)
        val hasStylusActionButton = (ev.actionButton and STYLUS_BUTTON_MASK) != 0
        if (!hasStylusTool && !fromStylusSource && !hasStylusActionButton) return false

        val action = ev.actionMasked
        val btnState = ev.buttonState
        val actionBtn = ev.actionButton
        val toolType = if (pointerCount > 0) ev.getToolType(0) else MotionEvent.TOOL_TYPE_UNKNOWN
        val pressure = if (pointerCount > 0) ev.getPressure(0) else 0f

        val hasEraser = (0 until pointerCount).any {
            ev.getToolType(it) == MotionEvent.TOOL_TYPE_ERASER
        }
        val isTouching = action == MotionEvent.ACTION_DOWN ||
            action == MotionEvent.ACTION_MOVE ||
            action == MotionEvent.ACTION_POINTER_DOWN ||
            action == MotionEvent.ACTION_POINTER_UP
        val stylusNear = action != MotionEvent.ACTION_HOVER_EXIT &&
            action != MotionEvent.ACTION_CANCEL

        val isPressed = when (action) {
            MotionEvent.ACTION_BUTTON_PRESS ->
                (actionBtn and STYLUS_BUTTON_MASK) != 0 || (btnState and STYLUS_BUTTON_MASK) != 0
            MotionEvent.ACTION_BUTTON_RELEASE ->
                (btnState and STYLUS_BUTTON_MASK) != 0 && (actionBtn and STYLUS_BUTTON_MASK) == 0
            MotionEvent.ACTION_HOVER_EXIT,
            MotionEvent.ACTION_CANCEL,
            -> false
            else -> hasEraser || (btnState and STYLUS_BUTTON_MASK) != 0
        }

        isButtonCurrentlyPressed = isPressed

        _telemetry.value = SPenTelemetry(
            stylusNear = stylusNear,
            stylusTouching = isTouching,
            buttonPressed = isPressed,
            pressure = pressure,
            lastRawEvent = "motion act=$action tool=$toolType btn=0x${btnState.toString(16)} abtn=0x${actionBtn.toString(16)}",
        )

        if (isPressed != lastButtonPressed || (isPressed && isTouching != lastTouching)) {
            lastButtonPressed = isPressed
            lastTouching = isTouching
            _buttonSignals.tryEmit(
                SPenButtonSignal(
                    isPressed = isPressed,
                    isTouching = isTouching,
                    timestampMillis = ev.eventTime,
                ),
            )
        } else {
            lastTouching = isTouching
        }

        val isButtonPressOrRelease = action == MotionEvent.ACTION_BUTTON_PRESS ||
            action == MotionEvent.ACTION_BUTTON_RELEASE
        return isWritingScreenActive && isButtonPressOrRelease && hasStylusActionButton
    }

    /**
     * Processes a raw stylus [KeyEvent].
     * @return true when inside a writing screen so the system does not trigger Air Command.
     */
    fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        val isStylusKey = code == KeyEvent.KEYCODE_STYLUS_BUTTON_PRIMARY ||
            code == KeyEvent.KEYCODE_STYLUS_BUTTON_SECONDARY ||
            code == KeyEvent.KEYCODE_STYLUS_BUTTON_TERTIARY ||
            code == KeyEvent.KEYCODE_STYLUS_BUTTON_TAIL
        if (!isStylusKey) return false

        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            lastButtonPressed = true
            isButtonCurrentlyPressed = true
            _telemetry.value = _telemetry.value.copy(
                buttonPressed = true,
                lastRawEvent = "key DOWN code=$code",
            )
            _buttonSignals.tryEmit(
                SPenButtonSignal(
                    isPressed = true,
                    isTouching = lastTouching,
                    timestampMillis = event.eventTime,
                ),
            )
        } else if (event.action == KeyEvent.ACTION_UP) {
            lastButtonPressed = false
            isButtonCurrentlyPressed = false
            _telemetry.value = _telemetry.value.copy(
                buttonPressed = false,
                lastRawEvent = "key UP code=$code",
            )
            _buttonSignals.tryEmit(
                SPenButtonSignal(
                    isPressed = false,
                    isTouching = lastTouching,
                    timestampMillis = event.eventTime,
                ),
            )
        }
        return isWritingScreenActive
    }
}

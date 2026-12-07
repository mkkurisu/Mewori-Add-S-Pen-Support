package com.mewori.app.core.spen

import android.os.Build
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalView

@Composable
fun rememberSPenButtonGestureDetector(
    enabled: Boolean,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    onSinglePress: () -> Unit,
    onDoublePress: () -> Unit,
): SPenButtonGestureDetector {
    val scope = rememberCoroutineScope()
    val currentEnabled by rememberUpdatedState(enabled)
    val currentHoldStart by rememberUpdatedState(onHoldStart)
    val currentHoldEnd by rememberUpdatedState(onHoldEnd)
    val currentSinglePress by rememberUpdatedState(onSinglePress)
    val currentDoublePress by rememberUpdatedState(onDoublePress)

    val detector = remember(scope) {
        SPenButtonGestureDetector(
            scope = scope,
            holdTimeoutMs = 200L,
            doublePressWindowMs = 280L,
            onHoldStart = { if (currentEnabled) currentHoldStart() },
            onHoldEnd = { currentHoldEnd() },
            onSinglePress = { if (currentEnabled) currentSinglePress() },
            onDoublePress = { if (currentEnabled) currentDoublePress() },
        )
    }

    LaunchedEffect(detector, enabled) {
        if (!enabled) return@LaunchedEffect
        SPenHardwareEventBus.buttonSignals.collect { signal ->
            detector.onButtonStateChanged(
                isPressed = signal.isPressed,
                isStylusTouching = signal.isTouching,
            )
        }
    }

    DisposableEffect(detector, enabled) {
        if (!enabled) {
            detector.reset()
        }
        onDispose {
            detector.reset()
        }
    }

    return detector
}

/**
 * Registers the current composition as an active S-Pen writing screen so stylus button
 * presses are intercepted inside Mewori instead of opening Samsung Air Command.
 */
@Composable
fun SPenWritingScreenScope(enabled: Boolean) {
    DisposableEffect(enabled) {
        if (enabled) {
            SPenHardwareEventBus.enterWritingScreen()
        }
        onDispose {
            if (enabled) {
                SPenHardwareEventBus.exitWritingScreen()
            }
        }
    }
}

/**
 * Controls Android 14+ View-level auto-handwriting on the root ComposeView.
 * Disabling it when in-app S-Pen support is active prevents Samsung One UI from drawing a false
 * blue handwriting-to-text cursor line over custom ink canvases and text inputs.
 */
@Composable
fun ConfigureAutoHandwriting(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            view.isAutoHandwritingEnabled = enabled
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                view.isAutoHandwritingEnabled = true
            }
        }
    }
}

fun Modifier.sPenKeyEventHandler(
    enabled: Boolean,
    detector: SPenButtonGestureDetector,
): Modifier {
    if (!enabled) return this
    return onPreviewKeyEvent { keyEvent ->
        val nativeCode = keyEvent.nativeKeyEvent.keyCode
        if (nativeCode == KeyEvent.KEYCODE_STYLUS_BUTTON_PRIMARY ||
            nativeCode == KeyEvent.KEYCODE_STYLUS_BUTTON_SECONDARY
        ) {
            when (keyEvent.type) {
                KeyEventType.KeyDown -> {
                    if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                        detector.onButtonStateChanged(isPressed = true, isStylusTouching = false)
                    }
                    true
                }
                KeyEventType.KeyUp -> {
                    detector.onButtonStateChanged(isPressed = false, isStylusTouching = false)
                    true
                }
                else -> false
            }
        } else {
            false
        }
    }
}

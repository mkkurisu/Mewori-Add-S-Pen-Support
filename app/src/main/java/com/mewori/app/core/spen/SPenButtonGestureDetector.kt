package com.mewori.app.core.spen

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Classifies S-Pen side button interactions into hold, single-press, and double-press gestures.
 *
 * Holding the button past [holdTimeoutMs] (or pressing/holding it as the nib touches the screen)
 * triggers [onHoldStart] until release ([onHoldEnd]). Quick taps within [doublePressWindowMs]
 * resolve to [onDoublePress]; an unfollowed tap resolves to [onSinglePress].
 */
class SPenButtonGestureDetector(
    private val scope: CoroutineScope,
    private val holdTimeoutMs: Long = 280L,
    private val doublePressWindowMs: Long = 300L,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val onHoldStart: () -> Unit,
    private val onHoldEnd: () -> Unit,
    private val onSinglePress: () -> Unit,
    private val onDoublePress: () -> Unit,
) {
    private var isButtonPressed = false
    private var holdActivated = false
    private var clickCount = 0
    private var lastReleaseMillis = 0L
    private var holdJob: Job? = null
    private var singlePressJob: Job? = null

    fun onButtonStateChanged(isPressed: Boolean, isStylusTouching: Boolean) {
        if (isPressed) {
            if (!isButtonPressed) {
                isButtonPressed = true
                holdActivated = false
                holdJob?.cancel()
                if (isStylusTouching) {
                    activateHold()
                } else {
                    holdJob = scope.launch {
                        delay(holdTimeoutMs)
                        if (isButtonPressed && !holdActivated) {
                            activateHold()
                        }
                    }
                }
            } else if (isStylusTouching && !holdActivated) {
                activateHold()
            }
        } else {
            if (!isButtonPressed) return
            isButtonPressed = false
            holdJob?.cancel()
            holdJob = null

            if (holdActivated) {
                holdActivated = false
                clickCount = 0
                onHoldEnd()
            } else {
                val now = nowMillis()
                if (clickCount > 0 && now - lastReleaseMillis <= doublePressWindowMs) {
                    singlePressJob?.cancel()
                    singlePressJob = null
                    clickCount = 0
                    onDoublePress()
                } else {
                    clickCount = 1
                    lastReleaseMillis = now
                    singlePressJob?.cancel()
                    singlePressJob = scope.launch {
                        delay(doublePressWindowMs)
                        clickCount = 0
                        singlePressJob = null
                        onSinglePress()
                    }
                }
            }
        }
    }

    fun onStylusTouchStarted() {
        if (isButtonPressed && !holdActivated) {
            activateHold()
        }
    }

    fun reset() {
        holdJob?.cancel()
        holdJob = null
        singlePressJob?.cancel()
        singlePressJob = null
        clickCount = 0
        isButtonPressed = false
        if (holdActivated) {
            holdActivated = false
            onHoldEnd()
        }
    }

    private fun activateHold() {
        holdJob?.cancel()
        holdJob = null
        singlePressJob?.cancel()
        singlePressJob = null
        clickCount = 0
        holdActivated = true
        onHoldStart()
    }
}

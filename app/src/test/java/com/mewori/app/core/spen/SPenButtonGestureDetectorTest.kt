package com.mewori.app.core.spen

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SPenButtonGestureDetectorTest {

    @Test
    fun holdTimeout_triggersHoldStartAndReleaseTriggersHoldEnd() = runBlocking {
        var holdStarts = 0
        var holdEnds = 0
        var singlePresses = 0
        var doublePresses = 0

        val detector = SPenButtonGestureDetector(
            scope = this,
            holdTimeoutMs = 40L,
            doublePressWindowMs = 60L,
            onHoldStart = { holdStarts++ },
            onHoldEnd = { holdEnds++ },
            onSinglePress = { singlePresses++ },
            onDoublePress = { doublePresses++ },
        )

        detector.onButtonStateChanged(isPressed = true, isStylusTouching = false)
        delay(80L)
        assertEquals(1, holdStarts)
        assertEquals(0, holdEnds)

        detector.onButtonStateChanged(isPressed = false, isStylusTouching = false)
        delay(80L)
        assertEquals(1, holdStarts)
        assertEquals(1, holdEnds)
        assertEquals(0, singlePresses)
        assertEquals(0, doublePresses)
    }

    @Test
    fun stylusTouchStartedWhilePressed_activatesHoldImmediately() = runBlocking {
        var holdStarts = 0
        var holdEnds = 0

        val detector = SPenButtonGestureDetector(
            scope = this,
            holdTimeoutMs = 500L,
            doublePressWindowMs = 60L,
            onHoldStart = { holdStarts++ },
            onHoldEnd = { holdEnds++ },
            onSinglePress = {},
            onDoublePress = {},
        )

        detector.onButtonStateChanged(isPressed = true, isStylusTouching = false)
        assertEquals(0, holdStarts)

        detector.onStylusTouchStarted()
        assertEquals(1, holdStarts)

        detector.onButtonStateChanged(isPressed = false, isStylusTouching = true)
        assertEquals(1, holdEnds)
    }

    @Test
    fun singleQuickPress_triggersSinglePressAfterWindow() = runBlocking {
        var singlePresses = 0
        var doublePresses = 0
        var now = 1000L

        val detector = SPenButtonGestureDetector(
            scope = this,
            holdTimeoutMs = 200L,
            doublePressWindowMs = 50L,
            nowMillis = { now },
            onHoldStart = {},
            onHoldEnd = {},
            onSinglePress = { singlePresses++ },
            onDoublePress = { doublePresses++ },
        )

        detector.onButtonStateChanged(isPressed = true, isStylusTouching = false)
        now += 15L
        detector.onButtonStateChanged(isPressed = false, isStylusTouching = false)

        delay(90L)
        assertEquals(1, singlePresses)
        assertEquals(0, doublePresses)
    }

    @Test
    fun doubleQuickPress_triggersDoublePressAndCancelsSinglePress() = runBlocking {
        var singlePresses = 0
        var doublePresses = 0
        var now = 1000L

        val detector = SPenButtonGestureDetector(
            scope = this,
            holdTimeoutMs = 200L,
            doublePressWindowMs = 80L,
            nowMillis = { now },
            onHoldStart = {},
            onHoldEnd = {},
            onSinglePress = { singlePresses++ },
            onDoublePress = { doublePresses++ },
        )

        detector.onButtonStateChanged(isPressed = true, isStylusTouching = false)
        now += 10L
        detector.onButtonStateChanged(isPressed = false, isStylusTouching = false)

        now += 30L
        detector.onButtonStateChanged(isPressed = true, isStylusTouching = false)
        now += 10L
        detector.onButtonStateChanged(isPressed = false, isStylusTouching = false)

        delay(120L)
        assertEquals(0, singlePresses)
        assertEquals(1, doublePresses)
    }

    @Test
    fun reset_cancelsActiveHoldAndEndsCleanly() = runBlocking {
        var holdStarts = 0
        var holdEnds = 0

        val detector = SPenButtonGestureDetector(
            scope = this,
            holdTimeoutMs = 30L,
            doublePressWindowMs = 50L,
            onHoldStart = { holdStarts++ },
            onHoldEnd = { holdEnds++ },
            onSinglePress = {},
            onDoublePress = {},
        )

        detector.onButtonStateChanged(isPressed = true, isStylusTouching = true)
        assertEquals(1, holdStarts)
        detector.reset()
        assertEquals(1, holdEnds)
    }
}

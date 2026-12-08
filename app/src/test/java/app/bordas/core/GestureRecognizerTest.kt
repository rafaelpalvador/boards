package app.bordas.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GestureRecognizerTest {

    @Test
    fun belowShortThresholdReturnsNull() {
        assertNull(GestureRecognizer.recognize(dxInward = 10f, dy = 0f, shortThresholdPx = 40f, longThresholdPx = 200f))
        assertNull(GestureRecognizer.recognize(dxInward = 0f, dy = 0f, shortThresholdPx = 0f, longThresholdPx = 200f))
    }

    @Test
    fun backwardSwipeReturnsNull() {
        // Swiping outward away from screen (> 150 degrees) cancels
        assertNull(GestureRecognizer.recognize(dxInward = -80f, dy = 5f, shortThresholdPx = 40f, longThresholdPx = 200f))
    }

    @Test
    fun recognizesAllShortDirections() {
        assertEquals(
            Gesture.STRAIGHT,
            GestureRecognizer.recognize(dxInward = 100f, dy = 0f, shortThresholdPx = 40f, longThresholdPx = 250f)
        )
        assertEquals(
            Gesture.DIAGONAL_UP,
            GestureRecognizer.recognize(dxInward = 80f, dy = -80f, shortThresholdPx = 40f, longThresholdPx = 250f)
        )
        assertEquals(
            Gesture.DIAGONAL_DOWN,
            GestureRecognizer.recognize(dxInward = 80f, dy = 80f, shortThresholdPx = 40f, longThresholdPx = 250f)
        )
        assertEquals(
            Gesture.UP,
            GestureRecognizer.recognize(dxInward = 10f, dy = -120f, shortThresholdPx = 40f, longThresholdPx = 250f)
        )
        assertEquals(
            Gesture.DOWN,
            GestureRecognizer.recognize(dxInward = 10f, dy = 120f, shortThresholdPx = 40f, longThresholdPx = 250f)
        )
    }

    @Test
    fun recognizesLongGesturesWhenThresholdReached() {
        assertEquals(
            Gesture.STRAIGHT_LONG,
            GestureRecognizer.recognize(dxInward = 260f, dy = 0f, shortThresholdPx = 40f, longThresholdPx = 250f)
        )
        assertEquals(
            Gesture.DIAGONAL_UP_LONG,
            GestureRecognizer.recognize(dxInward = 200f, dy = -200f, shortThresholdPx = 40f, longThresholdPx = 250f)
        )
        assertEquals(
            Gesture.DIAGONAL_DOWN_LONG,
            GestureRecognizer.recognize(dxInward = 200f, dy = 200f, shortThresholdPx = 40f, longThresholdPx = 250f)
        )
    }

    @Test
    fun verticalUpAndDownNeverBecomeLong() {
        assertEquals(
            Gesture.UP,
            GestureRecognizer.recognize(dxInward = 5f, dy = -400f, shortThresholdPx = 40f, longThresholdPx = 200f)
        )
        assertEquals(
            Gesture.DOWN,
            GestureRecognizer.recognize(dxInward = 5f, dy = 400f, shortThresholdPx = 40f, longThresholdPx = 200f)
        )
    }
}

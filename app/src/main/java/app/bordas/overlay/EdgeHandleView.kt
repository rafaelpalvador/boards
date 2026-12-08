package app.bordas.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.MotionEvent
import android.view.View
import app.bordas.core.Config
import app.bordas.core.Gesture
import app.bordas.core.GestureRecognizer
import app.bordas.core.Side
import kotlin.math.min

interface EdgeHandleListener {
    fun onGestureStart(side: Side, startRawY: Float, shortThresholdPx: Float)
    fun onGestureMove(side: Side, dxInward: Float, dy: Float, gesture: Gesture?)
    fun onGestureEnd(side: Side, gesture: Gesture?)
}

@SuppressLint("ViewConstructor")
class EdgeHandleView(
    context: Context,
    private val side: Side,
    private val listener: EdgeHandleListener
) : View(context) {

    private val density = resources.displayMetrics.density
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(160, 174, 198)
    }
    private val pillRect = RectF()
    private val exclusionRect = Rect()
    private val exclusionRects = listOf(exclusionRect)

    private var baseAlpha = 0
    private var hapticEnabled = true
    private var shortThresholdPx = 40f * density
    private var longThresholdPx = Float.MAX_VALUE

    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var startRawX = 0f
    private var startRawY = 0f
    private var tracking = false
    private var shortHapticDone = false
    private var longHapticDone = false

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }

    fun applyConfig(config: Config, shortScreenSidePx: Int) {
        baseAlpha = (config.handleAlpha.coerceIn(0, 100) * 255) / 100
        handlePaint.alpha = currentVisualAlpha()
        hapticEnabled = config.haptic
        shortThresholdPx = (config.shortDp * density).coerceAtLeast(1f)
        longThresholdPx = if (config.longGestures) {
            maxOf(shortThresholdPx * 1.5f, (shortScreenSidePx * config.longPct) / 100f)
        } else {
            Float.MAX_VALUE
        }
        invalidate()
    }

    private fun currentVisualAlpha(): Int {
        if (baseAlpha == 0) return 0
        return if (tracking) min(255, baseAlpha + 70) else baseAlpha
    }

    override fun onDraw(canvas: Canvas) {
        val alpha = currentVisualAlpha()
        if (alpha == 0 || width <= 0 || height <= 0) return

        handlePaint.alpha = alpha
        val pillWidth = min(4f * density, width * 0.65f).coerceAtLeast(1f)
        val inset = min(2f * density, (width - pillWidth) / 2f).coerceAtLeast(0f)
        val left = if (side == Side.LEFT) inset else width - inset - pillWidth
        val verticalMargin = min(2f * density, height * 0.05f)
        pillRect.set(left, verticalMargin, left + pillWidth, height - verticalMargin)
        val radius = pillWidth / 2f
        canvas.drawRoundRect(pillRect, radius, radius, handlePaint)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && width > 0 && height > 0) {
            exclusionRect.set(0, 0, width, height)
            systemGestureExclusionRects = exclusionRects
        }
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0)
                startRawX = event.rawX
                startRawY = event.rawY
                tracking = true
                shortHapticDone = false
                longHapticDone = false
                invalidate()
                listener.onGestureStart(side, startRawY, shortThresholdPx)
            }

            MotionEvent.ACTION_MOVE -> {
                if (!tracking) return true
                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex < 0) return true

                val (dxInward, dy) = pointerDelta(event, pointerIndex)
                val gesture = GestureRecognizer.recognize(
                    dxInward = dxInward,
                    dy = dy,
                    shortThresholdPx = shortThresholdPx,
                    longThresholdPx = longThresholdPx
                )
                listener.onGestureMove(side, dxInward, dy, gesture)

                if (gesture == null) {
                    shortHapticDone = false
                    longHapticDone = false
                } else {
                    if (!shortHapticDone) {
                        shortHapticDone = true
                        vibrate(strong = false)
                    }
                    if (gesture.isLong && !longHapticDone) {
                        longHapticDone = true
                        vibrate(strong = true)
                    } else if (!gesture.isLong && longHapticDone) {
                        longHapticDone = false
                    }
                }
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (!tracking) return true
                val upIndex = event.actionIndex
                if (event.getPointerId(upIndex) == activePointerId) {
                    val (dxInward, dy) = pointerDelta(event, upIndex)
                    finishTracking(
                        GestureRecognizer.recognize(dxInward, dy, shortThresholdPx, longThresholdPx)
                    )
                }
            }

            MotionEvent.ACTION_UP -> {
                if (!tracking) return true
                val pointerIndex = event.findPointerIndex(activePointerId)
                val gesture = if (pointerIndex >= 0) {
                    val (dxInward, dy) = pointerDelta(event, pointerIndex)
                    GestureRecognizer.recognize(dxInward, dy, shortThresholdPx, longThresholdPx)
                } else {
                    null
                }
                finishTracking(gesture)
                performClick()
            }

            MotionEvent.ACTION_CANCEL -> {
                if (tracking) {
                    finishTracking(null)
                }
            }
        }
        return true
    }

    private fun pointerDelta(event: MotionEvent, pointerIndex: Int): Pair<Float, Float> {
        val rawX = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            event.getRawX(pointerIndex)
        } else {
            event.rawX
        }
        val rawY = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            event.getRawY(pointerIndex)
        } else {
            event.rawY
        }
        val dx = rawX - startRawX
        val dxInward = if (side == Side.LEFT) dx else -dx
        val dy = rawY - startRawY
        return dxInward to dy
    }

    private fun finishTracking(gesture: Gesture?) {
        tracking = false
        activePointerId = MotionEvent.INVALID_POINTER_ID
        shortHapticDone = false
        longHapticDone = false
        invalidate()
        listener.onGestureEnd(side, gesture)
    }

    private fun vibrate(strong: Boolean) {
        val v = vibrator ?: return
        if (!hapticEnabled || !v.hasVibrator()) return
        runCatching {
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(
                    if (strong) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_TICK
                )
            } else {
                VibrationEffect.createOneShot(
                    if (strong) 28L else 12L,
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
            }
            v.vibrate(effect)
        }
    }
}

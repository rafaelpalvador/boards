package app.bordas.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import app.bordas.core.Gesture
import app.bordas.core.Side
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

class FeedbackOverlayView(context: Context) : View(context) {

    private val density = resources.displayMetrics.density

    private val waveFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(214, 19, 25, 36)
    }

    private val waveStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f * density
    }

    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.6f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val pillFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(228, 19, 25, 36)
    }

    private val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * density
    }

    private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            13.5f,
            resources.displayMetrics
        )
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }

    private val wavePath = Path()
    private val arrowHeadPath = Path()
    private val pillRect = RectF()
    private val screenLoc = IntArray(2)

    private var side = Side.LEFT
    private var startRawY = 0f
    private var shortThresholdPx = 40f * density
    private var dxInward = 0f
    private var dy = 0f
    private var gesture: Gesture? = null
    private var actionLabel: String? = null

    init {
        visibility = GONE
    }

    fun start(side: Side, startRawY: Float, shortThresholdPx: Float) {
        animate().cancel()
        this.side = side
        this.startRawY = startRawY
        this.shortThresholdPx = shortThresholdPx.coerceAtLeast(1f)
        this.dxInward = 0f
        this.dy = 0f
        this.gesture = null
        this.actionLabel = null
        alpha = 1f
        visibility = VISIBLE
        invalidate()
    }

    fun update(dxInward: Float, dy: Float, gesture: Gesture?, actionLabel: String?) {
        this.dxInward = dxInward
        this.dy = dy
        this.gesture = gesture
        this.actionLabel = actionLabel
        invalidate()
    }

    fun hideAnimated() {
        animate()
            .alpha(0f)
            .setDuration(160L)
            .withEndAction { visibility = GONE }
            .start()
    }

    fun cancelImmediately() {
        animate().cancel()
        visibility = GONE
    }

    override fun onDraw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return

        val dist = hypot(dxInward.toDouble(), dy.toDouble()).toFloat()
        val minDraw = 4f * density
        if (dist < minDraw) return

        getLocationOnScreen(screenLoc)
        val isLeft = side == Side.LEFT
        val dir = if (isLeft) 1f else -1f
        val edgeX = if (isLeft) 0f else width.toFloat()

        val currentGesture = gesture
        val active = currentGesture != null && actionLabel != null
        val isLongActive = currentGesture?.isLong == true && active
        val progress = min(1f, dist / shortThresholdPx.coerceAtLeast(1f))

        val centerY = ((startRawY - screenLoc[1]) + dy * 0.35f)
            .coerceIn(0f, height.toFloat())

        val halfHeight = 96f * density
        val baseDepth = 14f * density
        val maxDepth = 62f * density
        val depth = (baseDepth + min(dist, 160f * density) * 0.3f).coerceAtMost(maxDepth)
        val signedDepth = dir * depth
        val peakX = edgeX + signedDepth

        wavePath.reset()
        wavePath.moveTo(edgeX, centerY - halfHeight)
        val c1 = halfHeight * 0.45f
        val c2 = halfHeight * 0.42f
        wavePath.cubicTo(edgeX, centerY - c1, peakX, centerY - c2, peakX, centerY)
        wavePath.cubicTo(peakX, centerY + c2, edgeX, centerY + c1, edgeX, centerY + halfHeight)
        wavePath.close()

        canvas.drawPath(wavePath, waveFillPaint)

        val borderColor = when {
            isLongActive -> Color.argb(230, 255, 213, 79) // Warm gold accent for long gesture
            active -> Color.argb(180, 147, 197, 253)       // Soft cobalt tint when active
            else -> Color.argb(110, 255, 255, 255)
        }
        waveStrokePaint.color = borderColor
        canvas.drawPath(wavePath, waveStrokePaint)

        val angleDeg = when (currentGesture) {
            null -> Math.toDegrees(atan2(-dy.toDouble(), dxInward.toDouble()))
            Gesture.STRAIGHT, Gesture.STRAIGHT_LONG -> 0.0
            Gesture.DIAGONAL_UP, Gesture.DIAGONAL_UP_LONG -> 45.0
            Gesture.DIAGONAL_DOWN, Gesture.DIAGONAL_DOWN_LONG -> -45.0
            Gesture.UP -> 90.0
            Gesture.DOWN -> -90.0
        }

        val rad = Math.toRadians(angleDeg)
        val vx = (cos(rad) * dir).toFloat()
        val vy = (-sin(rad)).toFloat()

        val arrowCenterX = edgeX + signedDepth * 0.55f
        val arrowHalfLen = ((progress * 0.4f) + 0.6f) * 9f * density
        val endX = arrowCenterX + vx * arrowHalfLen
        val endY = centerY + vy * arrowHalfLen

        arrowPaint.color = if (isLongActive) Color.rgb(255, 224, 130) else Color.WHITE
        arrowPaint.alpha = if (active) 255 else 135
        canvas.drawLine(
            arrowCenterX - vx * arrowHalfLen,
            centerY - vy * arrowHalfLen,
            endX,
            endY,
            arrowPaint
        )

        val headSize = 7.2f * density
        val invX = -vx
        val invY = -vy
        val cos45 = 0.7071f
        val lx = (invX * cos45 - invY * cos45) * headSize
        val ly = (invX * cos45 + invY * cos45) * headSize
        val rx = (invX * cos45 + invY * cos45) * headSize
        val ry = (-invX * cos45 + invY * cos45) * headSize

        arrowHeadPath.reset()
        arrowHeadPath.moveTo(endX + lx, endY + ly)
        arrowHeadPath.lineTo(endX, endY)
        arrowHeadPath.lineTo(endX + rx, endY + ry)
        canvas.drawPath(arrowHeadPath, arrowPaint)

        val rawLabel = actionLabel
        if (rawLabel.isNullOrBlank() || currentGesture == null) return

        val padH = 12f * density
        val pillHeight = 30f * density
        val maxTextWidth = (width * 0.58f - padH * 2f).coerceAtLeast(32f * density)
        val label = TextUtils.ellipsize(rawLabel, labelPaint, maxTextWidth, TextUtils.TruncateAt.END)
            .toString()

        val halfTextW = labelPaint.measureText(label) / 2f
        val idealCenterX = edgeX + dir * (baseDepth + depth + halfTextW + padH + 6f * density)
        val minCenterX = halfTextW + padH + minDraw
        val maxCenterX = width - halfTextW - padH - minDraw
        val pillCenterX = if (minCenterX <= maxCenterX) {
            idealCenterX.coerceIn(minCenterX, maxCenterX)
        } else {
            width / 2f
        }

        val minCenterY = pillHeight
        val maxCenterY = height - pillHeight
        val pillCenterY = if (minCenterY <= maxCenterY) {
            centerY.coerceIn(minCenterY, maxCenterY)
        } else {
            height / 2f
        }

        val halfPillH = pillHeight / 2f
        pillRect.set(
            pillCenterX - halfTextW - padH,
            pillCenterY - halfPillH,
            pillCenterX + halfTextW + padH,
            pillCenterY + halfPillH
        )
        canvas.drawRoundRect(pillRect, halfPillH, halfPillH, pillFillPaint)
        pillStrokePaint.color = borderColor
        canvas.drawRoundRect(pillRect, halfPillH, halfPillH, pillStrokePaint)

        val baseline = pillCenterY - (labelPaint.ascent() + labelPaint.descent()) / 2f
        canvas.drawText(label, pillCenterX, baseline, labelPaint)
    }
}

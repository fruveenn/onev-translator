package com.onev.translator.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.min

class BubbleView(
    context: Context,
    private val windowManager: WindowManager,
) : View(context) {

    var onTap: (() -> Unit)? = null
    var onMoved: ((Int, Int) -> Unit)? = null
    var onDrop: ((centerX: Int, centerY: Int) -> Unit)? = null

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = OverlayHelpers.dp(context, 22f).toFloat()
        isFakeBoldText = true
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22D3EE") }

    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var moved = false
    private var showSearchIcon = false

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = min(width, height) / 2f
        val cx = width / 2f
        val cy = height / 2f

        paint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            Color.parseColor("#38BDF8"), Color.parseColor("#1D4ED8"), Shader.TileMode.CLAMP,
        )
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy, radius - 4f, paint)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = OverlayHelpers.dp(context, 1.5f).toFloat()
        paint.color = Color.parseColor("#BFDBFE")
        canvas.drawCircle(cx, cy, radius - 4f, paint)

        if (showSearchIcon) {
            val r = OverlayHelpers.dp(context, 8f).toFloat()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = OverlayHelpers.dp(context, 2.2f).toFloat()
            paint.color = Color.WHITE
            canvas.drawCircle(cx - r * 0.35f, cy - r * 0.35f, r, paint)
            canvas.drawLine(
                cx + r * 0.4f, cy + r * 0.4f,
                cx + r * 1.05f, cy + r * 1.05f,
                paint,
            )
        } else {
            canvas.drawText("V", cx, cy - (textPaint.descent() + textPaint.ascent()) / 2, textPaint)
        }
        canvas.drawCircle(width - radius * 0.55f, radius * 0.45f, OverlayHelpers.dp(context, 4f).toFloat(), dotPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                lastX = event.rawX
                lastY = event.rawY
                moved = false
                showSearchIcon = false
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx: Float
                val dy: Float
                if (!moved) {
                    val totalDx = event.rawX - downX
                    val totalDy = event.rawY - downY
                    if (abs(totalDx) < slop && abs(totalDy) < slop) return true
                    moved = true
                    showSearchIcon = true
                    dx = totalDx
                    dy = totalDy
                } else {
                    dx = event.rawX - lastX
                    dy = event.rawY - lastY
                }
                lastX = event.rawX
                lastY = event.rawY

                val lp = layoutParams as? WindowManager.LayoutParams ?: return true
                moveTo(lp.x + dx.toInt(), lp.y + dy.toInt())
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!moved && event.actionMasked == MotionEvent.ACTION_UP) {
                    performClick()
                    onTap?.invoke()
                } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                    (layoutParams as? WindowManager.LayoutParams)?.let { lp ->
                        onMoved?.invoke(lp.x, lp.y)
                        onDrop?.invoke(lp.x + width / 2, lp.y + height / 2)
                    }
                }
                moved = false
                showSearchIcon = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    fun moveTo(x: Int, y: Int) {
        val lp = layoutParams as? WindowManager.LayoutParams ?: return
        val metrics = resources.displayMetrics
        lp.x = x.coerceIn(0, (metrics.widthPixels - width).coerceAtLeast(0))
        lp.y = y.coerceIn(0, (metrics.heightPixels - height).coerceAtLeast(0))
        windowManager.updateViewLayout(this, lp)
    }

    override fun performClick(): Boolean {
        val result = super.performClick()
        isPressed = false
        return result
    }
}

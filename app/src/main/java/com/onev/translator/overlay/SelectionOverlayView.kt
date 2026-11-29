package com.onev.translator.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class SelectionMode { AREA, TEXT }

private enum class Handle { NONE, TL, T, TR, R, BR, B, BL, L }

class SelectionOverlayView(context: Context) : View(context) {

    var mode: SelectionMode = SelectionMode.AREA
        set(value) {
            field = value
            invalidate()
        }
    var onConfirm: ((Rect) -> Unit)? = null
    var onCancel: (() -> Unit)? = null

    private val selection = Rect()
    private val minSize = OverlayHelpers.dp(context, 56f)

    private val dimPaint = Paint().apply { color = Color.parseColor("#99000000") }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#93C5FD")
        style = Paint.Style.STROKE
        strokeWidth = OverlayHelpers.dp(context, 2.5f).toFloat()
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val handleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2563EB")
        style = Paint.Style.STROKE
        strokeWidth = OverlayHelpers.dp(context, 1.5f).toFloat()
    }
    private val toolbarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EE111827") }
    private val confirmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2563EB") }
    private val cancelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E3A5F") }
    private val buttonTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = OverlayHelpers.dp(context, 13f).toFloat()
        isFakeBoldText = true
    }
    private val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = OverlayHelpers.dp(context, 11.5f).toFloat()
    }

    private val toolbar = RectF()
    private val confirmButton = RectF()
    private val cancelButton = RectF()

    private var activeHandle = Handle.NONE
    private var dragStartX = 0f
    private var dragStartY = 0f
    private var offsetX = 0
    private var offsetY = 0

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (selection.isEmpty()) {
            val boxW = (w * 0.72f).toInt().coerceAtMost(OverlayHelpers.dp(context, 680f))
            val boxH = (h * 0.42f).toInt().coerceAtMost(OverlayHelpers.dp(context, 420f))
            val left = (w - boxW) / 2
            val top = (h - boxH) / 2
            selection.set(left, top, left + boxW, top + boxH)
        }
        updateToolbar()
    }

    private fun updateToolbar() {
        val toolbarW = min(width.toFloat(), OverlayHelpers.dp(context, 360f).toFloat())
        val toolbarH = OverlayHelpers.dp(context, 64f).toFloat()
        val top = OverlayHelpers.dp(context, 14f).toFloat()
        toolbar.set((width - toolbarW) / 2, top, (width + toolbarW) / 2, top + toolbarH)

        val pad = OverlayHelpers.dp(context, 8f).toFloat()
        confirmButton.set(
            toolbar.left + pad,
            toolbar.top + pad,
            toolbar.left + toolbarW * 0.62f,
            toolbar.bottom - pad,
        )
        cancelButton.set(
            toolbar.right - toolbarW * 0.34f,
            toolbar.top + pad,
            toolbar.right - pad,
            toolbar.bottom - pad,
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        updateToolbar()

        canvas.drawRect(0f, 0f, width.toFloat(), selection.top.toFloat(), dimPaint)
        canvas.drawRect(0f, selection.bottom.toFloat(), width.toFloat(), height.toFloat(), dimPaint)
        canvas.drawRect(0f, selection.top.toFloat(), selection.left.toFloat(), selection.bottom.toFloat(), dimPaint)
        canvas.drawRect(selection.right.toFloat(), selection.top.toFloat(), width.toFloat(), selection.bottom.toFloat(), dimPaint)

        canvas.drawRect(selection, borderPaint)
        val handleRadius = OverlayHelpers.dp(context, 8f).toFloat()
        Handle.values().filter { it != Handle.NONE }.forEach { handle ->
            val point = handlePoint(handle)
            canvas.drawCircle(point.first, point.second, handleRadius, handlePaint)
            canvas.drawCircle(point.first, point.second, handleRadius, handleStrokePaint)
        }

        val toolbarRadius = OverlayHelpers.dp(context, 16f).toFloat()
        canvas.drawRoundRect(toolbar, toolbarRadius, toolbarRadius, toolbarPaint)
        canvas.drawRoundRect(confirmButton, toolbarRadius * 0.6f, toolbarRadius * 0.6f, confirmPaint)
        canvas.drawRoundRect(cancelButton, toolbarRadius * 0.6f, toolbarRadius * 0.6f, cancelPaint)

        drawCentered(canvas, "Terjemahkan", confirmButton, buttonTextPaint)
        drawCentered(canvas, "Batal", cancelButton, buttonTextPaint)

        val info = if (mode == SelectionMode.TEXT) {
            "Pilih area teks, lalu ketuk Terjemahkan untuk memilih kata"
        } else {
            "Geser kotak ke teks, ubah ukurannya, lalu ketuk Terjemahkan"
        }
        infoPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(info, width / 2f, toolbar.bottom + OverlayHelpers.dp(context, 22f), infoPaint)
    }

    private fun drawCentered(canvas: Canvas, text: String, rect: RectF, paint: Paint) {
        paint.textAlign = Paint.Align.CENTER
        val y = rect.centerY() - (paint.descent() + paint.ascent()) / 2
        canvas.drawText(text, rect.centerX(), y, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        updateToolbar()

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                when {
                    confirmButton.contains(x, y) -> {
                        if (!selection.isEmpty()) onConfirm?.invoke(Rect(selection))
                        return true
                    }
                    cancelButton.contains(x, y) -> {
                        onCancel?.invoke()
                        return true
                    }
                    else -> {
                        activeHandle = hitHandle(x, y)
                        dragStartX = x
                        dragStartY = y
                        if (activeHandle != Handle.NONE) return true
                        if (selection.contains(x.toInt(), y.toInt())) {
                            activeHandle = Handle.NONE
                            offsetX = x.toInt() - selection.left
                            offsetY = y.toInt() - selection.top
                            // MOVE is represented by NONE plus a non-zero offset.
                            isMoving = true
                            return true
                        }
                        isMoving = false
                        selection.set(x.toInt(), y.toInt(), x.toInt(), y.toInt())
                        return true
                    }
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (isMoving) {
                    moveSelection(x.toInt() - offsetX, y.toInt() - offsetY)
                } else if (activeHandle != Handle.NONE) {
                    resizeSelection(activeHandle, x, y)
                } else {
                    selection.right = x.toInt().coerceIn(0, width)
                    selection.bottom = y.toInt().coerceIn(0, height)
                    normalize()
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (selection.width() < minSize || selection.height() < minSize) {
                    val left = (dragStartX.toInt() - minSize / 2).coerceIn(0, width - minSize)
                    val top = (dragStartY.toInt() - minSize / 2).coerceIn(0, height - minSize)
                    selection.set(left, top, left + minSize, top + minSize)
                }
                activeHandle = Handle.NONE
                isMoving = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private var isMoving = false

    private fun handlePoint(handle: Handle): Pair<Float, Float> = when (handle) {
        Handle.TL -> selection.left.toFloat() to selection.top.toFloat()
        Handle.T -> selection.centerX().toFloat() to selection.top.toFloat()
        Handle.TR -> selection.right.toFloat() to selection.top.toFloat()
        Handle.R -> selection.right.toFloat() to selection.centerY().toFloat()
        Handle.BR -> selection.right.toFloat() to selection.bottom.toFloat()
        Handle.B -> selection.centerX().toFloat() to selection.bottom.toFloat()
        Handle.BL -> selection.left.toFloat() to selection.bottom.toFloat()
        Handle.L -> selection.left.toFloat() to selection.centerY().toFloat()
        Handle.NONE -> 0f to 0f
    }

    private fun hitHandle(x: Float, y: Float): Handle {
        val radius = OverlayHelpers.dp(context, 24f).toFloat()
        return Handle.values().firstOrNull { handle ->
            handle != Handle.NONE && run {
                val point = handlePoint(handle)
                hypot(point.first - x, point.second - y) <= radius
            }
        } ?: Handle.NONE
    }

    private fun moveSelection(newLeft: Int, newTop: Int) {
        val w = selection.width()
        val h = selection.height()
        val left = newLeft.coerceIn(0, (width - w).coerceAtLeast(0))
        val top = newTop.coerceIn(0, (height - h).coerceAtLeast(0))
        selection.offset(left - selection.left, top - selection.top)
    }

    private fun resizeSelection(handle: Handle, x: Float, y: Float) {
        val px = x.toInt().coerceIn(0, width)
        val py = y.toInt().coerceIn(0, height)
        when (handle) {
            Handle.TL -> { selection.left = px; selection.top = py }
            Handle.T -> selection.top = py
            Handle.TR -> { selection.right = px; selection.top = py }
            Handle.R -> selection.right = px
            Handle.BR -> { selection.right = px; selection.bottom = py }
            Handle.B -> selection.bottom = py
            Handle.BL -> { selection.left = px; selection.bottom = py }
            Handle.L -> selection.left = px
            Handle.NONE -> Unit
        }
        normalize()
    }

    private fun normalize() {
        if (selection.left > selection.right - minSize) selection.left = selection.right - minSize
        if (selection.top > selection.bottom - minSize) selection.top = selection.bottom - minSize
        selection.left = selection.left.coerceIn(0, (width - minSize).coerceAtLeast(0))
        selection.top = selection.top.coerceIn(0, (height - minSize).coerceAtLeast(0))
        selection.right = selection.right.coerceIn(selection.left + minSize, width)
        selection.bottom = selection.bottom.coerceIn(selection.top + minSize, height)

        val maxW = max(minSize, width)
        val maxH = max(minSize, height)
        if (selection.width() > maxW) selection.right = selection.left + maxW
        if (selection.height() > maxH) selection.bottom = selection.top + maxH
    }
}

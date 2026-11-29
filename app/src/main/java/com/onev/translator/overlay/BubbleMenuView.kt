package com.onev.translator.overlay

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

enum class BubbleMenuAction {
    SELECT_AREA, SELECT_TEXT, FULL_SCREEN, HISTORY, SETTINGS, HIDE,
}

class BubbleMenuView(
    context: Context,
    private val onAction: (BubbleMenuAction) -> Unit,
    private val onDismiss: () -> Unit,
) : LinearLayout(context) {

    init {
        orientation = VERTICAL
        OverlayHelpers.rounded(this, Color.parseColor("#0B1F3A"), 18f)
        setPadding(OverlayHelpers.dp(context, 12f), OverlayHelpers.dp(context, 10f), OverlayHelpers.dp(context, 12f), OverlayHelpers.dp(context, 12f))
        elevation = OverlayHelpers.dp(context, 8f).toFloat()

        val header = TextView(context).apply {
            text = "OneV Translate"
            setTextColor(Color.WHITE)
            textSize = 15f
            paint.isFakeBoldText = true
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(OverlayHelpers.dp(context, 168f), OverlayHelpers.dp(context, 32f))
        }
        val close = TextView(context).apply {
            text = "✕"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 16f
            gravity = Gravity.CENTER
            setOnClickListener { onDismiss() }
            layoutParams = LayoutParams(OverlayHelpers.dp(context, 32f), OverlayHelpers.dp(context, 32f))
        }
        val headerRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(header)
            addView(close)
            layoutParams = LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        addView(headerRow)

        addView(actionButton("Pilih Area", BubbleMenuAction.SELECT_AREA, "#2563EB"))
        addView(actionButton("Pilih Teks (OCR)", BubbleMenuAction.SELECT_TEXT, "#0891B2"))
        addView(actionButton("Layar Penuh", BubbleMenuAction.FULL_SCREEN, "#0284C7"))
        addView(actionButton("Riwayat", BubbleMenuAction.HISTORY, "#102A4C"))
        addView(actionButton("Pengaturan", BubbleMenuAction.SETTINGS, "#102A4C"))
        addView(actionButton("Sembunyikan Bubble", BubbleMenuAction.HIDE, "#7F1D1D"))
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onDismiss()
            return true
        }
        return super.onTouchEvent(event)
    }

    private fun actionButton(label: String, action: BubbleMenuAction, color: String): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 13f
            gravity = Gravity.CENTER
            OverlayHelpers.rounded(this, Color.parseColor(color), 10f)
            setOnClickListener { onAction(action) }
            layoutParams = LayoutParams(
                OverlayHelpers.dp(context, 200f),
                OverlayHelpers.dp(context, 40f),
            ).apply { topMargin = OverlayHelpers.dp(context, 6f) }
        }
    }
}

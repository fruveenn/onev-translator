package com.onev.translator.overlay

import android.content.Context
import android.graphics.Color
import android.text.TextUtils
import android.widget.TextView

/**
 * Small, non-interactive overlay that paints a translation directly on top of the detected text.
 * It is deliberately not a popup card: touches pass straight through to the app behind it.
 */
class InlineTranslationView(context: Context) : TextView(context) {

    init {
        setTextColor(Color.WHITE)
        textSize = OverlayHelpers.dp(context, 13f).toFloat()
        setPadding(
            OverlayHelpers.dp(context, 10f),
            OverlayHelpers.dp(context, 6f),
            OverlayHelpers.dp(context, 10f),
            OverlayHelpers.dp(context, 6f),
        )
        maxLines = 4
        ellipsize = TextUtils.TruncateAt.END
        render("", error = false)
    }

    fun render(text: String, error: Boolean) {
        this.text = text
        setTextColor(if (error) Color.parseColor("#FCA5A5") else Color.WHITE)
        OverlayHelpers.rounded(
            this,
            if (error) Color.parseColor("#F0451E2B") else Color.parseColor("#F00B1F3A"),
            12f,
            if (error) Color.parseColor("#F87171") else Color.parseColor("#60A5FA"),
        )
    }
}

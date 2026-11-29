package com.onev.translator.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.roundToInt

internal object OverlayHelpers {
    fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density).roundToInt()

    fun params(
        context: Context,
        width: Int,
        height: Int,
        x: Int,
        y: Int,
        touchable: Boolean = true,
        modal: Boolean = false,
    ): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (!touchable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else if (!modal) {
            // Small overlays must not swallow touches meant for the app behind them.
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }

        return WindowManager.LayoutParams(width, height, type, flags, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }
    }

    fun fullscreenParams(context: Context): WindowManager.LayoutParams {
        // The selection box is intentionally modal while it is open.
        return params(
            context,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            0,
            0,
            modal = true,
        )
    }

    fun roundedBackground(color: Int, radiusDp: Float, context: Context, stroke: Int = Color.TRANSPARENT): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = dp(context, radiusDp).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(context, 1f), stroke)
        }
    }

    fun rounded(view: View, color: Int, radiusDp: Float, stroke: Int = Color.TRANSPARENT) {
        view.background = roundedBackground(color, radiusDp, view.context, stroke)
    }
}

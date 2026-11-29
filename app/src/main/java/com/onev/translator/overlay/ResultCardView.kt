package com.onev.translator.overlay

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.onev.translator.data.LanguageCatalog
import kotlin.math.abs

data class ResultCardModel(
    val originalText: String,
    val translatedText: String = "",
    val sourceLanguage: String,
    val targetLanguage: String,
    val provider: String = "",
    val detectedLanguage: String? = null,
    val blocks: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val status: String = "",
    val error: String? = null,
)

data class ResultCardActions(
    val onClose: () -> Unit,
    val onCopyOriginal: (String) -> Unit,
    val onCopyTranslation: (String) -> Unit,
    val onTranslateAgain: () -> Unit,
    val onSwapLanguages: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onSelectBlock: (String) -> Unit,
)

class ResultCardView(
    context: Context,
    private val windowManager: WindowManager,
    private val actions: ResultCardActions,
) : LinearLayout(context) {

    var onMoved: ((Int, Int) -> Unit)? = null

    private val header = LinearLayout(context)
    private val statusView = TextView(context)
    private val content = LinearLayout(context)
    private var showFullText = false
    private var currentModel: ResultCardModel? = null

    private var downX = 0f
    private var downY = 0f
    private var layoutX = 0
    private var layoutY = 0
    private var dragging = false

    init {
        orientation = VERTICAL
        OverlayHelpers.rounded(this, Color.parseColor("#111827"), 20f)
        elevation = OverlayHelpers.dp(context, 10f).toFloat()
        setPadding(0, 0, 0, OverlayHelpers.dp(context, 8f))

        header.apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(OverlayHelpers.dp(context, 14f), OverlayHelpers.dp(context, 10f), OverlayHelpers.dp(context, 14f), OverlayHelpers.dp(context, 10f))
            OverlayHelpers.rounded(this, Color.parseColor("#1F2937"), 20f)

            val dragHandle = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val title = TextView(context).apply {
                    text = "OneV Translate"
                    setTextColor(Color.WHITE)
                    textSize = 14f
                    paint.isFakeBoldText = true
                }
                statusView.apply {
                    text = "Siap"
                    setTextColor(Color.parseColor("#A5B4FC"))
                    textSize = 10.5f
                    maxLines = 1
                    layoutParams = LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        leftMargin = OverlayHelpers.dp(context, 10f)
                    }
                }
                addView(title)
                addView(statusView)
                layoutParams = LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnTouchListener { _, event -> handleHeaderTouch(event) }
            }
            val close = TextView(context).apply {
                text = "✕"
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 17f
                gravity = Gravity.CENTER
                setOnClickListener { actions.onClose() }
                layoutParams = LayoutParams(OverlayHelpers.dp(context, 28f), OverlayHelpers.dp(context, 28f))
            }
            addView(dragHandle)
            addView(close)
            layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        addView(header)

        content.apply {
            orientation = VERTICAL
            setPadding(OverlayHelpers.dp(context, 14f), OverlayHelpers.dp(context, 6f), OverlayHelpers.dp(context, 14f), OverlayHelpers.dp(context, 6f))
        }
        val scroll = ScrollView(context).apply {
            addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            layoutParams = LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                OverlayHelpers.dp(context, 430f),
            )
        }
        addView(scroll)
    }

    fun currentModel(): ResultCardModel? = currentModel

    fun update(model: ResultCardModel) {
        currentModel = model
        content.removeAllViews()

        statusView.text = when {
            model.error != null -> "Gagal"
            model.status.isNotBlank() -> model.status
            else -> "${LanguageCatalog.get(model.sourceLanguage).name} → ${LanguageCatalog.get(model.targetLanguage).name}"
        }
        statusView.setTextColor(
            if (model.error != null) Color.parseColor("#FCA5A5") else Color.parseColor("#A5B4FC")
        )

        if (model.error != null) {
            content.addView(sectionLabel("Error"))
            content.addView(bodyText(model.error.orEmpty(), Color.parseColor("#FECACA"), 14f))
        }

        if (model.originalText.isNotBlank()) {
            content.addView(sectionLabel("Teks asli" + detectedSuffix(model)))
            content.addView(bodyText(model.originalText, Color.parseColor("#CBD5E1"), 13f, !showFullText))
        }

        if (model.translatedText.isNotBlank()) {
            content.addView(sectionLabel("Terjemahan"))
            content.addView(bodyText(model.translatedText, Color.WHITE, 17f, !showFullText))
        }

        if (model.blocks.size > 1) {
            content.addView(sectionLabel("Pilih potongan teks"))
            val chipRow = LinearLayout(context).apply { orientation = HORIZONTAL }
            model.blocks.take(12).forEach { block ->
                val chip = TextView(context).apply {
                    text = block.trim().take(34)
                    setTextColor(Color.WHITE)
                    textSize = 11.5f
                    OverlayHelpers.rounded(this, Color.parseColor("#334155"), 10f)
                    setPadding(OverlayHelpers.dp(context, 10f), OverlayHelpers.dp(context, 6f), OverlayHelpers.dp(context, 10f), OverlayHelpers.dp(context, 6f))
                    setOnClickListener { actions.onSelectBlock(block) }
                    layoutParams = LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        rightMargin = OverlayHelpers.dp(context, 6f)
                    }
                }
                chipRow.addView(chip)
            }
            content.addView(HorizontalScrollView(context).apply {
                addView(chipRow)
                layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = OverlayHelpers.dp(context, 2f)
                }
            })
        }

        val row1 = LinearLayout(context).apply { orientation = HORIZONTAL }
        row1.addView(actionButton("Salin asli", "#334155") { actions.onCopyOriginal(model.originalText) })
        row1.addView(actionButton("Salin hasil", "#2563EB") { actions.onCopyTranslation(model.translatedText) })
        row1.addView(actionButton("Ulangi", "#4F46E5") { actions.onTranslateAgain() })
        content.addView(row1)

        val row2 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = OverlayHelpers.dp(context, 6f)
            }
        }
        row2.addView(actionButton("Tukar bahasa", "#0F766E") { actions.onSwapLanguages() })
        row2.addView(actionButton(if (model.isFavorite) "★ Favorit" else "☆ Favorit", "#B45309") { actions.onToggleFavorite() })
        row2.addView(actionButton(if (showFullText) "Ringkas" else "Lihat penuh", "#1F2937") {
            showFullText = !showFullText
            currentModel?.let(::update)
        })
        content.addView(row2)

        if (model.provider.isNotBlank()) {
            content.addView(bodyText("Provider: ${model.provider}", Color.parseColor("#64748B"), 10.5f, false).apply {
                layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = OverlayHelpers.dp(context, 6f)
                }
            })
        }
    }

    private fun detectedSuffix(model: ResultCardModel): String {
        val detected = model.detectedLanguage?.takeIf { it != "auto" } ?: return ""
        return " · terdeteksi ${LanguageCatalog.get(detected).name}"
    }

    private fun sectionLabel(text: String): TextView = TextView(context).apply {
        this.text = text.uppercase()
        setTextColor(Color.parseColor("#94A3B8"))
        textSize = 10.5f
        paint.isFakeBoldText = true
        setPadding(0, OverlayHelpers.dp(context, 8f), 0, OverlayHelpers.dp(context, 2f))
    }

    private fun bodyText(text: String, color: Int, size: Float, collapse: Boolean = false): TextView = TextView(context).apply {
        this.text = text
        setTextColor(color)
        textSize = size
        setTextIsSelectable(true)
        if (collapse) {
            maxLines = 3
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun actionButton(label: String, color: String, click: () -> Unit): TextView = TextView(context).apply {
        text = label
        setTextColor(Color.WHITE)
        textSize = 11.5f
        gravity = Gravity.CENTER
        isSingleLine = true
        OverlayHelpers.rounded(this, Color.parseColor(color), 10f)
        setOnClickListener { click() }
        layoutParams = LayoutParams(0, OverlayHelpers.dp(context, 38f), 1f).apply {
            rightMargin = OverlayHelpers.dp(context, 5f)
        }
    }

    private fun handleHeaderTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                (layoutParams as? WindowManager.LayoutParams)?.let {
                    layoutX = it.x
                    layoutY = it.y
                }
                dragging = false
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!dragging && abs(dx) < 8 && abs(dy) < 8) return true
                dragging = true
                val lp = layoutParams as? WindowManager.LayoutParams ?: return true
                val metrics = resources.displayMetrics
                lp.x = (layoutX + dx.toInt()).coerceIn(0, (metrics.widthPixels - width).coerceAtLeast(0))
                lp.y = (layoutY + dy.toInt()).coerceIn(0, (metrics.heightPixels - height).coerceAtLeast(0))
                windowManager.updateViewLayout(this, lp)
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    (layoutParams as? WindowManager.LayoutParams)?.let { onMoved?.invoke(it.x, it.y) }
                }
                dragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

package com.onev.translator.service

import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.onev.translator.MainActivity
import com.onev.translator.OneVApplication
import com.onev.translator.data.LanguageCatalog
import com.onev.translator.data.OcrResult
import com.onev.translator.overlay.BubbleMenuAction
import com.onev.translator.overlay.BubbleMenuView
import com.onev.translator.overlay.BubbleView
import com.onev.translator.overlay.OverlayHelpers
import com.onev.translator.overlay.ResultCardActions
import com.onev.translator.overlay.ResultCardModel
import com.onev.translator.overlay.ResultCardView
import com.onev.translator.overlay.SelectionMode
import com.onev.translator.overlay.SelectionOverlayView
import com.onev.translator.util.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TranslatorBubbleService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private val container get() = (application as OneVApplication).container

    private var bubble: BubbleView? = null
    private var menu: BubbleMenuView? = null
    private var selection: SelectionOverlayView? = null
    private var resultCard: ResultCardView? = null

    private var cardX = -1
    private var cardY = -1
    private var foregroundStarted = false
    private var temporarilyHidden = false

    private val hiddenViews = mutableListOf<Pair<View, WindowManager.LayoutParams>>()

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        Notifications.ensureChannels(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Aktifkan izin overlay terlebih dahulu", Toast.LENGTH_LONG).show()
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_START, null -> scope.launch { addBubbleIfNeeded() }
            ACTION_SHOW -> {
                temporarilyHidden = false
                scope.launch {
                    container.settings.setBubbleVisible(true)
                    addBubbleIfNeeded()
                }
            }

            ACTION_HIDE -> {
                temporarilyHidden = true
                scope.launch { container.settings.setBubbleVisible(false) }
                removeBubbleAndMenu()
            }

            ACTION_TOGGLE_MENU -> toggleMenu()
            ACTION_SELECT_AREA -> beginSelection(SelectionMode.AREA)
            ACTION_SELECT_TEXT -> beginSelection(SelectionMode.TEXT)
            ACTION_FULL_SCREEN -> runFullScreen()
            ACTION_TRANSLATE_TEXT -> {
                val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
                if (text.isNotBlank()) translatePlainText(text)
            }

            ACTION_STOP -> stopSelf()
            else -> Unit
        }
        return START_STICKY
    }

    override fun onDestroy() {
        removeBubbleAndMenu()
        removeSelection()
        removeCard()
        scope.cancel()
        container.capture.stop()
        super.onDestroy()
    }

    private fun startAsForeground() {
        if (foregroundStarted) return
        val notification = Notifications.bubbleNotification(this)
            .setContentIntent(openAppPendingIntent())
            .addAction(
                android.R.drawable.ic_menu_view,
                getString(com.onev.translator.R.string.action_hide),
                servicePendingIntent(ACTION_HIDE, 2),
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(com.onev.translator.R.string.action_stop),
                servicePendingIntent(ACTION_STOP, 3),
            )
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                Notifications.ID_BUBBLE,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(Notifications.ID_BUBBLE, notification)
        }
        foregroundStarted = true
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            1,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, TranslatorBubbleService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private suspend fun addBubbleIfNeeded() {
        val settings = container.settings.snapshot()
        if (!settings.bubbleVisible || temporarilyHidden) return
        withContext(Dispatchers.Main.immediate) {
            if (bubble != null || !Settings.canDrawOverlays(this@TranslatorBubbleService)) return@withContext
            val size = OverlayHelpers.dp(this@TranslatorBubbleService, 58f)
            val x = if (settings.bubbleX < 0f) {
                resources.displayMetrics.widthPixels - size - OverlayHelpers.dp(this@TranslatorBubbleService, 16f)
            } else {
                settings.bubbleX.toInt()
            }
            val y = if (settings.bubbleY < 0f) {
                resources.displayMetrics.heightPixels / 2
            } else {
                settings.bubbleY.toInt()
            }

            val view = BubbleView(this@TranslatorBubbleService, windowManager).apply {
                onTap = { toggleMenu() }
                onMoved = { newX, newY ->
                    scope.launch { container.settings.setBubblePosition(newX.toFloat(), newY.toFloat()) }
                }
            }
            val params = OverlayHelpers.params(this@TranslatorBubbleService, size, size, x, y)
            try {
                windowManager.addView(view, params)
                bubble = view
            } catch (e: Exception) {
                Toast.makeText(this@TranslatorBubbleService, "Gagal menampilkan bubble: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun toggleMenu() {
        if (menu != null) {
            removeMenu()
            return
        }
        val anchor = bubble
        if (anchor == null || anchor.parent == null) {
            scope.launch { addBubbleIfNeeded() }
            return
        }
        val view = BubbleMenuView(
            this,
            onAction = { action -> handleMenuAction(action) },
            onDismiss = { removeMenu() },
        )
        val params = OverlayHelpers.params(this, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, 0, 0).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }
        val anchorLp = anchor.layoutParams as? WindowManager.LayoutParams
        val metrics = resources.displayMetrics
        val menuW = OverlayHelpers.dp(this, 224f)
        val menuH = OverlayHelpers.dp(this, 320f)
        val bubbleSize = OverlayHelpers.dp(this, 58f)
        val anchorX = anchorLp?.x ?: (metrics.widthPixels - bubbleSize)
        val anchorY = anchorLp?.y ?: (metrics.heightPixels / 2)
        params.x = (anchorX + bubbleSize / 2 - menuW / 2).coerceIn(8, (metrics.widthPixels - menuW - 8).coerceAtLeast(8))
        params.y = (anchorY - menuH - 8).coerceIn(8, (metrics.heightPixels - menuH - 8).coerceAtLeast(8))
        try {
            windowManager.addView(view, params)
            menu = view
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal membuka menu: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleMenuAction(action: BubbleMenuAction) {
        removeMenu()
        when (action) {
            BubbleMenuAction.SELECT_AREA -> beginSelection(SelectionMode.AREA)
            BubbleMenuAction.SELECT_TEXT -> beginSelection(SelectionMode.TEXT)
            BubbleMenuAction.FULL_SCREEN -> runFullScreen()
            BubbleMenuAction.HISTORY -> openApp("history")
            BubbleMenuAction.SETTINGS -> openApp("settings")
            BubbleMenuAction.HIDE -> {
                temporarilyHidden = true
                scope.launch { container.settings.setBubbleVisible(false) }
                removeBubbleAndMenu()
            }
        }
    }

    private fun openApp(route: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_ROUTE, route)
        }
        startActivity(intent)
    }

    private fun beginSelection(mode: SelectionMode) {
        removeSelection()
        val view = SelectionOverlayView(this).apply {
            this.mode = mode
            onConfirm = { rect ->
                removeSelection()
                scope.launch { translateFromScreen(mode, rect) }
            }
            onCancel = { removeSelection() }
        }
        try {
            windowManager.addView(view, OverlayHelpers.fullscreenParams(this))
            selection = view
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal membuka pemilih area: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun runFullScreen() {
        scope.launch { translateFromScreen(null, null) }
    }

    private suspend fun translateFromScreen(mode: SelectionMode?, area: Rect?) {
        if (!container.capture.isActive) {
            showCard(
                ResultCardModel(
                    originalText = "",
                    sourceLanguage = "auto",
                    targetLanguage = container.settings.snapshot().targetLanguage,
                    error = "Akses layar belum aktif. Buka aplikasi dan berikan izin MediaProjection.",
                )
            )
            openApp("capture")
            return
        }

        showCard(
            ResultCardModel(
                originalText = "Memindai layar…",
                sourceLanguage = "auto",
                targetLanguage = container.settings.snapshot().targetLanguage,
                status = "OCR berjalan",
            )
        )

        val bitmap = captureWithoutOwnUi()
        if (bitmap == null) {
            showCard(
                ResultCardModel(
                    originalText = "",
                    sourceLanguage = "auto",
                    targetLanguage = container.settings.snapshot().targetLanguage,
                    error = "Gagal mengambil gambar layar. Coba aktifkan kembali akses layar.",
                )
            )
            return
        }

        try {
            val ocr = if (area != null) {
                container.ocr.cropAndRecognize(bitmap, area)
            } else {
                container.ocr.recognize(bitmap)
            }
            if (!ocr.hasText) {
                showCard(
                    ResultCardModel(
                        originalText = "",
                        sourceLanguage = "auto",
                        targetLanguage = container.settings.snapshot().targetLanguage,
                        error = "Tidak ada teks yang terdeteksi di area tersebut.",
                    )
                )
                return
            }
            translateOcr(ocr, mode)
        } finally {
            bitmap.recycle()
        }
    }

    private suspend fun translateOcr(ocr: OcrResult, mode: SelectionMode?) {
        val settings = container.settings.snapshot()
        val source = if (settings.sourceLanguage == "auto") {
            if (settings.autoDetect) ocr.detectedLanguage else "en"
        } else {
            settings.sourceLanguage
        }

        showCard(
            ResultCardModel(
                originalText = ocr.text,
                sourceLanguage = source,
                targetLanguage = settings.targetLanguage,
                detectedLanguage = ocr.detectedLanguage,
                blocks = if (mode == SelectionMode.TEXT) ocr.blocks.map { it.text } else emptyList(),
                status = "Menerjemahkan…",
            )
        )

        try {
            val translated = container.translator.translate(ocr.text, source, settings.targetLanguage)
            val result = ResultCardModel(
                originalText = ocr.text,
                translatedText = translated.text,
                sourceLanguage = source,
                targetLanguage = settings.targetLanguage,
                provider = translated.providerName,
                detectedLanguage = translated.detectedSourceLanguage ?: ocr.detectedLanguage,
                blocks = if (mode == SelectionMode.TEXT) ocr.blocks.map { it.text } else emptyList(),
                isFavorite = isFavoritePair(source, settings.targetLanguage),
            )
            showCard(result)
            container.history.save(
                originalText = ocr.text,
                translatedText = translated.text,
                sourceLanguage = source,
                targetLanguage = settings.targetLanguage,
                provider = translated.providerName,
            )
            if (settings.autoCopy) copyToClipboard(translated.text)
        } catch (e: Exception) {
            showCard(
                ResultCardModel(
                    originalText = ocr.text,
                    sourceLanguage = source,
                    targetLanguage = settings.targetLanguage,
                    detectedLanguage = ocr.detectedLanguage,
                    blocks = if (mode == SelectionMode.TEXT) ocr.blocks.map { it.text } else emptyList(),
                    error = e.message ?: "Terjemahan gagal",
                )
            )
        }
    }

    private fun translatePlainText(text: String) {
        scope.launch {
            val settings = container.settings.snapshot()
            try {
                val translated = container.translator.translate(text, settings.sourceLanguage, settings.targetLanguage)
                showCard(
                    ResultCardModel(
                        originalText = text,
                        translatedText = translated.text,
                        sourceLanguage = settings.sourceLanguage,
                        targetLanguage = settings.targetLanguage,
                        provider = translated.providerName,
                        detectedLanguage = translated.detectedSourceLanguage,
                        isFavorite = isFavoritePair(settings.sourceLanguage, settings.targetLanguage),
                    )
                )
                container.history.save(
                    originalText = text,
                    translatedText = translated.text,
                    sourceLanguage = settings.sourceLanguage,
                    targetLanguage = settings.targetLanguage,
                    provider = translated.providerName,
                )
            } catch (e: Exception) {
                showCard(
                    ResultCardModel(
                        originalText = text,
                        sourceLanguage = settings.sourceLanguage,
                        targetLanguage = settings.targetLanguage,
                        error = e.message ?: "Terjemahan gagal",
                    )
                )
            }
        }
    }

    private suspend fun isFavoritePair(source: String, target: String): Boolean {
        return "${source}->${target}" in container.settings.snapshot().favoritePairs
    }

    private suspend fun captureWithoutOwnUi(): Bitmap? {
        hideOwnUiForCapture()
        delay(220)
        return try {
            container.capture.captureFrame()
        } finally {
            restoreOwnUi()
        }
    }

    private fun hideOwnUiForCapture() {
        hiddenViews.clear()
        listOf(bubble, menu, resultCard).forEach { view ->
            if (view?.parent != null) {
                val params = view.layoutParams as? WindowManager.LayoutParams ?: return@forEach
                hiddenViews += view to params
                windowManager.removeViewImmediate(view)
            }
        }
    }

    private fun restoreOwnUi() {
        hiddenViews.forEach { (view, params) ->
            try {
                if (view.parent == null) windowManager.addView(view, params)
            } catch (e: Exception) {
                android.util.Log.w(TAG, "Could not restore overlay view", e)
            }
        }
        hiddenViews.clear()
    }

    private fun showCard(model: ResultCardModel) {
        val card = resultCard ?: createCard().also { resultCard = it }
        card.update(model)
        if (card.parent == null) {
            val metrics = resources.displayMetrics
            val width = (metrics.widthPixels - OverlayHelpers.dp(this, 24f)).coerceAtMost(OverlayHelpers.dp(this, 560f))
            val x = if (cardX < 0) (metrics.widthPixels - width) / 2 else cardX.coerceIn(0, metrics.widthPixels - width)
            val y = if (cardY < 0) metrics.heightPixels / 5 else cardY.coerceIn(0, metrics.heightPixels / 2)
            cardX = x
            cardY = y
            val params = OverlayHelpers.params(this, width, WindowManager.LayoutParams.WRAP_CONTENT, x, y)
            try {
                windowManager.addView(card, params)
            } catch (e: Exception) {
                Toast.makeText(this, "Gagal menampilkan hasil: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun createCard(): ResultCardView = ResultCardView(
        this,
        windowManager,
        ResultCardActions(
            onClose = { removeCard() },
            onCopyOriginal = { text -> copyToClipboard(text) },
            onCopyTranslation = { text -> copyToClipboard(text) },
            onTranslateAgain = {
                scope.launch {
                    val original = resultCard?.currentModel()?.originalText.orEmpty()
                    if (original.isNotBlank()) translatePlainText(original)
                }
            },
            onSwapLanguages = {
                scope.launch {
                    container.settings.swapLanguages()
                    resultCard?.currentModel()?.let { model ->
                        val swapped = container.translator.translate(
                            model.translatedText.ifBlank { model.originalText },
                            model.targetLanguage,
                            if (model.sourceLanguage == "auto") "en" else model.sourceLanguage,
                        )
                        showCard(
                            model.copy(
                                originalText = model.translatedText.ifBlank { model.originalText },
                                translatedText = swapped.text,
                                sourceLanguage = model.targetLanguage,
                                targetLanguage = if (model.sourceLanguage == "auto") "en" else model.sourceLanguage,
                                provider = swapped.providerName,
                            )
                        )
                    }
                }
            },
            onToggleFavorite = {
                scope.launch {
                    val model = resultCard?.currentModel() ?: return@launch
                    val pair = "${model.sourceLanguage}->${model.targetLanguage}"
                    container.settings.toggleFavoritePair(pair)
                    showCard(model.copy(isFavorite = pair !in container.settings.snapshot().favoritePairs))
                }
            },
            onSelectBlock = { block -> translatePlainText(block) },
        ),
    ).apply {
        onMoved = { x, y ->
            cardX = x
            cardY = y
        }
    }

    private fun copyToClipboard(text: String) {
        if (text.isBlank()) return
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("OneV Translator", text))
        Toast.makeText(this, "Teks disalin", Toast.LENGTH_SHORT).show()
    }

    private fun removeBubbleAndMenu() {
        removeMenu()
        bubble?.let { view ->
            if (view.parent != null) windowManager.removeViewImmediate(view)
        }
        bubble = null
    }

    private fun removeMenu() {
        menu?.let { view ->
            if (view.parent != null) windowManager.removeViewImmediate(view)
        }
        menu = null
    }

    private fun removeSelection() {
        selection?.let { view ->
            if (view.parent != null) windowManager.removeViewImmediate(view)
        }
        selection = null
    }

    private fun removeCard() {
        resultCard?.let { view ->
            if (view.parent != null) windowManager.removeViewImmediate(view)
        }
        resultCard = null
    }

    companion object {
        private const val TAG = "TranslatorBubbleService"

        const val ACTION_START = "com.onev.translator.bubble.START"
        const val ACTION_STOP = "com.onev.translator.bubble.STOP"
        const val ACTION_SHOW = "com.onev.translator.bubble.SHOW"
        const val ACTION_HIDE = "com.onev.translator.bubble.HIDE"
        const val ACTION_TOGGLE_MENU = "com.onev.translator.bubble.TOGGLE_MENU"
        const val ACTION_SELECT_AREA = "com.onev.translator.bubble.SELECT_AREA"
        const val ACTION_SELECT_TEXT = "com.onev.translator.bubble.SELECT_TEXT"
        const val ACTION_FULL_SCREEN = "com.onev.translator.bubble.FULL_SCREEN"
        const val ACTION_TRANSLATE_TEXT = "com.onev.translator.bubble.TRANSLATE_TEXT"
        const val EXTRA_TEXT = "com.onev.translator.bubble.EXTRA_TEXT"

        fun start(context: Context) = send(context, ACTION_START)

        fun stop(context: Context) = send(context, ACTION_STOP)

        fun show(context: Context) = send(context, ACTION_SHOW)

        fun hide(context: Context) = send(context, ACTION_HIDE)

        fun toggleMenu(context: Context) = send(context, ACTION_TOGGLE_MENU)

        fun selectArea(context: Context) = send(context, ACTION_SELECT_AREA)

        fun selectText(context: Context) = send(context, ACTION_SELECT_TEXT)

        fun fullScreen(context: Context) = send(context, ACTION_FULL_SCREEN)

        fun translateText(context: Context, text: String) {
            val intent = Intent(context, TranslatorBubbleService::class.java).apply {
                action = ACTION_TRANSLATE_TEXT
                putExtra(EXTRA_TEXT, text)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        private fun send(context: Context, action: String) {
            val intent = Intent(context, TranslatorBubbleService::class.java).apply { this.action = action }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}

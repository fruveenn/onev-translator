package com.onev.translator

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.onev.translator.capture.ScreenCaptureController
import com.onev.translator.data.HistoryRepository
import com.onev.translator.data.LibreTranslateProvider
import com.onev.translator.data.MyMemoryTranslationProvider
import com.onev.translator.data.OcrEngine
import com.onev.translator.data.SettingsRepository
import com.onev.translator.data.TranslationDatabase
import com.onev.translator.data.TranslationEngine

class OneVApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settings: SettingsRepository = SettingsRepository(appContext)

    private val database: TranslationDatabase = Room.databaseBuilder(
        appContext,
        TranslationDatabase::class.java,
        "onev_translator.db",
    ).build()

    val history: HistoryRepository = HistoryRepository(database.historyDao(), settings)
    val ocr: OcrEngine = OcrEngine()
    val capture: ScreenCaptureController = ScreenCaptureController(appContext)

    val myMemory: MyMemoryTranslationProvider = MyMemoryTranslationProvider(
        email = { settings.snapshot().translationEmail },
    )

    val libreTranslate: LibreTranslateProvider = LibreTranslateProvider(
        baseUrl = { settings.snapshot().libreBaseUrl },
        apiKey = { settings.snapshot().libreApiKey },
    )

    val translator: TranslationEngine = TranslationEngine(settings, myMemory, libreTranslate)
}

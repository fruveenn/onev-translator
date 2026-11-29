package com.onev.translator.data

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class OcrLine(val text: String, val boundingBox: Rect?)
data class OcrBlock(val text: String, val boundingBox: Rect?, val lines: List<OcrLine>)
data class OcrResult(
    val text: String,
    val blocks: List<OcrBlock>,
    val detectedLanguage: String,
) {
    val hasText: Boolean get() = text.isNotBlank()
}

/**
 * Bundled on-device ML Kit recognizers. Latin, Chinese, Japanese, Korean and Devanagari models are
 * tried on a background dispatcher and the most complete result wins. Arabic/Cyrillic text is
 * detected by the language detector but OCR quality depends on the Latin model.
 */
class OcrEngine {
    private val recognizers: List<TextRecognizer> = listOf(
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS),
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build()),
        TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build()),
        TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build()),
        TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build()),
    )

    suspend fun recognize(bitmap: Bitmap): OcrResult = withContext(Dispatchers.Default) {
        val image = InputImage.fromBitmap(bitmap, 0)
        val visionText = recognizers.mapNotNull { recognizer ->
            try {
                Tasks.await(recognizer.process(image))
            } catch (e: Exception) {
                null
            }
        }.maxByOrNull { it.text.trim().length }

        if (visionText == null || visionText.text.isBlank()) {
            return@withContext OcrResult("", emptyList(), "auto")
        }

        val blocks = visionText.textBlocks.map { block ->
            OcrBlock(
                text = block.text,
                boundingBox = block.boundingBox,
                lines = block.lines.map { line -> OcrLine(line.text, line.boundingBox) },
            )
        }
        OcrResult(
            text = visionText.text,
            blocks = blocks,
            detectedLanguage = LanguageDetector.detect(visionText.text),
        )
    }

    suspend fun cropAndRecognize(source: Bitmap, area: Rect): OcrResult {
        val bitmap = crop(source, area)
        val result = recognize(bitmap)
        bitmap.recycle()
        return result
    }

    fun crop(source: Bitmap, area: Rect): Bitmap {
        val left = area.left.coerceIn(0, source.width - 1)
        val top = area.top.coerceIn(0, source.height - 1)
        val right = area.right.coerceIn(left + 1, source.width)
        val bottom = area.bottom.coerceIn(top + 1, source.height)
        return Bitmap.createBitmap(source, left, top, right - left, bottom - top)
    }

    fun close() = recognizers.forEach { it.close() }
}

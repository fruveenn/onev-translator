package com.onev.translator.capture

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Holds the MediaProjection token for the duration of a user-approved translation session.
 * Frames are converted directly in memory; this class never writes screenshots to disk.
 */
class ScreenCaptureController(private val context: Context) {
    private val manager = context.getSystemService(MediaProjectionManager::class.java)
    private val captureLock = Mutex()

    @Volatile
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    val isActive: Boolean get() = projection != null

    fun start(resultData: Intent) {
        stop()
        val manager = checkNotNull(manager) { "MediaProjectionManager unavailable" }
        val mediaProjection = manager.getMediaProjection(Activity.RESULT_OK, resultData)
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        val display = mediaProjection.createVirtualDisplay(
            "OneVTranslatorCapture",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            Handler(Looper.getMainLooper()),
        )

        projection = mediaProjection
        virtualDisplay = display
        imageReader = reader
        _active.value = true

        mediaProjection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                Log.i(TAG, "MediaProjection stopped by system or user")
                stop()
            }
        }, Handler(Looper.getMainLooper()))
    }

    suspend fun captureFrame(): Bitmap? = withContext(Dispatchers.IO) {
        captureLock.withLock {
            val reader = imageReader
            if (reader == null || !isActive) return@withLock null

            repeat(12) { attempt ->
                val image = reader.acquireLatestImage()
                if (image != null) {
                    try {
                        return@withLock imageToBitmap(image)
                    } finally {
                        image.close()
                    }
                }
                if (attempt < 11) delay(70)
            }
            null
        }
    }

    @Synchronized
    fun stop() {
        try {
            val current = projection
            projection = null
            _active.value = false
            virtualDisplay?.release()
            virtualDisplay = null
            imageReader?.close()
            imageReader = null
            current?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error while stopping capture", e)
        }
    }

    private fun imageToBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        buffer.rewind()

        val pixelStride = plane.pixelStride.coerceAtLeast(1)
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width
        val paddedWidth = image.width + (rowPadding / pixelStride)

        val padded = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(buffer)

        val result = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
        Canvas(result).drawBitmap(padded, 0f, 0f, null)
        padded.recycle()
        return result
    }

    private companion object {
        const val TAG = "ScreenCaptureController"
    }
}

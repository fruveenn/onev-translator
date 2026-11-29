package com.onev.translator

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.onev.translator.service.ScreenCaptureService
import com.onev.translator.service.TranslatorBubbleService
import com.onev.translator.ui.MainViewModel
import com.onev.translator.ui.MainViewModelFactory
import com.onev.translator.ui.OneVApp
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private lateinit var container: AppContainer

    private val overlayPermission = MutableStateFlow(false)
    private val notificationPermission = MutableStateFlow(false)
    private val incomingRoute = MutableStateFlow<String?>(null)

    private val overlayLauncher: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            refreshPermissions()
        }

    private val notificationLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            refreshPermissions()
        }

    private val captureLauncher: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                ScreenCaptureService.start(this, result.data!!)
            }
        }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        container = (application as OneVApplication).container
        refreshPermissions()
        incomingRoute.value = intent?.getStringExtra(EXTRA_ROUTE)

        val viewModel = ViewModelProvider(this, MainViewModelFactory(container))[MainViewModel::class.java]

        setContent {
            val overlayGranted by overlayPermission.collectAsState()
            val notificationGranted by notificationPermission.collectAsState()
            val captureGranted by container.capture.active.collectAsState()
            val route by incomingRoute.collectAsState()

            OneVApp(
                viewModel = viewModel,
                overlayGranted = overlayGranted,
                notificationGranted = notificationGranted,
                captureGranted = captureGranted,
                showNotificationPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                incomingRoute = route,
                onRequestOverlay = { requestOverlayPermission() },
                onRequestNotification = { requestNotificationPermission() },
                onRequestCapture = { requestCapturePermission() },
                onStartBubble = { startBubble() },
                onStopBubble = { TranslatorBubbleService.stop(this) },
                onSelectArea = { TranslatorBubbleService.selectArea(this) },
                onSelectText = { TranslatorBubbleService.selectText(this) },
                onFullScreen = { TranslatorBubbleService.fullScreen(this) },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingRoute.value = intent.getStringExtra(EXTRA_ROUTE)
    }

    private fun refreshPermissions() {
        overlayPermission.value = Settings.canDrawOverlays(this)
        notificationPermission.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) return
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName"),
        )
        overlayLauncher.launch(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        notificationLauncher.launch(POST_NOTIFICATIONS)
    }

    private fun requestCapturePermission() {
        val manager = getSystemService(MediaProjectionManager::class.java)
        captureLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun startBubble() {
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
            return
        }
        TranslatorBubbleService.start(this)
    }

    companion object {
        const val EXTRA_ROUTE = "com.onev.translator.EXTRA_ROUTE"
    }
}

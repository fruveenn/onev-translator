package com.onev.translator.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onev.translator.data.LanguageCatalog
import com.onev.translator.ui.MainViewModel
import com.onev.translator.ui.components.PermissionCard
import com.onev.translator.ui.components.WideButton

@Composable
fun OnboardingScreen(
    viewModel: MainViewModel,
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    captureGranted: Boolean,
    showNotificationPermission: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestNotification: () -> Unit,
    onRequestCapture: () -> Unit,
    onFinish: () -> Unit,
) {
    var page by remember { mutableIntStateOf(0) }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(3) { index ->
                Text(
                    text = if (index == page) "●" else "○",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }

        when (page) {
            0 -> WelcomePage()
            1 -> PermissionPage(
                overlayGranted = overlayGranted,
                notificationGranted = notificationGranted,
                captureGranted = captureGranted,
                showNotificationPermission = showNotificationPermission,
                onRequestOverlay = onRequestOverlay,
                onRequestNotification = onRequestNotification,
                onRequestCapture = onRequestCapture,
            )
            else -> LanguagePage(viewModel = viewModel)
        }

        Spacer(Modifier.weight(1f, fill = false))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (page > 0) {
                WideButton(
                    text = "Kembali",
                    filled = false,
                    modifier = Modifier.weight(1f),
                    onClick = { page-- },
                )
            }
            WideButton(
                text = when (page) {
                    0 -> "Mulai"
                    1 -> "Lanjut"
                    else -> "Selesai"
                },
                modifier = Modifier.weight(1f),
                onClick = {
                    if (page < 2) {
                        page++
                    } else if (overlayGranted) {
                        onFinish()
                    }
                },
            )
        }
        if (page == 1 && !overlayGranted) {
            Text(
                "Izin overlay wajib diberikan secara manual melalui pengaturan Android.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun WelcomePage() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("🌐", style = MaterialTheme.typography.displayLarge)
        Text(
            "OneV Translator",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "Terjemahkan teks langsung dari layar HP tanpa berpindah aplikasi.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            "• Bubble mengambang yang bisa dipindah dan disembunyikan\n" +
                "• Pilih area, pilih teks via OCR, atau layar penuh\n" +
                "• Deteksi bahasa otomatis dan penyedia yang dapat diganti",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun PermissionPage(
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    captureGranted: Boolean,
    showNotificationPermission: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestNotification: () -> Unit,
    onRequestCapture: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Izin yang dibutuhkan", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Semua izin diminta oleh Anda. Aplikasi tidak mengaktifkan overlay atau merekam layar secara diam-diam.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PermissionCard(
            title = "Tampil di atas aplikasi lain",
            description = "Diperlukan untuk bubble dan kotak pemilih teks.",
            granted = overlayGranted,
            actionLabel = "Berikan",
            onAction = onRequestOverlay,
        )
        if (showNotificationPermission) {
            PermissionCard(
                title = "Notifikasi",
                description = "Menampilkan status layanan dan tombol sembunyikan.",
                granted = notificationGranted,
                actionLabel = "Izinkan",
                onAction = onRequestNotification,
            )
        }
        PermissionCard(
            title = "Akses layar",
            description = "Diperlukan saat Anda memilih mode OCR atau layar penuh. Gambar tidak disimpan ke disk.",
            granted = captureGranted,
            actionLabel = "Aktifkan",
            onAction = onRequestCapture,
        )
    }
}

@Composable
private fun LanguagePage(viewModel: MainViewModel) {
    val target = LanguageCatalog.get("id")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Bahasa hasil terjemahan", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Pilih bahasa tujuan. Anda dapat mengubahnya kapan saja di Pengaturan.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LanguageCatalog.targetLanguages().take(8).chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { language ->
                    WideButton(
                        text = "${language.flag} ${language.name}",
                        modifier = Modifier.weight(1f),
                        filled = language.code == target.code,
                        onClick = { viewModel.setTarget(language.code) },
                    )
                }
            }
        }
    }
}

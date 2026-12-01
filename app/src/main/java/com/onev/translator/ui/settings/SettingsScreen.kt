package com.onev.translator.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onev.translator.ui.MainViewModel
import com.onev.translator.ui.components.LabeledTextField
import com.onev.translator.ui.components.PermissionCard
import com.onev.translator.ui.components.SectionCard
import com.onev.translator.ui.components.WideButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    overlayGranted: Boolean,
    captureGranted: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestCapture: () -> Unit,
    onStartBubble: () -> Unit,
    onStopBubble: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val settings by viewModel.settings.collectAsState()
    val scroll = rememberScrollState()

    var libreUrl by remember { mutableStateOf(settings.libreBaseUrl) }
    var libreKey by remember { mutableStateOf(settings.libreApiKey) }
    var email by remember { mutableStateOf(settings.translationEmail) }

    LaunchedEffect(settings.libreBaseUrl) { if (libreUrl != settings.libreBaseUrl) libreUrl = settings.libreBaseUrl }
    LaunchedEffect(settings.libreApiKey) { if (libreKey != settings.libreApiKey) libreKey = settings.libreApiKey }
    LaunchedEffect(settings.translationEmail) { if (email != settings.translationEmail) email = settings.translationEmail }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Pengaturan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SectionCard(title = "Tampilan") {
            Text("Tema", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("system" to "Sistem", "light" to "Terang", "dark" to "Gelap", "black" to "Hitam", "blue" to "Biru").forEach { (value, label) ->
                    FilterChip(
                        selected = settings.theme == value,
                        onClick = { viewModel.setTheme(value) },
                        label = { Text(label) },
                    )
                }
            }
        }

        SectionCard(title = "Izin dan layanan") {
            PermissionCard(
                title = "Overlay",
                description = if (overlayGranted) "Bubble diizinkan tampil di atas aplikasi lain."
                else "Bubble belum bisa ditampilkan.",
                granted = overlayGranted,
                actionLabel = "Berikan",
                onAction = onRequestOverlay,
            )
            Spacer(Modifier.height(8.dp))
            PermissionCard(
                title = "Akses layar",
                description = if (captureGranted) "Sesi MediaProjection aktif." else "OCR layar belum aktif.",
                granted = captureGranted,
                actionLabel = "Aktifkan",
                onAction = onRequestCapture,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WideButton("Mulai Bubble", modifier = Modifier.weight(1f), filled = false) {
                    if (!overlayGranted) onRequestOverlay() else onStartBubble()
                }
                WideButton("Hentikan", modifier = Modifier.weight(1f), filled = false, onClick = onStopBubble)
            }
        }

        SectionCard(title = "Penyedia terjemahan") {
            Text(
                "Penyedia dapat diganti. Kunci API tidak pernah ditanam di source code.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.provider == "mymemory",
                    onClick = { viewModel.setProvider("mymemory") },
                    label = { Text("MyMemory") },
                )
                FilterChip(
                    selected = settings.provider == "libretranslate",
                    onClick = { viewModel.setProvider("libretranslate") },
                    label = { Text("LibreTranslate") },
                )
            }
            Spacer(Modifier.height(10.dp))
            ToggleRow(
                label = "Gunakan fallback penyedia lain saat gagal",
                checked = settings.fallbackEnabled,
                onChange = viewModel::setFallback,
            )
            Spacer(Modifier.height(8.dp))
            LabeledTextField(
                label = "LibreTranslate base URL",
                value = libreUrl,
                onValueChange = { libreUrl = it; viewModel.setLibreUrl(it) },
            )
            Spacer(Modifier.height(8.dp))
            LabeledTextField(
                label = "LibreTranslate API key (opsional)",
                value = libreKey,
                onValueChange = { libreKey = it; viewModel.setLibreKey(it) },
            )
            Spacer(Modifier.height(8.dp))
            LabeledTextField(
                label = "Email MyMemory (opsional, kuota lebih besar)",
                value = email,
                onValueChange = { email = it; viewModel.setEmail(it) },
            )
        }

        SectionCard(title = "Perilaku") {
            ToggleRow("Deteksi bahasa otomatis", settings.autoDetect, viewModel::setAutoDetect)
            ToggleRow("Salin hasil otomatis", settings.autoCopy, viewModel::setAutoCopy)
            ToggleRow("Simpan riwayat", settings.historyEnabled, viewModel::setHistoryEnabled)
            ToggleRow("Tampilkan teks asli di kartu", settings.showOriginal, viewModel::setShowOriginal)
        }

        SectionCard(title = "Bahasa") {
            WideButton("Pilih bahasa asal", filled = false) { onNavigate("language/source") }
            Spacer(Modifier.height(8.dp))
            WideButton("Pilih bahasa tujuan", filled = false) { onNavigate("language/target") }
        }

        SectionCard(title = "Data") {
            WideButton("Hapus semua riwayat", filled = false, onClick = viewModel::clearHistory)
            Spacer(Modifier.height(8.dp))
            WideButton("Ulangi onboarding", filled = false) { viewModel.setOnboardingComplete(false) }
        }

        val uriHandler = LocalUriHandler.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                "© 2026 ONEV",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Instagram: @fruv3nnn",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { uriHandler.openUri("https://instagram.com/fruv3nnn") },
            )
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch) { onChange(it) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = null)
    }
}

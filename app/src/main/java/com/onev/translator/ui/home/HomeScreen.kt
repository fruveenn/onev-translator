package com.onev.translator.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onev.translator.data.LanguageCatalog
import com.onev.translator.ui.MainViewModel
import com.onev.translator.ui.components.HistoryItem
import com.onev.translator.ui.components.LabeledTextField
import com.onev.translator.ui.components.SectionCard
import com.onev.translator.ui.components.WideButton
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    overlayGranted: Boolean,
    captureGranted: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestCapture: () -> Unit,
    onStartBubble: () -> Unit,
    onStopBubble: () -> Unit,
    onSelectArea: () -> Unit,
    onSelectText: () -> Unit,
    onFullScreen: () -> Unit,
    onLanguagePicker: (String) -> Unit,
) {
    val settings by viewModel.settings.collectAsState()
    val recent by viewModel.recent.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun runTranslation(text: String) {
        if (text.isBlank()) return
        scope.launch {
            busy = true
            error = null
            try {
                val result = viewModel.translate(text, settings.sourceLanguage, settings.targetLanguage)
                output = result.text
                viewModel.saveHistory(
                    original = text,
                    translated = result.text,
                    source = settings.sourceLanguage,
                    target = settings.targetLanguage,
                    provider = result.providerName,
                )
            } catch (e: Exception) {
                error = e.message ?: "Terjemahan gagal"
                output = ""
            } finally {
                busy = false
            }
        }
    }

    fun requireScreenAccess(action: () -> Unit) {
        if (!overlayGranted) {
            onRequestOverlay()
            return
        }
        if (!captureGranted) {
            onRequestCapture()
            return
        }
        action()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            "Terjemahan Instan",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        SectionCard(title = "Bahasa") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onLanguagePicker("source") },
                ) {
                    val source = LanguageCatalog.get(settings.sourceLanguage)
                    Text("${source.flag} ${source.name}")
                }
                androidx.compose.material3.IconButton(onClick = { viewModel.swapLanguages() }) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Tukar bahasa")
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onLanguagePicker("target") },
                ) {
                    val target = LanguageCatalog.get(settings.targetLanguage)
                    Text("${target.flag} ${target.name}")
                }
            }
            val pair = "${settings.sourceLanguage}->${settings.targetLanguage}"
            val favorite = pair in settings.favoritePairs
            Text(
                if (favorite) "★ Pasangan bahasa favorit" else "Pasangan bahasa ini belum difavoritkan",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        SectionCard(title = "Mode layar") {
            ModeButton("Pilih Area", "Pilih kotak teks tertentu", Icons.Default.CropFree) {
                requireScreenAccess(onSelectArea)
            }
            ModeButton("Pilih Teks", "OCR lalu pilih potongan teks", Icons.Default.TextFields) {
                requireScreenAccess(onSelectText)
            }
            ModeButton("Layar Penuh", "Deteksi semua teks terlihat", Icons.Default.Fullscreen) {
                requireScreenAccess(onFullScreen)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WideButton(
                    text = "Mulai Bubble",
                    modifier = Modifier.weight(1f),
                    filled = false,
                    onClick = {
                        if (!overlayGranted) onRequestOverlay() else onStartBubble()
                    },
                )
                WideButton(
                    text = "Hentikan",
                    modifier = Modifier.weight(1f),
                    filled = false,
                    onClick = onStopBubble,
                )
            }
            Text(
                "Status: " + if (overlayGranted) "Izin overlay aktif" else "Izin overlay belum diberikan",
                style = MaterialTheme.typography.labelSmall,
                color = if (overlayGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        SectionCard(title = "Terjemahkan teks") {
            LabeledTextField(
                label = "Teks asli",
                value = input,
                onValueChange = { input = it },
                minLines = 3,
                maxLines = 5,
            )
            Spacer(Modifier.height(8.dp))
            WideButton(
                text = if (busy) "Menerjemahkan…" else "Terjemahkan",
                onClick = { runTranslation(input) },
            )
            if (error != null) {
                Text(
                    error.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (output.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text("Hasil", style = MaterialTheme.typography.labelMedium)
                Text(output, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("OneV Translator", output))
                        Toast.makeText(context, "Hasil disalin", Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Text("Salin hasil")
                }
            }
        }

        if (recent.isNotEmpty()) {
            SectionCard(title = "Terjemahan terakhir") {
                recent.forEach { record ->
                    HistoryItem(
                        original = record.originalText,
                        translated = record.translatedText,
                        meta = "${LanguageCatalog.get(record.sourceLanguage).name} → ${LanguageCatalog.get(record.targetLanguage).name}",
                        favorite = record.isFavorite,
                        onFavorite = { viewModel.toggleFavorite(record) },
                        onDelete = { viewModel.delete(record) },
                        onClick = {
                            input = record.originalText
                            runTranslation(record.originalText)
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ModeButton(title: String, description: String, icon: ImageVector, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
    ) {
        Icon(icon, null)
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.labelSmall)
        }
    }
}

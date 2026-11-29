package com.onev.translator.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onev.translator.data.LanguageCatalog
import com.onev.translator.ui.MainViewModel

@Composable
fun LanguagePickerScreen(
    viewModel: MainViewModel,
    kind: String,
    onSelect: (String) -> Unit,
) {
    val settings by viewModel.settings.collectAsState()
    var query by remember { mutableStateOf("") }
    val current = if (kind == "source") settings.sourceLanguage else settings.targetLanguage
    val languages = LanguageCatalog.search(query, includeAuto = kind == "source")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            if (kind == "source") "Bahasa asal" else "Bahasa tujuan",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Cari bahasa atau kode") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
        Text(
            "${languages.size} bahasa tersedia",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(languages, key = { it.code }) { language ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(language.code) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(language.flag, style = MaterialTheme.typography.titleLarge)
                    Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(language.name, fontWeight = FontWeight.Medium)
                        Text(
                            language.nativeName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        language.code,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (language.code == current) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Dipilih",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

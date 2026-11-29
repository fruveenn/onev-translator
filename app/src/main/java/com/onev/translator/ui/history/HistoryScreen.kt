package com.onev.translator.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onev.translator.data.LanguageCatalog
import com.onev.translator.ui.MainViewModel
import com.onev.translator.ui.components.HistoryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    favoritesOnly: Boolean = false,
    onUseRecord: (String) -> Unit = {},
) {
    val all by viewModel.history.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val records = if (favoritesOnly) favorites else all
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            if (favoritesOnly) "Favorit" else "Riwayat Terjemahan",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "${records.size} entri tersimpan di perangkat",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 6.dp),
        )

        if (records.isEmpty()) {
            Text(
                if (favoritesOnly) "Belum ada pasangan bahasa/entri favorit."
                else "Belum ada riwayat. Terjemahkan teks pertamamu!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(records, key = { it.id }) { record ->
                    HistoryItem(
                        original = record.originalText,
                        translated = record.translatedText,
                        meta = "${LanguageCatalog.get(record.sourceLanguage).name} → " +
                            "${LanguageCatalog.get(record.targetLanguage).name} · " +
                            formatter.format(Date(record.createdAt)),
                        favorite = record.isFavorite,
                        onFavorite = { viewModel.toggleFavorite(record) },
                        onDelete = { viewModel.delete(record) },
                        onClick = { onUseRecord(record.originalText) },
                    )
                }
            }
        }
    }
}

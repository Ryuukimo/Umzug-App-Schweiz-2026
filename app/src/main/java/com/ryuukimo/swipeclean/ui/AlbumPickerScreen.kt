package com.ryuukimo.swipeclean.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ryuukimo.swipeclean.GalleryViewModel
import com.ryuukimo.swipeclean.Screen
import com.ryuukimo.swipeclean.UiState
import com.ryuukimo.swipeclean.data.Album

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumPickerScreen(viewModel: GalleryViewModel, state: UiState) {
    var showResetDialog by remember { mutableStateOf(false) }
    val albums = viewModel.albums()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SwipeClean") },
                actions = {
                    if (state.trash.isNotEmpty()) {
                        IconButton(onClick = { viewModel.navigateTo(Screen.Review) }) {
                            BadgedBox(badge = { Badge { Text("${state.trash.size}") } }) {
                                Icon(Icons.Default.Delete, contentDescription = "Löschliste")
                            }
                        }
                    }
                    IconButton(onClick = { showResetDialog = true }) {
                        Icon(Icons.Default.RestartAlt, contentDescription = "Fortschritt zurücksetzen")
                    }
                },
            )
        },
    ) { padding ->
        val remaining = state.remainingItems.size
        if (remaining == 0) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎉", style = MaterialTheme.typography.displayLarge)
                    Text(
                        "Alles durchsortiert!",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        "Du hast alle ${state.allItems.size} Dateien durchgesehen. " +
                            "Über den Knopf oben rechts kannst du von vorn beginnen.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        } else {
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(albums, key = { it.bucketId ?: -1L }) { album ->
                    AlbumRow(
                        album = album,
                        isAll = album.bucketId == null,
                        onClick = { viewModel.openAlbum(album) },
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Fortschritt zurücksetzen?") },
            text = {
                Text(
                    "Alle als \"behalten\" markierten Fotos und Videos werden wieder " +
                        "zum Sortieren angezeigt. Es wird dabei nichts gelöscht."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetProgress()
                    showResetDialog = false
                }) { Text("Zurücksetzen") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Abbrechen") }
            },
        )
    }
}

@Composable
private fun AlbumRow(album: Album, isAll: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (isAll) Icons.Default.PhotoLibrary else Icons.Default.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (isAll) "Alle Fotos & Videos" else album.name,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "${album.itemCount} zu sortieren",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

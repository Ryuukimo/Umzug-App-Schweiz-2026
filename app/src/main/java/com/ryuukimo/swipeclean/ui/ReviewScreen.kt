package com.ryuukimo.swipeclean.ui

import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ryuukimo.swipeclean.GalleryViewModel
import com.ryuukimo.swipeclean.Screen
import com.ryuukimo.swipeclean.UiState
import com.ryuukimo.swipeclean.data.MediaItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(viewModel: GalleryViewModel, state: UiState) {
    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDeleteFinished(result.resultCode == Activity.RESULT_OK)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Löschliste (${state.trash.size})") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Sort) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
        bottomBar = {
            if (state.trash.isNotEmpty()) {
                Surface(tonalElevation = 3.dp) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Gibt ${formatBytes(state.trashBytes)} Speicherplatz frei",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    viewModel.buildTrashRequest()?.let { pendingIntent ->
                                        deleteLauncher.launch(
                                            IntentSenderRequest.Builder(pendingIntent.intentSender)
                                                .build()
                                        )
                                    }
                                } else {
                                    viewModel.deleteLegacy()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Text(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    "  ${state.trash.size} Dateien in den Papierkorb"
                                } else {
                                    "  ${state.trash.size} Dateien endgültig löschen"
                                }
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        if (state.trash.isEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Nichts zum Löschen vorgemerkt.\nWische beim Sortieren nach links " +
                        "oder tippe auf den roten Knopf.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Text(
                    "Tippe auf ein Bild, um es doch zu behalten.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(104.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.trash, key = { it.id }) { item ->
                        TrashTile(item, onRestore = { viewModel.restoreFromTrash(item) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashTile(item: MediaItem, onRestore: () -> Unit) {
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onRestore),
    ) {
        MediaImage(item, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (item.isVideo) {
            Icon(
                Icons.Default.PlayCircle,
                contentDescription = "Video",
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp),
            )
        }
        Text(
            formatBytes(item.sizeBytes),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp),
        )
    }
}

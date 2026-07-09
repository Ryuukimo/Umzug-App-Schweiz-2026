package com.ryuukimo.swipeclean.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ryuukimo.swipeclean.GalleryViewModel
import com.ryuukimo.swipeclean.Screen
import com.ryuukimo.swipeclean.UiState
import com.ryuukimo.swipeclean.data.MediaItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeScreen(viewModel: GalleryViewModel, state: UiState) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.selectedAlbumName.ifBlank { "Alle Fotos & Videos" },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (state.currentItem != null) {
                            Text(
                                "${state.index + 1} / ${state.queue.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Albums) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Review) }) {
                        BadgedBox(
                            badge = {
                                if (state.trash.isNotEmpty()) Badge { Text("${state.trash.size}") }
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Löschliste")
                        }
                    }
                },
            )
        },
    ) { padding ->
        val item = state.currentItem
        if (item == null) {
            DoneContent(viewModel, state, Modifier.padding(padding))
        } else {
            key(item.id) {
                var pendingDecision by remember { mutableStateOf<Boolean?>(null) }
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        // Nächstes Bild schemenhaft im Hintergrund (Karten-Stapel-Effekt)
                        state.nextItem?.let { next ->
                            if (!next.isVideo) {
                                MediaImage(
                                    next,
                                    Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 0.94f
                                            scaleY = 0.94f
                                            alpha = 0.35f
                                        },
                                )
                            }
                        }
                        SwipeableCard(
                            pendingDecision = pendingDecision,
                            onDecision = { keep ->
                                if (keep) viewModel.keepCurrent() else viewModel.trashCurrent()
                            },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (item.isVideo) {
                                VideoPlayer(item.uri, Modifier.fillMaxSize())
                            } else {
                                MediaImage(item, Modifier.fillMaxSize())
                            }
                            InfoOverlay(item, Modifier.align(Alignment.BottomStart))
                        }
                    }
                    DecisionButtons(
                        canUndo = state.canUndo,
                        onUndo = { viewModel.undo() },
                        onKeep = { pendingDecision = true },
                        onTrash = { pendingDecision = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoOverlay(item: MediaItem, modifier: Modifier = Modifier) {
    Column(
        modifier
            .padding(12.dp)
            .background(Color(0x99000000), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            formatDate(item.dateMillis),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
        )
        val details = buildString {
            append(formatBytes(item.sizeBytes))
            if (item.isVideo) {
                append(" · Video ")
                append(formatDuration(item.durationMs))
            }
        }
        Text(
            details,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xCCFFFFFF),
        )
    }
}

@Composable
private fun DecisionButtons(
    canUndo: Boolean,
    onUndo: () -> Unit,
    onKeep: () -> Unit,
    onTrash: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onUndo, enabled = canUndo) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Rückgängig")
        }
        FloatingActionButton(
            onClick = onTrash,
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = Color.White,
            modifier = Modifier.size(76.dp),
        ) {
            Icon(Icons.Default.Close, contentDescription = "Löschen", Modifier.size(36.dp))
        }
        FloatingActionButton(
            onClick = onKeep,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier.size(76.dp),
        ) {
            Icon(Icons.Default.Check, contentDescription = "Behalten", Modifier.size(36.dp))
        }
        // Platzhalter, damit rot/grün mittig bleiben
        Box(Modifier.size(40.dp))
    }
}

/**
 * Karte, die per Fingerwisch nach links (löschen) oder rechts (behalten)
 * weggeschoben werden kann. Buttons lösen dieselbe Animation über
 * [pendingDecision] aus.
 */
@Composable
private fun SwipeableCard(
    pendingDecision: Boolean?,
    onDecision: (keep: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(1000f) }
    val threshold = width * 0.3f

    LaunchedEffect(pendingDecision) {
        val decision = pendingDecision ?: return@LaunchedEffect
        offsetX.animateTo(if (decision) width * 1.3f else -width * 1.3f, tween(220))
        onDecision(decision)
    }

    Box(
        modifier
            .onSizeChanged { width = it.width.toFloat() }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                    },
                    onDragEnd = {
                        scope.launch {
                            when {
                                offsetX.value > threshold -> {
                                    offsetX.animateTo(width * 1.3f, tween(180))
                                    onDecision(true)
                                }
                                offsetX.value < -threshold -> {
                                    offsetX.animateTo(-width * 1.3f, tween(180))
                                    onDecision(false)
                                }
                                else -> offsetX.animateTo(0f, spring())
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { offsetX.animateTo(0f, spring()) }
                    },
                )
            }
            .graphicsLayer {
                translationX = offsetX.value
                rotationZ = (offsetX.value / width) * 10f
            },
    ) {
        content()

        val fraction = (offsetX.value / threshold).coerceIn(-1f, 1f)
        if (fraction > 0.03f) {
            DecisionOverlay(
                text = "BEHALTEN",
                color = Color(0xFF4CAF50),
                alpha = fraction,
                alignment = Alignment.TopStart,
            )
        } else if (fraction < -0.03f) {
            DecisionOverlay(
                text = "LÖSCHEN",
                color = Color(0xFFE53935),
                alpha = -fraction,
                alignment = Alignment.TopEnd,
            )
        }
    }
}

@Composable
private fun BoxScope.DecisionOverlay(
    text: String,
    color: Color,
    alpha: Float,
    alignment: Alignment,
) {
    Box(
        Modifier
            .matchParentSize()
            .background(color.copy(alpha = alpha * 0.25f)),
    )
    Text(
        text,
        color = color,
        fontWeight = FontWeight.Black,
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier
            .align(alignment)
            .padding(24.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(Color(0x66000000), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
private fun DoneContent(viewModel: GalleryViewModel, state: UiState, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("✅", style = MaterialTheme.typography.displayLarge)
        Text(
            "Alles durchsortiert!",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 12.dp),
        )
        if (state.trash.isNotEmpty()) {
            Text(
                "${state.trash.size} Dateien sind zum Löschen vorgemerkt " +
                    "(${formatBytes(state.trashBytes)}).",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            )
            Button(onClick = { viewModel.navigateTo(Screen.Review) }) {
                Text("Löschliste ansehen")
            }
        } else {
            Text(
                "In diesem Album gibt es nichts mehr zu sortieren.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            )
        }
        OutlinedButton(
            onClick = { viewModel.navigateTo(Screen.Albums) },
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text("Zurück zur Übersicht")
        }
    }
}

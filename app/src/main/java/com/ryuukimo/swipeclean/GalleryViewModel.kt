package com.ryuukimo.swipeclean

import android.app.Application
import android.app.PendingIntent
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ryuukimo.swipeclean.data.Album
import com.ryuukimo.swipeclean.data.MediaItem
import com.ryuukimo.swipeclean.data.MediaRepository
import com.ryuukimo.swipeclean.data.ProgressStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { Albums, Sort, Review }

data class UiState(
    val loading: Boolean = true,
    val allItems: List<MediaItem> = emptyList(),
    val keptIds: Set<Long> = emptySet(),
    val screen: Screen = Screen.Albums,
    val selectedAlbumName: String = "",
    val queue: List<MediaItem> = emptyList(),
    val index: Int = 0,
    val trash: List<MediaItem> = emptyList(),
    val canUndo: Boolean = false,
) {
    /** Alles, was noch nicht als "behalten" markiert wurde. */
    val remainingItems: List<MediaItem> get() = allItems.filter { it.id !in keptIds }
    val currentItem: MediaItem? get() = queue.getOrNull(index)
    val nextItem: MediaItem? get() = queue.getOrNull(index + 1)
    val trashBytes: Long get() = trash.sumOf { it.sizeBytes }
}

class GalleryViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MediaRepository(app.contentResolver)
    private val progress = ProgressStore(app)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private data class Decision(val item: MediaItem, val kept: Boolean)

    private val history = ArrayDeque<Decision>()

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val items = repository.loadAll()
            val kept = progress.keptIds.first()
            _state.update { it.copy(loading = false, allItems = items, keptIds = kept) }
        }
    }

    fun albums(): List<Album> {
        val remaining = _state.value.remainingItems
        val grouped = remaining
            .groupBy { it.bucketId }
            .map { (bucketId, items) ->
                Album(bucketId, items.first().bucketName.ifBlank { "Unbenannt" }, items.size)
            }
            .sortedByDescending { it.itemCount }
        return listOf(Album(null, "", remaining.size)) + grouped
    }

    fun openAlbum(album: Album) {
        val s = _state.value
        val trashIds = s.trash.map { it.id }.toSet()
        val queue = s.remainingItems
            .filter { album.bucketId == null || it.bucketId == album.bucketId }
            .filter { it.id !in trashIds }
        history.clear()
        _state.update {
            it.copy(
                screen = Screen.Sort,
                selectedAlbumName = album.name,
                queue = queue,
                index = 0,
                canUndo = false,
            )
        }
    }

    fun keepCurrent() {
        val item = _state.value.currentItem ?: return
        history.addLast(Decision(item, kept = true))
        viewModelScope.launch { progress.addKept(item.id) }
        _state.update {
            it.copy(keptIds = it.keptIds + item.id, index = it.index + 1, canUndo = true)
        }
    }

    fun trashCurrent() {
        val item = _state.value.currentItem ?: return
        history.addLast(Decision(item, kept = false))
        _state.update {
            it.copy(trash = it.trash + item, index = it.index + 1, canUndo = true)
        }
    }

    fun undo() {
        val decision = history.removeLastOrNull() ?: return
        if (decision.kept) {
            viewModelScope.launch { progress.removeKept(decision.item.id) }
            _state.update {
                it.copy(
                    keptIds = it.keptIds - decision.item.id,
                    index = (it.index - 1).coerceAtLeast(0),
                    canUndo = history.isNotEmpty(),
                )
            }
        } else {
            _state.update {
                it.copy(
                    trash = it.trash - decision.item,
                    index = (it.index - 1).coerceAtLeast(0),
                    canUndo = history.isNotEmpty(),
                )
            }
        }
    }

    /** Im Review-Screen: Datei aus der Löschliste nehmen und doch behalten. */
    fun restoreFromTrash(item: MediaItem) {
        viewModelScope.launch { progress.addKept(item.id) }
        history.clear()
        _state.update {
            it.copy(
                trash = it.trash - item,
                keptIds = it.keptIds + item.id,
                canUndo = false,
            )
        }
    }

    /**
     * Ab Android 11: System-Dialog, der alle markierten Dateien in den
     * Papierkorb verschiebt (in der Samsung-Galerie 30 Tage wiederherstellbar).
     */
    fun buildTrashRequest(): PendingIntent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val uris = _state.value.trash.map { it.uri }
        if (uris.isEmpty()) return null
        return MediaStore.createTrashRequest(
            getApplication<Application>().contentResolver, uris, true
        )
    }

    /** Android 8-10: direktes Löschen über den ContentResolver. */
    fun deleteLegacy() {
        viewModelScope.launch {
            val resolver = getApplication<Application>().contentResolver
            withContext(Dispatchers.IO) {
                _state.value.trash.forEach { item ->
                    runCatching { resolver.delete(item.uri, null, null) }
                }
            }
            onDeleteFinished(true)
        }
    }

    fun onDeleteFinished(success: Boolean) {
        if (!success) return
        history.clear()
        _state.update { s ->
            val deletedIds = s.trash.map { it.id }.toSet()
            val removedBeforeIndex = s.queue.take(s.index).count { it.id in deletedIds }
            s.copy(
                allItems = s.allItems.filterNot { it.id in deletedIds },
                queue = s.queue.filterNot { it.id in deletedIds },
                index = (s.index - removedBeforeIndex).coerceAtLeast(0),
                trash = emptyList(),
                canUndo = false,
            )
        }
    }

    fun navigateTo(screen: Screen) {
        _state.update { it.copy(screen = screen) }
    }

    fun resetProgress() {
        viewModelScope.launch {
            progress.reset()
            _state.update { it.copy(keptIds = emptySet()) }
        }
    }
}

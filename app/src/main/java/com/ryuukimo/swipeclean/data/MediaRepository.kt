package com.ryuukimo.swipeclean.data

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val displayName: String,
    val sizeBytes: Long,
    val dateMillis: Long,
    val bucketId: Long,
    val bucketName: String,
    val durationMs: Long,
)

data class Album(
    val bucketId: Long?,
    val name: String,
    val itemCount: Int,
)

/** Liest alle Bilder und Videos der Galerie über den MediaStore. */
class MediaRepository(private val resolver: ContentResolver) {

    suspend fun loadAll(): List<MediaItem> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Files.getContentUri("external")
        // Roh-Spaltennamen, damit die Abfrage auch auf Android 8-9 funktioniert
        // (die MediaColumns-Konstanten für bucket_id etc. gibt es erst ab API 29).
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_ADDED,
            "bucket_id",
            "bucket_display_name",
            "duration",
        )
        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (?, ?)"
        val selectionArgs = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
        )
        val sortOrder = "${MediaStore.Files.FileColumns.DATE_ADDED} DESC"

        val items = mutableListOf<MediaItem>()
        resolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val typeCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
            val bucketIdCol = c.getColumnIndex("bucket_id")
            val bucketNameCol = c.getColumnIndex("bucket_display_name")
            val durationCol = c.getColumnIndex("duration")

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val isVideo =
                    c.getInt(typeCol) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
                val uri: Uri = ContentUris.withAppendedId(
                    if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    else MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id,
                )
                items += MediaItem(
                    id = id,
                    uri = uri,
                    isVideo = isVideo,
                    displayName = c.getString(nameCol) ?: "",
                    sizeBytes = c.getLong(sizeCol),
                    dateMillis = c.getLong(dateCol) * 1000L,
                    bucketId = if (bucketIdCol >= 0 && !c.isNull(bucketIdCol)) c.getLong(bucketIdCol) else 0L,
                    bucketName = if (bucketNameCol >= 0) c.getString(bucketNameCol) ?: "" else "",
                    durationMs = if (durationCol >= 0 && !c.isNull(durationCol)) c.getLong(durationCol) else 0L,
                )
            }
        }
        items
    }
}

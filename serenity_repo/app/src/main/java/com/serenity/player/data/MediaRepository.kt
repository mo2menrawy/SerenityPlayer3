package com.serenity.player.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaRepository(
    private val context: Context,
    private val dao: MediaDao
) {
    suspend fun getAll(): List<MediaEntity> = dao.getAll()
    suspend fun getMusic(): List<MediaEntity> = dao.getMusic()
    suspend fun getPodcasts(): List<MediaEntity> = dao.getPodcasts()
    suspend fun getFavorites(): List<MediaEntity> = dao.getFavorites()
    suspend fun search(query: String): List<MediaEntity> = dao.search(query)
    suspend fun toggleFavorite(id: String) = dao.toggleFavorite(id)
    suspend fun updatePlaybackPosition(id: String, position: Long) =
        dao.updatePlaybackPosition(id, position)
    suspend fun markAsPlayed(id: String) = dao.markAsPlayed(id, System.currentTimeMillis())
    suspend fun getBookmarks(mediaId: String): List<PlaybackBookmark> = dao.getBookmarks(mediaId)
    suspend fun addBookmark(mediaId: String, title: String, positionMs: Long): Long =
        dao.addBookmark(
            PlaybackBookmark(
                mediaId = mediaId,
                title = title,
                positionMs = positionMs
            )
        )
    suspend fun deleteBookmark(id: Long) = dao.deleteBookmark(id)

    suspend fun scanMediaLibrary(): List<MediaEntity> = withContext(Dispatchers.IO) {
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.SIZE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection += MediaStore.Audio.Media.IS_PODCAST
        }
        val results = mutableListOf<MediaEntity>()
        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.IS_PODCAST} != 0"
        } else {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        }
        val cursor = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection.toTypedArray(),
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        ) ?: throw IllegalStateException("MediaStore returned no query cursor")
        cursor.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val trackColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val addedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val modifiedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val podcastColumn = cursor.getColumnIndex(MediaStore.Audio.Media.IS_PODCAST)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                val albumId = cursor.getLong(albumIdColumn)
                val artwork = if (albumId > 0) {
                    ContentUris.withAppendedId(
                        MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI,
                        albumId
                    ).toString()
                } else {
                    null
                }
                results += MediaEntity(
                    id = id.toString(),
                    title = cursor.getString(titleColumn).orEmpty(),
                    artist = cursor.getString(artistColumn),
                    album = cursor.getString(albumColumn),
                    duration = cursor.getLong(durationColumn),
                    filePath = contentUri.toString(),
                    mimeType = cursor.getString(mimeColumn) ?: "audio/*",
                    trackNumber = cursor.getInt(trackColumn) % 1000,
                    year = cursor.getInt(yearColumn),
                    artworkUri = artwork,
                    dateAdded = cursor.getLong(addedColumn) * 1_000,
                    dateModified = cursor.getLong(modifiedColumn) * 1_000,
                    fileSize = cursor.getLong(sizeColumn),
                    isPodcast = podcastColumn >= 0 && cursor.getInt(podcastColumn) != 0,
                    podcastTitle = if (podcastColumn >= 0 && cursor.getInt(podcastColumn) != 0) {
                        cursor.getString(albumColumn)
                    } else {
                        null
                    }
                )
            }
        }
        val previousById = dao.getAll().associateBy(MediaEntity::id)
        val mergedResults = results.map { scanned ->
            val previous = previousById[scanned.id] ?: return@map scanned
            scanned.copy(
                playbackPosition = previous.playbackPosition,
                playCount = previous.playCount,
                lastPlayed = previous.lastPlayed,
                isFavorite = previous.isFavorite,
                rating = previous.rating
            )
        }
        dao.replaceLibrary(mergedResults)
        mergedResults
    }
}

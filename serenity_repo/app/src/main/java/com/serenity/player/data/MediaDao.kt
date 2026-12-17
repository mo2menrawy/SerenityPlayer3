package com.serenity.player.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_library ORDER BY title COLLATE NOCASE")
    suspend fun getAll(): List<MediaEntity>

    @Query("SELECT * FROM media_library WHERE isPodcast = 0 ORDER BY title COLLATE NOCASE")
    suspend fun getMusic(): List<MediaEntity>

    @Query("SELECT * FROM media_library WHERE isPodcast = 1 ORDER BY dateAdded DESC")
    suspend fun getPodcasts(): List<MediaEntity>

    @Query("SELECT * FROM media_library WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE")
    suspend fun getFavorites(): List<MediaEntity>

    @Query("SELECT * FROM media_library WHERE title LIKE '%' || :query || '%' OR artist LIKE '%' || :query || '%' OR album LIKE '%' || :query || '%' ORDER BY title COLLATE NOCASE")
    suspend fun search(query: String): List<MediaEntity>

    @Query("SELECT * FROM media_library WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MediaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MediaEntity>)

    @Query("DELETE FROM media_library")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceLibrary(items: List<MediaEntity>) {
        deleteAll()
        if (items.isNotEmpty()) upsertAll(items)
    }

    @Query("UPDATE media_library SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: String)

    @Query("UPDATE media_library SET playbackPosition = :position WHERE id = :id")
    suspend fun updatePlaybackPosition(id: String, position: Long)

    @Query("UPDATE media_library SET playCount = playCount + 1, lastPlayed = :playedAt WHERE id = :id")
    suspend fun markAsPlayed(id: String, playedAt: Long)

    @Query("SELECT * FROM playback_bookmarks WHERE mediaId = :mediaId ORDER BY positionMs")
    suspend fun getBookmarks(mediaId: String): List<PlaybackBookmark>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addBookmark(bookmark: PlaybackBookmark): Long

    @Query("DELETE FROM playback_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)
}

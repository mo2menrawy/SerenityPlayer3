package com.serenity.player.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "playback_bookmarks",
    indices = [Index(value = ["mediaId"])]
)
data class PlaybackBookmark(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaId: String,
    val title: String,
    val positionMs: Long,
    val createdAt: Long = System.currentTimeMillis()
)

package com.serenity.player.data

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Entity(tableName = "media_library")
@Parcelize
@Serializable
data class MediaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val duration: Long = 0,
    val filePath: String,
    val mimeType: String = "audio/mpeg",
    val trackNumber: Int = 0,
    val discNumber: Int = 0,
    val year: Int = 0,
    val genre: String? = null,
    val composer: String? = null,
    val writer: String? = null,
    val artworkUri: String? = null,
    val dateAdded: Long = System.currentTimeMillis(),
    val dateModified: Long = System.currentTimeMillis(),
    val isPodcast: Boolean = false,
    val podcastTitle: String? = null,
    val episodeNumber: Int = 0,
    val seasonNumber: Int = 0,
    val description: String? = null,
    val publicationDate: Long = 0,
    val playbackPosition: Long = 0,
    val playCount: Int = 0,
    val lastPlayed: Long = 0,
    val isFavorite: Boolean = false,
    val rating: Int = 0,
    val fileSize: Long = 0,
    val channels: Int = 0
) : Parcelable {
    val displayTitle: String get() = title.ifBlank { filePath.substringAfterLast('/') }
    val displayArtist: String get() = artist?.takeIf(String::isNotBlank) ?: ""
    val displayAlbum: String get() = album?.takeIf(String::isNotBlank) ?: ""
    val isValidAudio: Boolean get() = filePath.startsWith("content://") && duration > 0
    val formattedDuration: String
        get() {
            val totalSeconds = duration / 1_000
            return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
        }
}

@Serializable
enum class MediaType { ALL, MUSIC, PODCAST }

@Serializable
data class LibraryFilter(
    val mediaType: MediaType = MediaType.ALL,
    val minDurationMs: Long = 0,
    val genres: Set<String> = emptySet(),
    val artists: Set<String> = emptySet()
)

enum class LibrarySortOrder(val label: String) {
    TITLE_AZ("Title: A–Z"),
    TITLE_ZA("Title: Z–A"),
    ARTIST_AZ("Artist: A–Z"),
    ARTIST_ZA("Artist: Z–A"),
    ALBUM_AZ("Album: A–Z"),
    ALBUM_ZA("Album: Z–A"),
    DATE_ADDED_NEW("Recently added"),
    DATE_ADDED_OLD("Oldest added"),
    DURATION_LONG("Longest"),
    DURATION_SHORT("Shortest"),
    PLAY_COUNT("Most played"),
    RECENTLY_PLAYED("Recently played")
}

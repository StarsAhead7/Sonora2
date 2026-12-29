package com.example.core.library.sorting

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.example.core.audio.playback.QueueItem
import com.example.core.library.data.db.TrackEntity
import com.example.core.library.data.db.TrackPersonalStateEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * The 10 configurable metadata tags users can show next to or under song titles
 * on library, search, home, playlist, and queue cards.
 */
enum class SongMetadataField(
    val id: String,
    val label: String,
    val shortExample: String
) {
    ARTIST("artist", "Artist", "Welshly Arms"),
    ALBUM("album", "Album", "No Place Is Home"),
    YEAR("year", "Year", "2018"),
    DURATION("duration", "Duration", "3:53"),
    PLAY_COUNT("play_count", "Play count", "14 plays"),
    GENRE("genre", "Genre", "Rock"),
    FORMAT_QUALITY("format_quality", "Format & quality", "FLAC · 96kHz"),
    RATING("rating", "Rating", "★ 4.5"),
    TRACK_NUMBER("track_number", "Track #", "#3"),
    FOLDER("folder", "Folder", "Music/Rock");

    companion object {
        fun fromId(id: String?): SongMetadataField? =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

/**
 * User-configurable display order and placement for song card metadata tags.
 * Supports multiple tags in both slots with independent ordering.
 */
@Immutable
data class SongMetadataDisplayConfig(
    val nextToTitle: List<SongMetadataField> = emptyList(),
    val underTitle: List<SongMetadataField> = listOf(SongMetadataField.ARTIST, SongMetadataField.ALBUM)
) {
    fun toJson(): String = JSONObject().apply {
        put("nextToTitle", JSONArray(nextToTitle.map { it.id }))
        put("underTitle", JSONArray(underTitle.map { it.id }))
    }.toString()

    fun formatNextToTitleBadges(
        track: TrackEntity,
        personalState: TrackPersonalStateEntity? = null
    ): List<String> = nextToTitle.mapNotNull { field ->
        formatField(field, track, personalState)
    }

    fun formatUnderTitleLine(
        track: TrackEntity,
        personalState: TrackPersonalStateEntity? = null
    ): String {
        val parts = underTitle.mapNotNull { field ->
            formatField(field, track, personalState)
        }
        return parts.joinToString(" • ")
    }

    fun formatQueueNextToTitleBadges(
        item: QueueItem,
        personalState: TrackPersonalStateEntity? = null,
        genre: String = ""
    ): List<String> = nextToTitle.mapNotNull { field ->
        formatQueueField(field, item, personalState, genre)
    }

    fun formatQueueUnderTitleLine(
        item: QueueItem,
        personalState: TrackPersonalStateEntity? = null,
        genre: String = ""
    ): String {
        val parts = underTitle.mapNotNull { field ->
            formatQueueField(field, item, personalState, genre)
        }
        return parts.joinToString(" • ")
    }

    companion object {
        val Default = SongMetadataDisplayConfig()

        fun fromJson(raw: String?): SongMetadataDisplayConfig {
            if (raw.isNullOrBlank()) return Default
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return Default
            val nextArr = obj.optJSONArray("nextToTitle")
            val underArr = obj.optJSONArray("underTitle")
            val nextList = if (nextArr != null) {
                (0 until nextArr.length())
                    .mapNotNull { SongMetadataField.fromId(nextArr.optString(it)) }
                    .distinct()
            } else {
                Default.nextToTitle
            }
            val underList = if (underArr != null) {
                (0 until underArr.length())
                    .mapNotNull { SongMetadataField.fromId(underArr.optString(it)) }
                    .distinct()
            } else {
                Default.underTitle
            }
            return SongMetadataDisplayConfig(
                nextToTitle = nextList,
                underTitle = underList
            )
        }

        fun formatField(
            field: SongMetadataField,
            track: TrackEntity,
            personalState: TrackPersonalStateEntity? = null
        ): String? = when (field) {
            SongMetadataField.ARTIST -> track.displayArtist.takeIf { it.isNotBlank() }
            SongMetadataField.ALBUM -> track.displayAlbum.takeIf { it.isNotBlank() }
            SongMetadataField.YEAR -> track.year?.takeIf { it > 0 }?.toString()
            SongMetadataField.DURATION -> track.durationMs.takeIf { it > 0L }?.let(::formatCompactDuration)
            SongMetadataField.PLAY_COUNT -> {
                val count = personalState?.playCount ?: 0
                if (count == 1) "1 play" else "$count plays"
            }
            SongMetadataField.GENRE -> track.genre.trim().takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
            SongMetadataField.FORMAT_QUALITY -> buildFormatLabel(
                ext = track.formatExtension,
                bitDepth = track.bitDepth,
                sampleRateHz = track.sampleRateHz,
                bitrateKbps = track.bitrateKbps
            )
            SongMetadataField.RATING -> {
                val halfStars = personalState?.ratingHalfStars ?: 0
                if (halfStars <= 0) null
                else {
                    val value = halfStars / 2f
                    if (halfStars % 2 == 0) "★ ${value.toInt()}" else "★ $value"
                }
            }
            SongMetadataField.TRACK_NUMBER -> track.trackNumber?.takeIf { it > 0 }?.let { "#$it" }
            SongMetadataField.FOLDER -> track.folderName.trim().takeIf { it.isNotBlank() }
        }

        fun formatQueueField(
            field: SongMetadataField,
            item: QueueItem,
            personalState: TrackPersonalStateEntity? = null,
            genre: String = ""
        ): String? = when (field) {
            SongMetadataField.ARTIST -> item.artist.trim().ifBlank { "Unknown artist" }
            SongMetadataField.ALBUM -> item.album.trim().ifBlank { "Unknown album" }
            SongMetadataField.YEAR -> item.year?.takeIf { it > 0 }?.toString()
            SongMetadataField.DURATION -> item.durationMs.takeIf { it > 0L }?.let(::formatCompactDuration)
            SongMetadataField.PLAY_COUNT -> {
                val count = personalState?.playCount ?: 0
                if (count == 1) "1 play" else "$count plays"
            }
            SongMetadataField.GENRE -> genre.trim().takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
            SongMetadataField.FORMAT_QUALITY -> buildFormatLabel(
                ext = item.formatExtension,
                bitDepth = null,
                sampleRateHz = item.sampleRateHz,
                bitrateKbps = item.bitrateKbps
            )
            SongMetadataField.RATING -> {
                val halfStars = personalState?.ratingHalfStars ?: 0
                if (halfStars <= 0) null
                else {
                    val value = halfStars / 2f
                    if (halfStars % 2 == 0) "★ ${value.toInt()}" else "★ $value"
                }
            }
            SongMetadataField.TRACK_NUMBER -> null
            SongMetadataField.FOLDER -> item.filePath.substringBeforeLast('/', "").substringAfterLast('/').takeIf { it.isNotBlank() }
        }

        private fun buildFormatLabel(
            ext: String,
            bitDepth: Int?,
            sampleRateHz: Int?,
            bitrateKbps: Int?
        ): String? {
            val cleanExt = ext.trim().uppercase()
            val parts = mutableListOf<String>()
            if (cleanExt.isNotBlank()) parts.add(cleanExt)
            if (bitDepth != null && bitDepth > 0) parts.add("${bitDepth}-bit")
            if (sampleRateHz != null && sampleRateHz > 0) {
                val khz = sampleRateHz / 1000.0
                val formatted = if (sampleRateHz % 1000 == 0) "${sampleRateHz / 1000}kHz"
                else "%.1fkHz".format(khz)
                parts.add(formatted)
            } else if (bitrateKbps != null && bitrateKbps > 0) {
                parts.add("${bitrateKbps}k")
            }
            return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
        }

        private fun formatCompactDuration(ms: Long): String {
            val totalSec = (ms / 1000L).coerceAtLeast(0L)
            val mins = totalSec / 60L
            val secs = totalSec % 60L
            return if (mins >= 60L) {
                "%d:%02d:%02d".format(mins / 60L, mins % 60L, secs)
            } else {
                "%d:%02d".format(mins, secs)
            }
        }
    }
}

val LocalSongMetadataDisplayConfig = compositionLocalOf { SongMetadataDisplayConfig.Default }
val LocalPersonalStatesByFp = compositionLocalOf<Map<String, TrackPersonalStateEntity>> { emptyMap() }

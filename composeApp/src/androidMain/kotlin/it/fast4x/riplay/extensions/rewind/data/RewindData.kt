package it.fast4x.riplay.extensions.rewind.data

import androidx.compose.runtime.Immutable
import com.yambo.music.R
import it.fast4x.riplay.data.models.Song
import it.fast4x.riplay.extensions.listenerlevel.AnnualListenerLevel

enum class CountKind { SONGS, ALBUMS, ARTISTS, PLAYLISTS }

/**
 * One page of the Rewind story. Texts are resolved by the slide composables (so they follow the
 * app language); the slide only carries data and how long it stays on screen when auto-advancing.
 * A duration of 0 means "never auto-advance".
 */
@Immutable
sealed class RewindSlide(val durationMs: Long) {
    abstract val year: Int

    data class IntroSlide(
        override val year: Int,
        val covers: List<String?>,
    ) : RewindSlide(7_000)

    /** Chapter card. [chapter] goes 1..4; [covers] colours the aura. */
    data class Intermediate(
        override val year: Int,
        val chapter: Int,
        val covers: List<String?>,
    ) : RewindSlide(4_000)

    data class Count(
        override val year: Int,
        val kind: CountKind,
        val count: Int,
        val minutes: Long,
        val yearMinutes: Long,
        val covers: List<String?>,
    ) : RewindSlide(6_000)

    data class TopSongs(
        override val year: Int,
        val songs: List<SongMostListened>,
    ) : RewindSlide(10_000)

    data class TopAlbums(
        override val year: Int,
        val albums: List<AlbumMostListened>,
    ) : RewindSlide(10_000)

    data class TopArtists(
        override val year: Int,
        val artists: List<ArtistMostListened>,
    ) : RewindSlide(10_000)

    data class TopPlaylists(
        override val year: Int,
        val playlists: List<PlaylistMostListened>,
    ) : RewindSlide(10_000)

    data class SongAchievement(
        override val year: Int,
        val data: AchievementData,
        val level: SongLevel,
    ) : RewindSlide(9_000)

    data class AlbumAchievement(
        override val year: Int,
        val data: AchievementData,
        val level: AlbumLevel,
    ) : RewindSlide(9_000)

    data class PlaylistAchievement(
        override val year: Int,
        val data: AchievementData,
        val level: PlaylistLevel,
    ) : RewindSlide(9_000)

    data class ArtistAchievement(
        override val year: Int,
        val data: AchievementData,
        val level: ArtistLevel,
    ) : RewindSlide(9_000)

    data class AnnualListener(
        override val year: Int,
        val yearMinutes: Long,
        val covers: List<String?>,
    ) : RewindSlide(9_000)

    data class OutroSlide(
        override val year: Int,
        val topSongs: List<SongMostListened>,
        val topArtists: List<ArtistMostListened>,
        val yearMinutes: Long,
        val covers: List<String?>,
    ) : RewindSlide(0)
}

enum class SongLevel(val title: Int, val description: Int) {
    OBSESSION(R.string.rwx_level_song_obsession_title, R.string.rwx_level_song_obsession_desc),
    ANTHEM(R.string.rwx_level_song_anthem_title, R.string.rwx_level_song_anthem_desc),
    SOUNDTRACK(R.string.rwx_level_song_soundtrack_title, R.string.rwx_level_song_soundtrack_desc),
    ETERNAL_FLAME(R.string.rwx_level_song_eternal_flame_title, R.string.rwx_level_song_eternal_flame_desc);

    companion object {
        fun of(minutes: Long): SongLevel = when {
            minutes <= 200L -> OBSESSION
            minutes <= 500L -> ANTHEM
            minutes <= 1000L -> SOUNDTRACK
            else -> ETERNAL_FLAME
        }
    }
}

enum class AlbumLevel(val title: Int, val description: Int) {
    DEEP_DIVE(R.string.rwx_level_album_deep_dive_title, R.string.rwx_level_album_deep_dive_desc),
    ON_REPEAT(R.string.rwx_level_album_on_repeat_title, R.string.rwx_level_album_on_repeat_desc),
    RESIDENT(R.string.rwx_level_album_resident_title, R.string.rwx_level_album_resident_desc),
    SANCTUARY(R.string.rwx_level_album_sanctuary_title, R.string.rwx_level_album_sanctuary_desc);

    companion object {
        fun of(minutes: Long): AlbumLevel = when {
            minutes <= 1000L -> DEEP_DIVE
            minutes <= 2500L -> ON_REPEAT
            minutes <= 5000L -> RESIDENT
            else -> SANCTUARY
        }
    }
}

enum class PlaylistLevel(val title: Int, val description: Int) {
    CURATOR(R.string.rwx_level_playlist_curator_title, R.string.rwx_level_playlist_curator_desc),
    MASTERMIND(R.string.rwx_level_playlist_mastermind_title, R.string.rwx_level_playlist_mastermind_desc),
    PHENOMENON(R.string.rwx_level_playlist_phenomenon_title, R.string.rwx_level_playlist_phenomenon_desc),
    OPUS(R.string.rwx_level_playlist_opus_title, R.string.rwx_level_playlist_opus_desc);

    companion object {
        fun of(minutes: Long): PlaylistLevel = when {
            minutes <= 500L -> CURATOR
            minutes <= 1500L -> MASTERMIND
            minutes <= 3000L -> PHENOMENON
            else -> OPUS
        }
    }
}

enum class ArtistLevel(val title: Int, val description: Int) {
    NEW_FAVORITE(R.string.rwx_level_artist_new_favorite_title, R.string.rwx_level_artist_new_favorite_desc),
    A_LIST_FAN(R.string.rwx_level_artist_a_list_fan_title, R.string.rwx_level_artist_a_list_fan_desc),
    THE_ARCHIVIST(R.string.rwx_level_artist_archivist_title, R.string.rwx_level_artist_archivist_desc),
    THE_DEVOTEE(R.string.rwx_level_artist_devotee_title, R.string.rwx_level_artist_devotee_desc);

    companion object {
        fun of(minutes: Long): ArtistLevel = when {
            minutes <= 2000L -> NEW_FAVORITE
            minutes <= 5000L -> A_LIST_FAN
            minutes <= 10000L -> THE_ARCHIVIST
            else -> THE_DEVOTEE
        }
    }
}

val AnnualListenerLevel.rwxTitle: Int
    get() = when (this) {
        AnnualListenerLevel.SonicWhisper -> R.string.rwx_level_annual_whisper_title
        AnnualListenerLevel.TheSoundExplorer -> R.string.rwx_level_annual_explorer_title
        AnnualListenerLevel.TheDailyWanderer -> R.string.rwx_level_annual_wanderer_title
        AnnualListenerLevel.SoulNavigator -> R.string.rwx_level_annual_navigator_title
        AnnualListenerLevel.TheSonicOracle -> R.string.rwx_level_annual_oracle_title
        AnnualListenerLevel.TheLegend -> R.string.rwx_level_annual_legend_title
    }

val AnnualListenerLevel.rwxDescription: Int
    get() = when (this) {
        AnnualListenerLevel.SonicWhisper -> R.string.rwx_level_annual_whisper_desc
        AnnualListenerLevel.TheSoundExplorer -> R.string.rwx_level_annual_explorer_desc
        AnnualListenerLevel.TheDailyWanderer -> R.string.rwx_level_annual_wanderer_desc
        AnnualListenerLevel.SoulNavigator -> R.string.rwx_level_annual_navigator_desc
        AnnualListenerLevel.TheSonicOracle -> R.string.rwx_level_annual_oracle_desc
        AnnualListenerLevel.TheLegend -> R.string.rwx_level_annual_legend_desc
    }

/** Builds the story pages. A page whose data is empty is left out instead of showing a placeholder. */
fun buildRewindSlides(state: RewindUiState): List<RewindSlide> {
    val year = state.year ?: 0
    val totals = state.totals
    val songCovers = state.topSongs.mapNotNull { it?.song?.thumbnailUrl }.distinct()
    val yearMinutes = state.yearMinutes

    val slides = mutableListOf<RewindSlide>()
    slides += RewindSlide.IntroSlide(year, songCovers.take(9))

    if (totals != null && totals.songsCount > 0) {
        slides += RewindSlide.Intermediate(year, 1, songCovers)
        slides += RewindSlide.Count(
            year, CountKind.SONGS, totals.songsCount, totals.songsMinutes, yearMinutes, songCovers.take(12)
        )
        if (totals.albumsCount > 0 && state.topAlbums.isNotEmpty()) {
            slides += RewindSlide.Count(
                year, CountKind.ALBUMS, totals.albumsCount, totals.albumsMinutes, yearMinutes,
                state.topAlbums.mapNotNull { it?.coverUrl() }.take(12)
            )
        }
        if (totals.artistsCount > 0 && state.topArtists.isNotEmpty()) {
            slides += RewindSlide.Count(
                year, CountKind.ARTISTS, totals.artistsCount, totals.artistsMinutes, yearMinutes,
                state.topArtists.mapNotNull { it?.coverUrl() }.take(12)
            )
        }
        if (totals.playlistsCount > 0 && state.topPlaylists.isNotEmpty()) {
            slides += RewindSlide.Count(
                year, CountKind.PLAYLISTS, totals.playlistsCount, totals.playlistsMinutes, yearMinutes,
                state.topPlaylists.mapNotNull { it?.coverUrl }.take(12)
            )
        }

        slides += RewindSlide.Intermediate(year, 2, songCovers)
        slides += RewindSlide.TopSongs(year, state.topSongs.filterNotNull())
        state.topAlbums.filterNotNull().takeIf { it.isNotEmpty() }?.let {
            slides += RewindSlide.TopAlbums(year, it)
        }
        state.topArtists.filterNotNull().takeIf { it.isNotEmpty() }?.let {
            slides += RewindSlide.TopArtists(year, it)
        }
        state.topPlaylists.filterNotNull().takeIf { it.isNotEmpty() }?.let {
            slides += RewindSlide.TopPlaylists(year, it)
        }

        slides += RewindSlide.Intermediate(year, 3, songCovers)
        state.favoriteSong?.let { slides += RewindSlide.SongAchievement(year, it, SongLevel.of(it.minutes)) }
        state.favoriteAlbum?.let { slides += RewindSlide.AlbumAchievement(year, it, AlbumLevel.of(it.minutes)) }
        state.favoritePlaylist?.let {
            slides += RewindSlide.PlaylistAchievement(year, it, PlaylistLevel.of(it.minutes))
        }
        state.favoriteArtist?.let { slides += RewindSlide.ArtistAchievement(year, it, ArtistLevel.of(it.minutes)) }

        slides += RewindSlide.Intermediate(year, 4, songCovers)
        slides += RewindSlide.AnnualListener(year, yearMinutes, songCovers)
    }

    slides += RewindSlide.OutroSlide(
        year = year,
        topSongs = state.topSongs.filterNotNull().take(5),
        topArtists = state.topArtists.filterNotNull().take(5),
        yearMinutes = yearMinutes,
        covers = songCovers,
    )
    return slides
}

fun AlbumMostListened.coverUrl(): String? = album.thumbnailUrl ?: fallbackThumbnailUrl
fun ArtistMostListened.coverUrl(): String? = artist.thumbnailUrl ?: fallbackThumbnailUrl

/** The song a page previews while it is on screen, if any. */
fun RewindSlide.previewSong(): Song? = when (this) {
    is RewindSlide.SongAchievement -> data.songPreview
    is RewindSlide.AlbumAchievement -> data.songPreview
    is RewindSlide.ArtistAchievement -> data.songPreview
    is RewindSlide.PlaylistAchievement -> data.songPreview
    else -> null
}

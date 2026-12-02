package it.fast4x.riplay.extensions.rewind.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import it.fast4x.riplay.data.Database
import it.fast4x.riplay.extensions.rewind.utils.getRewindYear
import it.fast4x.riplay.data.models.Artist
import it.fast4x.riplay.extensions.rewind.ui.splitArtists
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber


class RewindViewModelFactory(
    private val y: Int? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RewindViewModel::class.java)) {
            return RewindViewModel(y) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}


class RewindViewModel(y: Int? = null): ViewModel(), ViewModelProvider.Factory  {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RewindViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return RewindViewModel() as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }

    private val year = y ?: getRewindYear()

    private val _uiState = MutableStateFlow<RewindUiState>(RewindUiState())
    val uiState: StateFlow<RewindUiState> = _uiState.asStateFlow()

    init {
        loadRewindData()
    }

    // One snapshot: the Event table keeps changing while Rewind is open (the previews log plays),
    // and the pages must not move under the user's finger.
    private fun loadRewindData() {
        viewModelScope.launch {
            try {
                _uiState.value = withContext(Dispatchers.IO) { loadSnapshot() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Rewind: could not load the data")
                _uiState.value = RewindUiState(isLoading = false, year = year)
            }
        }
    }

    private class ArtistAcc(val name: String) {
        var minutes = 0L
        var bestSong: SongMostListened? = null
    }

    private suspend fun loadSnapshot(): RewindUiState {
        val songs: List<SongMostListened?> = Database.songMostListenedByYear(year, 10).first()
        val albums: List<AlbumMostListened?> = Database.albumMostListenedByYear(year, 10).first()
        val playlists: List<PlaylistMostListened?> = Database.playlistMostListenedByYear(year, 10).first()
        val sCount = Database.songsListenedCountByYear(year).first()
        val aCount = Database.albumsListenedCountByYear(year).first()
        val pCount = Database.playlistsListenedCountByYear(year).first()
        val yearMinutes = Database.minutesListenedByYear(year).first()

        // Artists: exact names from each song's text, minutes summed per artist (a song with two
        // artists counts for both).
        val accs = HashMap<String, ArtistAcc>()
        Database.rewindSongMinutesByYear(year).forEach { item ->
            splitArtists(item.song.artistsText).forEach { name ->
                val acc = accs.getOrPut(name.lowercase()) { ArtistAcc(name) }
                acc.minutes += item.minutes
                if ((acc.bestSong?.minutes ?: -1L) < item.minutes) acc.bestSong = item
            }
        }
        val topArtistAccs = accs.values.sortedByDescending { it.minutes }.take(10)
        val artists = topArtistAccs.map { acc ->
            val fallbackCover = acc.bestSong?.song?.thumbnailUrl
            val artist = Database.rewindArtistByName(acc.name)
                ?: Artist(id = "rewind:${acc.name.lowercase()}", name = acc.name)
            ArtistMostListened(artist, acc.minutes, fallbackCover)
        }

        val favSong = songs.firstOrNull()?.let {
            AchievementData(
                title = it.song.title,
                subtitle = it.song.artistsText,
                thumbnailUrl = it.song.thumbnailUrl,
                minutes = it.minutes,
                songPreview = it.song
            )
        }
        val favAlbum = albums.firstOrNull()?.let {
            AchievementData(
                title = it.album.title,
                subtitle = it.album.authorsText ?: it.fallbackArtists,
                thumbnailUrl = it.coverUrl(),
                minutes = it.minutes,
                songPreview = Database.rewindSongOfAlbum(year, it.album.id)
            )
        }
        val favArtist = artists.firstOrNull()?.let { top ->
            AchievementData(
                title = top.artist.name,
                subtitle = null,
                thumbnailUrl = top.coverUrl(),
                minutes = top.minutes,
                songPreview = topArtistAccs.first().bestSong?.song
            )
        }
        val favPlaylist = playlists.firstOrNull()?.let {
            val preview = Database.rewindSongOfPlaylist(year, it.playlist.id)
            AchievementData(
                title = it.playlist.name,
                subtitle = null,
                thumbnailUrl = it.coverUrl ?: preview?.thumbnailUrl,
                minutes = it.minutes,
                songPreview = preview
            )
        }

        val totals = TotalsData(
            songsCount = sCount?.songs ?: 0,
            songsMinutes = sCount?.minutes ?: 0,
            albumsCount = aCount?.albums ?: 0,
            albumsMinutes = aCount?.minutes ?: 0,
            artistsCount = accs.size,
            artistsMinutes = yearMinutes,
            playlistsCount = pCount?.playlists ?: 0,
            playlistsMinutes = pCount?.minutes ?: 0
        )

        return RewindUiState(
            isLoading = false,
            topSongs = songs,
            topAlbums = albums,
            topArtists = artists,
            topPlaylists = playlists,
            favoriteSong = favSong,
            favoriteAlbum = favAlbum,
            favoriteArtist = favArtist,
            favoritePlaylist = favPlaylist,
            totals = totals,
            yearMinutes = yearMinutes,
            year = year
        )
    }
}

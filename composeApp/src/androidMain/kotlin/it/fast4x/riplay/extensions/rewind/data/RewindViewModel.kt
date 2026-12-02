package it.fast4x.riplay.extensions.rewind.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import it.fast4x.riplay.data.Database
import it.fast4x.riplay.extensions.rewind.utils.getRewindYear
import kotlinx.coroutines.Dispatchers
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

    private fun loadRewindData() {
        viewModelScope.launch {

            combine(

                Database.songMostListenedByYear(year, 10),
                Database.albumMostListenedByYear(year, 10),
                Database.artistMostListenedByYear(year, 10),
                Database.playlistMostListenedByYear(year, 10),


                Database.songsListenedCountByYear(year),
                Database.albumsListenedCountByYear(year),
                Database.artistsListenedCountByYear(year),
                Database.playlistsListenedCountByYear(year),
                Database.minutesListenedByYear(year)
            ) { results ->

                @Suppress("UNCHECKED_CAST")
                val songs = results[0] as List<SongMostListened?>
                val topSong = songs.firstOrNull()
                val favSong = topSong?.let {
                    AchievementData(
                        title = it.song.title,
                        subtitle = it.song.artistsText,
                        thumbnailUrl = it.song.thumbnailUrl,
                        minutes = it.minutes,
                        songPreview = it.song
                    )
                }

                @Suppress("UNCHECKED_CAST")
                val albums = results[1] as List<AlbumMostListened?>
                val favAlbum = albums.firstOrNull()?.let {
                    AchievementData(
                        title = it.album.title,
                        subtitle = it.album.authorsText ?: it.fallbackArtists,
                        thumbnailUrl = it.coverUrl(),
                        minutes = it.minutes,
                        songPreview = Database.rewindSongOfAlbum(year, it.album.id)
                    )
                }

                @Suppress("UNCHECKED_CAST")
                val artists = results[2] as List<ArtistMostListened?>
                val favArtist = artists.firstOrNull()?.let {
                    val name = it.artist.name
                    AchievementData(
                        title = name,
                        subtitle = null,
                        thumbnailUrl = it.coverUrl(),
                        minutes = it.minutes,
                        songPreview = name?.let { n -> Database.rewindSongOfArtist(year, n) }
                    )
                }

                @Suppress("UNCHECKED_CAST")
                val playlists = results[3] as List<PlaylistMostListened?>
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

                val sCount = results[4] as SongsListenedCount?
                val aCount = results[5] as AlbumsListenedCount?
                val arCount = results[6] as ArtistsListenedCount?
                val pCount = results[7] as PlaylistsListenedCount?
                val totals = TotalsData(
                    songsCount = sCount?.songs ?: 0,
                    songsMinutes = sCount?.minutes ?: 0,
                    albumsCount = aCount?.albums ?: 0,
                    albumsMinutes = aCount?.minutes ?: 0,
                    artistsCount = arCount?.artists ?: 0,
                    artistsMinutes = arCount?.minutes ?: 0,
                    playlistsCount = pCount?.playlists ?: 0,
                    playlistsMinutes = pCount?.minutes ?: 0
                )

                RewindUiState(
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
                    yearMinutes = results[8] as Long,
                    year = year
                )
            }.flowOn(Dispatchers.IO).catch { e ->
                Timber.e(e, "Rewind: could not load the data")
                _uiState.value = RewindUiState(isLoading = false, year = year)
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
}

package it.fast4x.riplay.extensions.rewind.data

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import it.fast4x.riplay.data.models.Album
import it.fast4x.riplay.data.models.Artist
import it.fast4x.riplay.data.models.Playlist
import it.fast4x.riplay.data.models.Song

@Immutable
data class SongMostListened(
    @Embedded val song: Song,
    val minutes: Long,
)

@Immutable
data class AlbumMostListened(
    @Embedded val album: Album,
    val minutes: Long,
    // Used when the album itself has no cover / authors (local albums of downloaded songs).
    val fallbackThumbnailUrl: String? = null,
    val fallbackArtists: String? = null,
)

@Immutable
data class PlaylistMostListened(
    @Embedded val playlist: Playlist,
    val minutes: Long,
    val songs: Int,
    // Cover of one of the playlist's songs (playlists have no picture of their own).
    val coverUrl: String? = null,
)

@Immutable
data class ArtistMostListened(
    @Embedded val artist: Artist,
    val minutes: Long,
    // Cover of a song by this artist, for artists without a picture.
    val fallbackThumbnailUrl: String? = null,
)

@Immutable
data class SongsListenedCount(
    val songs: Int,
    val minutes: Long,
)

@Immutable
data class AlbumsListenedCount(
    val albums: Int,
    val minutes: Long,
)

@Immutable
data class ArtistsListenedCount(
    val artists: Int,
    val minutes: Long,
)

@Immutable
data class PlaylistsListenedCount(
    val playlists: Int,
    val minutes: Long,
)
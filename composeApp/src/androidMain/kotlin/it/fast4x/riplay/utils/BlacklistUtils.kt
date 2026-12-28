package it.fast4x.riplay.utils

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.toMutableStateList
import androidx.media3.common.MediaItem
import com.yambo.music.R
import it.fast4x.environment.Environment
import it.fast4x.riplay.data.Database
import it.fast4x.riplay.data.models.Album
import it.fast4x.riplay.data.models.Artist
import it.fast4x.riplay.data.models.Blacklist
import it.fast4x.riplay.data.models.PlaylistPreview
import it.fast4x.riplay.data.models.Song
import it.fast4x.riplay.data.models.SongEntity
import it.fast4x.riplay.enums.BlacklistType
import it.fast4x.riplay.enums.PlaylistType
import it.fast4x.riplay.extensions.ondevice.Folder
import it.fast4x.riplay.ui.components.themed.SmartMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/** What hides an item from Home and the radio: itself, or an artist or album it belongs to. */
val contentBlacklistTypes = listOf(
    BlacklistType.Song.name, BlacklistType.Video.name, BlacklistType.Artist.name, BlacklistType.Album.name
)

fun Environment.Item.isBlockedBy(paths: Set<String>): Boolean {
    if (paths.isEmpty()) return false
    val related = when (this) {
        is Environment.SongItem -> authors.orEmpty().mapNotNull { it.endpoint?.browseId } + listOfNotNull(album?.endpoint?.browseId)
        is Environment.VideoItem -> authors.orEmpty().mapNotNull { it.endpoint?.browseId }
        is Environment.AlbumItem -> authors.orEmpty().mapNotNull { it.endpoint?.browseId }
        else -> emptyList()
    }
    return key in paths || related.any { it in paths }
}

fun MediaItem.isBlockedBy(paths: Set<String>): Boolean {
    if (paths.isEmpty()) return false
    val extras = mediaMetadata.extras
    return mediaId in paths || extras?.getString("albumId") in paths ||
            extras?.getStringArrayList("artistIds").orEmpty().any { it in paths }
}

fun insertOrUpdateBlacklist(
    playlistType: PlaylistType,
    preview: PlaylistPreview
) {
    val type = when (playlistType) {
        PlaylistType.OnDevicePlaylist -> BlacklistType.Folder.name
        else -> BlacklistType.Playlist.name
    }

    val path = when (playlistType) {
        PlaylistType.OnDevicePlaylist -> preview.folder.toString()
        else -> preview.playlist.id.toString()
    }

    val name = preview.playlist.name

    CoroutineScope(Dispatchers.IO).launch {
        Database.upsert(
            Blacklist(
                id = Database.blacklist(type, path),
                type = type,
                name = name,
                path = path
            )
        )
        SmartMessage(appContext().getString(R.string.blacklisted, name), context = appContext())
    }
}

fun insertOrUpdateBlacklist(
    album: Album
) {
    val type = BlacklistType.Album.name
    val name = album.title.toString()
    val path = album.id


    CoroutineScope(Dispatchers.IO).launch {
        path.let {
            Database.upsert(
                Blacklist(
                    id = Database.blacklist(type, it),
                    type = type,
                    name = name,
                    path = it
                )
            )
            SmartMessage(appContext().getString(R.string.blacklisted, name), context = appContext())
        }
    }
}

fun insertOrUpdateBlacklist(
    artist: Artist
) {
    val type = BlacklistType.Artist.name
    val name = artist.name.toString()
    val path = artist.id


    CoroutineScope(Dispatchers.IO).launch {
        path.let {
            Database.upsert(
                Blacklist(
                    id = Database.blacklist(type, it),
                    type = type,
                    name = name,
                    path = it
                )
            )
            SmartMessage(appContext().getString(R.string.blacklisted, name), context = appContext())
        }
    }
}

fun insertOrUpdateBlacklist(
    song: Song
) {
    val type = if (song.isVideo) BlacklistType.Video.name else BlacklistType.Song.name
    val name = song.title
    val path = song.id

    CoroutineScope(Dispatchers.IO).launch {
        path.let {
            Database.upsert(
                Blacklist(
                    id = Database.blacklist(type, it),
                    type = type,
                    name = name,
                    path = it
                )
            )
            SmartMessage(appContext().getString(R.string.blacklisted, name), context = appContext())
        }
    }
}

fun insertOrUpdateBlacklist(
    folder: Folder
) {
    val type = BlacklistType.Folder.name
    val name = folder.name
    val path = folder.fullPath

    CoroutineScope(Dispatchers.IO).launch {
        path.let {
            Database.upsert(
                Blacklist(
                    id = Database.blacklist(type, it),
                    type = type,
                    name = name,
                    path = it
                )
            )
            SmartMessage(appContext().getString(R.string.blacklisted, name), context = appContext())
        }
    }
}


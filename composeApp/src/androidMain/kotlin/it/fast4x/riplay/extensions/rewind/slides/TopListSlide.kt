package it.fast4x.riplay.extensions.rewind.slides

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yambo.music.R
import it.fast4x.riplay.extensions.rewind.data.RewindSlide
import it.fast4x.riplay.extensions.rewind.data.coverUrl
import it.fast4x.riplay.extensions.rewind.ui.CoverImage
import it.fast4x.riplay.extensions.rewind.ui.DisplayText
import it.fast4x.riplay.extensions.rewind.ui.LocalRewindActions
import it.fast4x.riplay.extensions.rewind.ui.MonoText
import it.fast4x.riplay.extensions.rewind.ui.RewindFonts
import it.fast4x.riplay.extensions.rewind.ui.SlideFrame
import it.fast4x.riplay.extensions.rewind.ui.cleanArtists
import it.fast4x.riplay.extensions.rewind.ui.formatMinutes
import it.fast4x.riplay.extensions.rewind.ui.glassCard
import it.fast4x.riplay.extensions.rewind.ui.rememberCoverColors
import it.fast4x.riplay.extensions.rewind.ui.rewindEnter
import kotlinx.coroutines.delay

/** One line of a top list, already resolved to plain values. */
internal class TopRow(
    val title: String,
    val subtitle: String,
    val coverUrl: String?,
    val minutes: Long,
    val round: Boolean = false,
    val onClick: (() -> Unit)? = null,
)

/** Shared layout of the four top-N pages: title, a hero row for #1 and compact rows with bars. */
@Composable
internal fun TopListSlide(
    year: Int,
    titleRes: Int,
    rows: List<TopRow>,
    isPageActive: Boolean,
    seed: Int,
) {
    val colors = rememberCoverColors(rows.firstOrNull()?.coverUrl)
    val maxMinutes = rows.maxOfOrNull { it.minutes }?.coerceAtLeast(1L) ?: 1L

    SlideFrame(year = year, active = isPageActive, colors = colors, seed = seed, horizontalPadding = 20.dp) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            DisplayText(
                text = stringResource(titleRes),
                size = 30.sp,
                lineHeight = 32.sp,
                maxLines = 2,
                modifier = Modifier.rewindEnter(isPageActive, 0),
            )
            Spacer(Modifier.height(14.dp))

            rows.firstOrNull()?.let { hero ->
                HeroRow(hero, Modifier.rewindEnter(isPageActive, 1))
                Spacer(Modifier.height(10.dp))
            }
            rows.drop(1).forEachIndexed { i, row ->
                CompactRow(
                    rank = i + 2,
                    row = row,
                    fraction = row.minutes.toFloat() / maxMinutes,
                    isPageActive = isPageActive,
                    modifier = Modifier.rewindEnter(isPageActive, i + 2),
                    barDelay = 500L + i * 80L,
                )
                Spacer(Modifier.height(5.dp))
            }
        }
    }
}

@Composable
private fun HeroRow(row: TopRow, modifier: Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .then(if (row.onClick != null) Modifier.clickable(onClick = row.onClick) else Modifier)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverImage(
            url = row.coverUrl,
            size = 88.dp,
            shape = if (row.round) CircleShape else RoundedCornerShape(12.dp),
        )
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            MonoText("01", alpha = 0.55f)
            Text(
                text = row.title,
                style = TextStyle(
                    fontFamily = RewindFonts.geist,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    lineHeight = 24.sp,
                    letterSpacing = (-0.5).sp,
                    color = Color.White,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (row.subtitle.isNotBlank()) {
                Text(
                    text = row.subtitle,
                    style = TextStyle(
                        fontFamily = RewindFonts.geist,
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.7f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MonoText(
                text = stringResource(R.string.rwx_min_short, formatMinutes(row.minutes)),
                alpha = 0.85f,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun CompactRow(
    rank: Int,
    row: TopRow,
    fraction: Float,
    isPageActive: Boolean,
    modifier: Modifier,
    barDelay: Long,
) {
    val barProgress = remember { Animatable(0f) }
    LaunchedEffect(isPageActive) {
        if (isPageActive) {
            delay(barDelay)
            barProgress.animateTo(1f, tween(700, easing = EaseOutCubic))
        } else {
            delay(500)
            barProgress.snapTo(0f)
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .then(if (row.onClick != null) Modifier.clickable(onClick = row.onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MonoText("%02d".format(rank), Modifier.width(26.dp), size = 11.sp, alpha = 0.45f)
        CoverImage(
            url = row.coverUrl,
            size = 40.dp,
            shape = if (row.round) CircleShape else RoundedCornerShape(6.dp),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 10.dp, end = 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = row.title,
                style = TextStyle(
                    fontFamily = RewindFonts.geist,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = Color.White,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (row.subtitle.isNotBlank()) {
                Text(
                    text = row.subtitle,
                    style = TextStyle(
                        fontFamily = RewindFonts.geist,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.55f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier
                    .padding(top = 3.dp)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.1f))
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            scaleX = fraction.coerceIn(0f, 1f) * barProgress.value
                        }
                        .background(Color.White.copy(alpha = 0.75f))
                )
            }
        }
        MonoText(
            text = stringResource(R.string.rwx_min_short, formatMinutes(row.minutes)),
            size = 11.sp,
            alpha = 0.75f,
            modifier = Modifier.width(66.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
    }
}

@Composable
fun TopSongsSlide(slide: RewindSlide.TopSongs, isPageActive: Boolean = false) {
    val actions = LocalRewindActions.current
    val rows = slide.songs.map { item ->
        TopRow(
            title = item.song.title,
            subtitle = cleanArtists(item.song.artistsText),
            coverUrl = item.song.thumbnailUrl,
            minutes = item.minutes,
            // Tapping a row plays that song.
            onClick = { actions?.playSong?.invoke(item.song) },
        )
    }
    TopListSlide(slide.year, R.string.rwx_top_songs, rows, isPageActive, seed = 30)
}

@Composable
fun TopAlbumsSlide(slide: RewindSlide.TopAlbums, isPageActive: Boolean = false) {
    val rows = slide.albums.map { item ->
        TopRow(
            title = item.album.title.orEmpty(),
            subtitle = cleanArtists(item.album.authorsText ?: item.fallbackArtists),
            coverUrl = item.coverUrl(),
            minutes = item.minutes,
        )
    }
    TopListSlide(slide.year, R.string.rwx_top_albums, rows, isPageActive, seed = 31)
}

@Composable
fun TopArtistsSlide(slide: RewindSlide.TopArtists, isPageActive: Boolean = false) {
    val rows = slide.artists.map { item ->
        TopRow(
            title = item.artist.name.orEmpty(),
            subtitle = "",
            coverUrl = item.coverUrl(),
            minutes = item.minutes,
            round = true,
        )
    }
    TopListSlide(slide.year, R.string.rwx_top_artists, rows, isPageActive, seed = 32)
}

@Composable
fun TopPlaylistsSlide(slide: RewindSlide.TopPlaylists, isPageActive: Boolean = false) {
    val rows = slide.playlists.map { item ->
        TopRow(
            title = item.playlist.name,
            subtitle = stringResource(R.string.rwx_playlist_songs, item.songs.toString()),
            coverUrl = item.coverUrl,
            minutes = item.minutes,
        )
    }
    TopListSlide(slide.year, R.string.rwx_top_playlists, rows, isPageActive, seed = 33)
}

package it.fast4x.riplay.extensions.rewind.slides

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yambo.music.R
import it.fast4x.riplay.extensions.rewind.data.CountKind
import it.fast4x.riplay.extensions.rewind.data.RewindSlide
import it.fast4x.riplay.extensions.rewind.ui.BodyText
import it.fast4x.riplay.extensions.rewind.ui.CountUpText
import it.fast4x.riplay.extensions.rewind.ui.CoverMarquee
import it.fast4x.riplay.extensions.rewind.ui.DisplayText
import it.fast4x.riplay.extensions.rewind.ui.Eyebrow
import it.fast4x.riplay.extensions.rewind.ui.SlideFrame
import it.fast4x.riplay.extensions.rewind.ui.displayStyle
import it.fast4x.riplay.extensions.rewind.ui.formatNumber
import it.fast4x.riplay.extensions.rewind.ui.pluralText
import it.fast4x.riplay.extensions.rewind.ui.rememberCoverColors
import it.fast4x.riplay.extensions.rewind.ui.rememberDurationText
import it.fast4x.riplay.extensions.rewind.ui.rewindEnter

/**
 * The numbers pages. Songs is the hero: the year's total minutes, counting up, and what that
 * means in hours. Albums, artists and playlists show their count. Below, the covers run past.
 */
@Composable
fun CountSlide(slide: RewindSlide.Count, isPageActive: Boolean = false) {
    val colors = rememberCoverColors(slide.covers.take(3))
    val isSongs = slide.kind == CountKind.SONGS

    val eyebrow = stringResource(
        if (isSongs) R.string.rwx_minutes_listened else when (slide.kind) {
            CountKind.ALBUMS -> R.string.rwx_eyebrow_albums
            CountKind.ARTISTS -> R.string.rwx_eyebrow_artists
            else -> R.string.rwx_eyebrow_playlists
        }
    )
    val label = stringResource(
        when (slide.kind) {
            CountKind.SONGS -> R.string.rwx_label_songs
            CountKind.ALBUMS -> R.string.rwx_label_albums
            CountKind.ARTISTS -> R.string.rwx_label_artists
            CountKind.PLAYLISTS -> R.string.rwx_label_playlists
        }
    )
    val sub = stringResource(
        when (slide.kind) {
            CountKind.SONGS -> R.string.rwx_count_songs_sub
            CountKind.ALBUMS -> R.string.rwx_count_albums_sub
            CountKind.ARTISTS -> R.string.rwx_count_artists_sub
            CountKind.PLAYLISTS -> R.string.rwx_count_playlists_sub
        }
    )
    val bigNumber = if (isSongs) slide.yearMinutes else slide.count.toLong()
    val minutesForLine = if (isSongs) slide.yearMinutes else slide.minutes
    val duration = rememberDurationText(minutesForLine)
    // Keep the giant number inside the screen when it has many digits.
    val digits = formatNumber(bigNumber).length
    val numberSize = minOf(if (isSongs) 104f else 120f, 280f / (digits * 0.56f)).sp

    SlideFrame(year = slide.year, active = isPageActive, colors = colors, seed = 20 + slide.kind.ordinal) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(8.dp))
            Eyebrow(eyebrow, Modifier.rewindEnter(isPageActive, 0))
            Spacer(Modifier.height(6.dp))
            CountUpText(
                target = bigNumber,
                active = isPageActive,
                style = displayStyle(numberSize),
                modifier = Modifier.rewindEnter(isPageActive, 1),
            )
            if (isSongs) {
                BodyText(
                    text = stringResource(R.string.rwx_equivalent, duration),
                    size = 20.sp,
                    alpha = 0.9f,
                    modifier = Modifier.rewindEnter(isPageActive, 2),
                )
                Spacer(Modifier.height(28.dp))
                DisplayText(
                    text = pluralText(R.plurals.rwx_songs, slide.count),
                    size = 32.sp,
                    modifier = Modifier.rewindEnter(isPageActive, 3),
                )
                BodyText(sub, Modifier.rewindEnter(isPageActive, 4), size = 15.sp, alpha = 0.6f)
            } else {
                DisplayText(
                    text = label,
                    size = 40.sp,
                    modifier = Modifier.rewindEnter(isPageActive, 2),
                )
                Spacer(Modifier.height(10.dp))
                BodyText(
                    text = stringResource(R.string.rwx_count_minutes_line, duration),
                    size = 18.sp,
                    alpha = 0.85f,
                    modifier = Modifier.rewindEnter(isPageActive, 3),
                )
                BodyText(sub, Modifier.rewindEnter(isPageActive, 4), size = 15.sp, alpha = 0.6f)
            }
            // The rest of the page: the user's covers running past, crossed by the Yammbo tape.
            CoverMarquee(
                covers = slide.covers,
                year = slide.year,
                active = isPageActive,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 20.dp)
                    .rewindEnter(isPageActive, 5),
            )
        }
    }
}

package it.fast4x.riplay.extensions.rewind.slides

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yambo.music.R
import it.fast4x.riplay.extensions.listenerlevel.AnnualListenerLevel
import it.fast4x.riplay.extensions.rewind.data.RewindSlide
import it.fast4x.riplay.extensions.rewind.data.rwxTitle
import it.fast4x.riplay.extensions.rewind.ui.BodyText
import it.fast4x.riplay.extensions.rewind.ui.CoverImage
import it.fast4x.riplay.extensions.rewind.ui.DisplayText
import it.fast4x.riplay.extensions.rewind.ui.Eyebrow
import it.fast4x.riplay.extensions.rewind.ui.GhostPill
import it.fast4x.riplay.extensions.rewind.ui.LocalRewindActions
import it.fast4x.riplay.extensions.rewind.ui.MonoText
import it.fast4x.riplay.extensions.rewind.ui.RewindAura
import it.fast4x.riplay.extensions.rewind.ui.RewindFonts
import it.fast4x.riplay.extensions.rewind.ui.SlideFrame
import it.fast4x.riplay.extensions.rewind.ui.WhitePill
import it.fast4x.riplay.extensions.rewind.ui.formatMinutes
import it.fast4x.riplay.extensions.rewind.ui.recordTo
import it.fast4x.riplay.extensions.rewind.ui.rememberCoverColors
import it.fast4x.riplay.extensions.rewind.ui.rewindEnter

/**
 * Closing page: a Wrapped-style summary card (this is what "Share my Rewind" captures) with the
 * top artists, top songs, total minutes and the earned level, then the share / replay buttons.
 */
@Composable
fun OutroSlideComposable(slide: RewindSlide.OutroSlide, isPageActive: Boolean = false) {
    val actions = LocalRewindActions.current
    val colors = rememberCoverColors(slide.covers.take(3))
    val layer = rememberGraphicsLayer()
    val minutes = slide.yearMinutes.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    val level = AnnualListenerLevel.getLevelByMinutes(minutes)

    SlideFrame(year = slide.year, active = isPageActive, colors = colors, seed = 60, showFooter = false, horizontalPadding = 16.dp) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // What gets shared: the card on a plain black frame (no transparent corners).
            Box(
                Modifier
                    .rewindEnter(isPageActive, 0)
                    .recordTo(layer, enabled = isPageActive)
                    .background(Color.Black)
                    .padding(10.dp)
            ) {
                SummaryCard(slide, colors, level.rwxTitle)
            }
            Spacer(Modifier.height(18.dp))
            BodyText(
                text = stringResource(R.string.rwx_thanks),
                size = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.rewindEnter(isPageActive, 1),
            )
            Spacer(Modifier.height(14.dp))
            WhitePill(
                text = stringResource(R.string.rwx_share_rewind),
                icon = R.drawable.share_social,
                onClick = { actions?.share?.invoke(layer) },
                modifier = Modifier
                    .rewindEnter(isPageActive, 2)
                    .fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            GhostPill(
                text = stringResource(R.string.rwx_replay),
                onClick = { actions?.restart?.invoke() },
                modifier = Modifier
                    .rewindEnter(isPageActive, 3)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SummaryCard(slide: RewindSlide.OutroSlide, colors: List<Color>, levelTitle: Int) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
    ) {
        RewindAura(colors = colors, modifier = Modifier.matchParentSize(), seed = 61, animate = false)
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoverImage(
                    url = slide.topSongs.firstOrNull()?.song?.thumbnailUrl,
                    size = 64.dp,
                    shape = RoundedCornerShape(12.dp),
                )
                Column(Modifier.padding(start = 14.dp)) {
                    Eyebrow(stringResource(R.string.rwx_card_eyebrow, slide.year), alpha = 0.8f)
                    DisplayText(
                        text = stringResource(R.string.rwx_your_year),
                        size = 22.sp,
                        lineHeight = 24.sp,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth()) {
                RankColumn(
                    title = stringResource(R.string.rwx_outro_artists),
                    names = slide.topArtists.map { it.artist.name.orEmpty() },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(14.dp))
                RankColumn(
                    title = stringResource(R.string.rwx_outro_songs),
                    names = slide.topSongs.map { it.song.title },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Eyebrow(stringResource(R.string.rwx_outro_minutes), alpha = 0.6f)
                    DisplayText(
                        text = formatMinutes(slide.yearMinutes),
                        size = 38.sp,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Eyebrow(stringResource(R.string.rwx_outro_level), alpha = 0.6f)
                    DisplayText(
                        text = stringResource(levelTitle),
                        size = 20.sp,
                        lineHeight = 22.sp,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            MonoText(
                text = stringResource(R.string.rwx_outro_site),
                size = 11.sp,
                alpha = 0.55f,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RankColumn(title: String, names: List<String>, modifier: Modifier = Modifier) {
    Column(modifier) {
        Eyebrow(title, alpha = 0.6f)
        Spacer(Modifier.height(6.dp))
        names.take(5).forEachIndexed { i, name ->
            Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                MonoText("${i + 1}", Modifier.width(16.dp), size = 11.sp, alpha = 0.5f)
                Text(
                    text = name,
                    style = TextStyle(
                        fontFamily = RewindFonts.geist,
                        fontWeight = if (i == 0) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = if (i == 0) 1f else 0.82f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

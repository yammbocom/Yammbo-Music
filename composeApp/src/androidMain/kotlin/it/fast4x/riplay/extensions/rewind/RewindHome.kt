package it.fast4x.riplay.extensions.rewind

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.yambo.music.R
import it.fast4x.riplay.data.Database
import it.fast4x.riplay.enums.NavRoutes
import it.fast4x.riplay.extensions.rewind.ui.CoverImage
import it.fast4x.riplay.extensions.rewind.ui.DisplayText
import it.fast4x.riplay.extensions.rewind.ui.Eyebrow
import it.fast4x.riplay.extensions.rewind.ui.MonoText
import it.fast4x.riplay.extensions.rewind.ui.RewindAura
import it.fast4x.riplay.extensions.rewind.ui.RewindFonts
import it.fast4x.riplay.extensions.rewind.ui.formatNumber
import it.fast4x.riplay.extensions.rewind.ui.pluralText
import it.fast4x.riplay.extensions.rewind.ui.rememberCoverColors
import it.fast4x.riplay.extensions.rewind.utils.getRewindYear
import it.fast4x.riplay.extensions.rewind.utils.getRewindYears
import kotlinx.coroutines.Dispatchers

/**
 * Home entry to the year in review: a hero card over the aura of the year's number one cover, the
 * top three covers fanned on the right, and one clear action. Shown in December (and January for
 * the previous year) only, and only when that year has listening data.
 */
@Composable
fun HomepageRewind(
    showIfEndOfYear: Boolean = false,
    navController: NavController,
    playlistThumbnailSizeDp: Dp,
    endPaddingValues: PaddingValues,
    disableScrollingText: Boolean
) {
    val years = getRewindYears()
    val year = if (showIfEndOfYear) getRewindYear().takeIf { it != 0 } else years.firstOrNull()
    if (year == null) return

    val hasPrevious = years.count { it != year } > 0
    Column(Modifier.padding(top = 8.dp, bottom = 8.dp)) {
        RewindYearCard(
            year = year,
            onOpen = { navController.navigate("${NavRoutes.rewind.name}/$year") },
        )
        if (hasPrevious) {
            Text(
                text = stringResource(R.string.rwx_previous_years),
                style = TextStyle(
                    fontFamily = RewindFonts.mono,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                    color = Color.White.copy(alpha = 0.6f),
                ),
                modifier = Modifier
                    .padding(start = 28.dp, top = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { navController.navigate(NavRoutes.rewind.name) }
                    .padding(vertical = 4.dp, horizontal = 4.dp),
            )
        }
    }
}

/** The hero card of one year. Renders nothing when that year has no listening data. */
@Composable
fun RewindYearCard(
    year: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val songs by remember(year) { Database.songMostListenedByYear(year, 3) }
        .collectAsState(initial = null, context = Dispatchers.IO)
    val count by remember(year) { Database.songsListenedCountByYear(year) }
        .collectAsState(initial = null, context = Dispatchers.IO)
    val minutes by remember(year) { Database.minutesListenedByYear(year) }
        .collectAsState(initial = 0L, context = Dispatchers.IO)

    val top = songs.orEmpty().filterNotNull()
    val songCount = count?.songs ?: 0
    if (top.isEmpty() || songCount == 0) return

    val covers = top.map { it.song.thumbnailUrl }
    val colors = rememberCoverColors(covers)
    val shape = RoundedCornerShape(28.dp)

    val sweep = rememberInfiniteTransition(label = "rewindSweep").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 5_000
                0f at 0
                1f at 1_800 using FastOutSlowInEasing
                1f at 5_000
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "rewindSweepX",
    )

    BoxWithConstraints(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(200.dp)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
            .background(Color.Black)
            .clickable(onClick = onOpen)
            .drawWithContent {
                drawContent()
                // A soft light passes over the card every few seconds.
                val x = sweep.value * (size.width + 400f) - 200f
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                        start = Offset(x - 120f, 0f),
                        end = Offset(x + 120f, size.height),
                    )
                )
            }
    ) {
        RewindAura(colors = colors, modifier = Modifier.matchParentSize(), seed = year)

        // The cover stack shrinks on narrow cards, and the text always keeps a clear gap to it,
        // so a long or wrapped title never runs into the covers.
        val stackWidth = (maxWidth * 0.34f).coerceIn(112.dp, 150.dp)
        val k = stackWidth / 150.dp

        // Top three covers: #1 in front and straight, #2 and #3 tilted behind it.
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp)
                .size(width = stackWidth, height = 140.dp * k)
        ) {
            val order = listOf(1, 2, 0)
            order.forEach { index ->
                val url = covers.getOrNull(index) ?: return@forEach
                val (x, y, rotation) = when (index) {
                    1 -> Triple((-4).dp * k, 20.dp * k, -9f)
                    2 -> Triple(54.dp * k, 24.dp * k, 9f)
                    else -> Triple(24.dp * k, 0.dp, 0f)
                }
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .offset(x, y)
                        .graphicsLayer { rotationZ = rotation }
                        .shadow(12.dp, RoundedCornerShape(12.dp))
                ) {
                    CoverImage(url, 92.dp * k, shape = RoundedCornerShape(12.dp))
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp, end = 18.dp + stackWidth + 28.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Eyebrow(stringResource(R.string.rwx_card_eyebrow, year), alpha = 0.8f)
            DisplayText(
                text = stringResource(R.string.rwx_your_year),
                size = 26.sp,
                lineHeight = 28.sp,
                maxLines = 2,
                modifier = Modifier.padding(top = 6.dp),
            )
            MonoText(
                // Non-breaking spaces inside each figure, so a narrow card wraps only at the dot.
                text = pluralText(R.plurals.rwx_songs, songCount).replace(' ', ' ') + " · " +
                    stringResource(R.string.rwx_min_short, formatNumber(minutes)).replace(' ', ' '),
                size = 11.sp,
                alpha = 0.75f,
                maxLines = 2,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(
                Modifier
                    .padding(top = 12.dp)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.rwx_view_rewind),
                    style = TextStyle(
                        fontFamily = RewindFonts.geist,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = Color.Black,
                    ),
                    maxLines = 1,
                )
                Image(
                    painter = painterResource(R.drawable.play),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Color.Black),
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(12.dp),
                )
            }
        }
    }
}

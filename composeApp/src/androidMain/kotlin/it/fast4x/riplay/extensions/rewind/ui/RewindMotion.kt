package it.fast4x.riplay.extensions.rewind.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.yambo.music.R

/**
 * Two tilted rows of covers running in opposite directions, edge to edge, crossed by the white
 * Yammbo tape. Fills the free part of a page with the user's own music. The rows bleed past the
 * page padding ([bleed] on each side) and are clipped to the screen, so nothing spills onto the
 * neighbouring page while it turns.
 */
@Composable
fun CoverMarquee(
    covers: List<String?>,
    year: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
    bleed: Dp = 24.dp,
) {
    val urls = covers.filterNotNull().distinct()
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val tile = min(maxHeight * 0.36f, 124.dp)
        if (tile < 56.dp) return@BoxWithConstraints
        val fullWidth = maxWidth + bleed * 2
        Box(
            Modifier
                .requiredWidth(fullWidth)
                .fillMaxSize()
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            if (urls.isNotEmpty()) {
                Column(
                    Modifier.graphicsLayer { rotationZ = -7f },
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CoverRow(urls, tile, active, reverse = false)
                    CoverRow(urls.reversed(), tile, active, reverse = true)
                }
            }
            BrandTape(
                year = year,
                active = active,
                // Longer than the screen, so its tilted ends never show.
                modifier = Modifier
                    .requiredWidth(fullWidth * 1.25f)
                    .graphicsLayer { rotationZ = 5f },
            )
        }
    }
}

/** An endless row of covers; [reverse] runs it the other way. */
@Composable
private fun CoverRow(urls: List<String>, tile: Dp, active: Boolean, reverse: Boolean) {
    // Enough tiles that one copy is always wider than the screen.
    val unit = List(maxOf(8, urls.size)) { urls[it % urls.size] }
    val gap = 12.dp
    val unitWidthPx = with(LocalDensity.current) { ((tile + gap) * unit.size).toPx() }
    val startPx = with(LocalDensity.current) { (tile * 0.6f).toPx() }
    val phase = rememberLoopPhase(periodMs = unit.size * 2_400, active = active)
    Row(
        Modifier
            .wrapContentWidth(align = Alignment.Start, unbounded = true)
            .graphicsLayer {
                val f = phase.value - kotlin.math.floor(phase.value)
                val shift = if (reverse) f - 1f else -f
                translationX = shift * unitWidthPx - startPx
            },
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        repeat(2) {
            unit.forEach { url ->
                Box(Modifier.shadow(10.dp, RoundedCornerShape(14.dp))) {
                    CoverImage(url, tile, shape = RoundedCornerShape(14.dp))
                }
            }
        }
    }
}

/** The Yammbo signature: a white tape with the mark and "YAMMBO MUSIC · REWIND 2026" running. */
@Composable
fun BrandTape(year: Int, active: Boolean, modifier: Modifier = Modifier) {
    val text = "YAMMBO MUSIC  ·  ${stringResource(R.string.rwx_rewind).uppercase()} $year"
    Box(
        modifier
            .shadow(16.dp)
            .background(Color.White)
            .height(38.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(
                    if (active) Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        repeatDelayMillis = 0,
                        initialDelayMillis = 0,
                        spacing = MarqueeSpacing(0.dp),
                        velocity = 40.dp,
                    ) else Modifier
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(6) {
                Image(
                    painter = painterResource(R.drawable.app_icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Color.Black),
                    modifier = Modifier
                        .padding(start = 18.dp, end = 10.dp)
                        .size(16.dp),
                )
                androidx.compose.material3.Text(
                    text = text,
                    style = TextStyle(
                        fontFamily = RewindFonts.mono,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        letterSpacing = 2.sp,
                        color = Color.Black,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
                Box(Modifier.width(8.dp))
            }
        }
    }
}

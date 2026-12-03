package it.fast4x.riplay.extensions.rewind.slides

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.yambo.music.R
import it.fast4x.riplay.extensions.rewind.data.RewindSlide
import it.fast4x.riplay.extensions.rewind.ui.BodyText
import it.fast4x.riplay.extensions.rewind.ui.CoverImage
import it.fast4x.riplay.extensions.rewind.ui.DisplayText
import it.fast4x.riplay.extensions.rewind.ui.Eyebrow
import it.fast4x.riplay.extensions.rewind.ui.RewindFonts
import it.fast4x.riplay.extensions.rewind.ui.SlideFrame
import it.fast4x.riplay.extensions.rewind.ui.rememberCoverColors
import it.fast4x.riplay.extensions.rewind.ui.rememberLoopPhase
import it.fast4x.riplay.extensions.rewind.ui.rewindEnter
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Chapter card: a huge outlined number, a record (the chapter's cover as the sleeve, a spinning
 * vinyl sliding out of it) and a two-line title whose lines rise one by one.
 */
@Composable
fun IntermediateSlide(slide: RewindSlide.Intermediate, isPageActive: Boolean = false) {
    // Each chapter borrows the colours of a different cover, and shows that cover.
    val cover = slide.covers.getOrNull(slide.chapter - 1) ?: slide.covers.firstOrNull { it != null }
    val colors = rememberCoverColors(
        listOf(slide.covers.getOrNull(slide.chapter - 1), slide.covers.getOrNull(slide.chapter))
    )
    val number = "%02d".format(slide.chapter)
    val title = stringResource(
        when (slide.chapter) {
            1 -> R.string.rwx_ch1_title
            2 -> R.string.rwx_ch2_title
            3 -> R.string.rwx_ch3_title
            else -> R.string.rwx_ch4_title
        }
    )
    val subtitle = stringResource(
        when (slide.chapter) {
            1 -> R.string.rwx_ch1_sub
            2 -> R.string.rwx_ch2_sub
            3 -> R.string.rwx_ch3_sub
            else -> R.string.rwx_ch4_sub
        }
    )

    // Two lines: the words are split in half so the title always reads as a stack.
    val words = title.split(" ")
    val firstLineCount = if (words.size <= 2) 1 else (words.size + 1) / 2
    val lines = listOf(
        words.take(firstLineCount).joinToString(" "),
        words.drop(firstLineCount).joinToString(" "),
    ).filter { it.isNotBlank() }

    SlideFrame(year = slide.year, active = isPageActive, colors = colors, seed = 10 + slide.chapter) {
        androidx.compose.material3.Text(
            text = number,
            style = TextStyle(
                // Geist, not Geist Mono: the mono face has a slashed zero ("Ø1").
                fontFamily = RewindFonts.geist,
                fontWeight = FontWeight.Medium,
                fontSize = 190.sp,
                letterSpacing = (-10).sp,
                color = Color.White.copy(alpha = 0.35f),
                drawStyle = Stroke(width = 3f),
            ),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-8).dp, y = 8.dp)
                .rewindEnter(isPageActive, 0),
        )
        Column(Modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                // The record overlaps the lower half of the number, which stays readable behind
                // it. On short screens the gap goes first, then the record shrinks or hides.
                val topGap = if (maxHeight > 330.dp) 130.dp else 0.dp
                // Sleeve + the vinyl sticking out of it is about 1.45 sleeves wide.
                val sleeve = min(min((maxHeight - topGap) * 0.92f, maxWidth / 1.5f), 230.dp)
                if (sleeve >= 96.dp) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(top = topGap),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChapterRecord(cover = cover, sleeve = sleeve, active = isPageActive)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.Bottom) {
                Eyebrow(
                    text = stringResource(R.string.rwx_chapter, number),
                    modifier = Modifier.rewindEnter(isPageActive, 1),
                )
                Spacer(Modifier.height(14.dp))
                lines.forEachIndexed { i, line ->
                    DisplayText(
                        text = line,
                        size = 52.sp,
                        lineHeight = 54.sp,
                        modifier = Modifier.rewindEnter(isPageActive, 2 + i),
                    )
                }
                Spacer(Modifier.height(18.dp))
                BodyText(
                    text = subtitle,
                    size = 18.sp,
                    modifier = Modifier.rewindEnter(isPageActive, 2 + lines.size),
                )
                Box(Modifier.height(16.dp))
            }
        }
    }
}

/**
 * A record: the cover as a sleeve that glides in, then a vinyl slides out to its right and keeps
 * spinning (its label is the same cover). Every per-frame value is read in the draw phase.
 */
@Composable
private fun ChapterRecord(cover: String?, sleeve: Dp, active: Boolean) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            delay(150)
            enter.animateTo(1f, tween(1_100, easing = EaseOutCubic))
        } else {
            delay(500)
            enter.snapTo(0f)
        }
    }
    val spin = rememberLoopPhase(5_000, active)
    val bob = rememberLoopPhase(6_000, active)
    val density = LocalDensity.current
    val slideOutPx = with(density) { (sleeve * 0.45f).toPx() }
    val bobPx = with(density) { 5.dp.toPx() }
    val enterPx = with(density) { 90.dp.toPx() }
    val disc = sleeve * 0.94f
    val label = disc * 0.36f

    // Centre the whole record (sleeve + vinyl peeking out) rather than the sleeve alone.
    Box(
        Modifier
            .size(width = sleeve * 1.45f, height = sleeve)
            .graphicsLayer { translationY = sin(2f * PI.toFloat() * bob.value) * bobPx },
    ) {
        // Vinyl, behind the sleeve.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = (sleeve - disc) / 2)
                .size(disc)
                .graphicsLayer {
                    val out = ((enter.value - 0.3f) / 0.7f).coerceIn(0f, 1f)
                    translationX = out * slideOutPx
                    alpha = (enter.value * 3f).coerceAtMost(1f)
                    rotationZ = spin.value * 360f
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(
                    Brush.radialGradient(
                        0f to Color(0xFF232323),
                        0.7f to Color(0xFF0C0C0C),
                        1f to Color(0xFF050505),
                        center = center,
                        radius = r,
                    ),
                )
                // Grooves.
                var g = r * 0.42f
                while (g < r * 0.97f) {
                    drawCircle(Color.White.copy(alpha = 0.05f), radius = g, style = Stroke(width = 1f))
                    g += r * 0.035f
                }
                drawCircle(Color.White.copy(alpha = 0.12f), radius = r * 0.98f, style = Stroke(width = 2f))
            }
            CoverImage(
                url = cover,
                size = label,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.Center),
            )
            Canvas(Modifier.align(Alignment.Center).size(label)) {
                drawCircle(Color(0xFF0A0A0A), radius = size.minDimension * 0.06f)
            }
        }
        // Fixed light reflection over the spinning vinyl, so the spin reads as real.
        Canvas(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = (sleeve - disc) / 2)
                .size(disc)
                .graphicsLayer {
                    val out = ((enter.value - 0.3f) / 0.7f).coerceIn(0f, 1f)
                    translationX = out * slideOutPx
                    alpha = (enter.value * 3f).coerceAtMost(1f)
                }
        ) {
            drawCircle(
                Brush.sweepGradient(
                    0f to Color.Transparent,
                    0.12f to Color.White.copy(alpha = 0.10f),
                    0.25f to Color.Transparent,
                    0.62f to Color.Transparent,
                    0.75f to Color.White.copy(alpha = 0.07f),
                    0.88f to Color.Transparent,
                    center = Offset(size.width / 2f, size.height / 2f),
                ),
            )
        }
        // Sleeve: glides in from the right with a small turn.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer {
                    val e = enter.value
                    translationX = (1f - e) * enterPx
                    alpha = e
                    rotationZ = -3f - (1f - e) * 9f
                }
                .shadow(24.dp, RoundedCornerShape(10.dp))
        ) {
            CoverImage(cover, sleeve, shape = RoundedCornerShape(10.dp))
        }
    }
}

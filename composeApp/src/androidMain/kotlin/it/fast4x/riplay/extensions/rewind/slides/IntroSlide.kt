package it.fast4x.riplay.extensions.rewind.slides

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yambo.music.R
import it.fast4x.riplay.extensions.rewind.data.RewindSlide
import it.fast4x.riplay.extensions.rewind.ui.BodyText
import it.fast4x.riplay.extensions.rewind.ui.CoverImage
import it.fast4x.riplay.extensions.rewind.ui.DisplayText
import it.fast4x.riplay.extensions.rewind.ui.Eyebrow
import it.fast4x.riplay.extensions.rewind.ui.MonoText
import it.fast4x.riplay.extensions.rewind.ui.SlideFrame
import it.fast4x.riplay.extensions.rewind.ui.displayStyle
import it.fast4x.riplay.extensions.rewind.ui.rememberCoverColors
import it.fast4x.riplay.extensions.rewind.ui.rememberLoopPhase
import it.fast4x.riplay.extensions.rewind.ui.rewindEnter

/** Opening page: a drifting wall of the year's covers fading into a giant "Rewind". */
@Composable
fun IntroSlide(slide: RewindSlide.IntroSlide, isPageActive: Boolean = false) {
    val colors = rememberCoverColors(slide.covers.take(3))

    SlideFrame(
        year = slide.year,
        active = isPageActive,
        colors = colors,
        seed = 1,
        showFooter = false,
        backdrop = {
            if (slide.covers.isNotEmpty()) {
                CoverCollage(slide.covers, isPageActive)
                // Darkens the collage so the type always wins.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.25f),
                                0.3f to Color.Black.copy(alpha = 0.35f),
                                0.52f to Color.Black.copy(alpha = 0.88f),
                                0.62f to Color.Black,
                                1f to Color.Black,
                            )
                        )
                )
            }
        },
    ) {
        // Text sits low, under the cover wall; the bottom padding leaves room for "tap to start".
        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = 44.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.Start,
        ) {
            Box(
                Modifier
                    .rewindEnter(isPageActive, 0)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.app_icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(28.dp))
            Eyebrow(stringResource(R.string.rwx_intro_eyebrow), Modifier.rewindEnter(isPageActive, 1))
            Spacer(Modifier.height(8.dp))
            DisplayText(
                text = stringResource(R.string.rwx_rewind),
                size = 92.sp,
                modifier = Modifier.rewindEnter(isPageActive, 2),
            )
            // The year as an outline: the giant "Rewind" stays the solid element.
            androidx.compose.material3.Text(
                text = slide.year.toString(),
                style = displayStyle(92.sp, FontWeight.Bold).copy(
                    color = Color.White,
                    drawStyle = Stroke(width = 3f),
                ),
                maxLines = 1,
                modifier = Modifier.rewindEnter(isPageActive, 3),
            )
            Spacer(Modifier.height(24.dp))
            BodyText(
                text = stringResource(R.string.rwx_intro_line, slide.year),
                size = 18.sp,
                alpha = 0.85f,
                modifier = Modifier.rewindEnter(isPageActive, 4),
            )
            Spacer(Modifier.height(14.dp))
            MonoText(
                text = stringResource(R.string.rwx_private_note),
                size = 11.sp,
                alpha = 0.5f,
                maxLines = 3,
                modifier = Modifier.rewindEnter(isPageActive, 5),
            )
        }

        val pulse = rememberLoopPhase(2_200, isPageActive)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.rewindEnter(isPageActive, 6).graphicsLayer { alpha = (0.675f + 0.325f * kotlin.math.sin(2f * Math.PI.toFloat() * pulse.value)) * 0.9f }) {
                Eyebrow(stringResource(R.string.rwx_tap_to_start), textAlign = TextAlign.Center, alpha = 1f)
            }
        }
    }
}

/**
 * A wall of sharp, square covers, tilted and wider than the screen. Rows drift sideways in
 * alternating directions; the overlay fades the wall into black behind the title.
 */
@Composable
private fun CoverCollage(covers: List<String?>, active: Boolean) {
    val drift = rememberLoopPhase(18_000, active)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = 4
        val gap = 8.dp
        val tile = (maxWidth * 1.3f - gap * (columns - 1)) / columns
        val rows = ((maxHeight * 0.7f) / (tile + gap)).toInt() + 2
        Column(
            Modifier
                .requiredWidth(maxWidth * 1.3f)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    rotationZ = -7f
                    translationY = -tile.toPx() * 0.35f
                },
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            repeat(rows) { row ->
                val direction = if (row % 2 == 0) 1f else -1f
                Row(
                    Modifier.graphicsLayer {
                        translationX = direction * tile.toPx() * 0.25f *
                            kotlin.math.sin(2f * Math.PI.toFloat() * drift.value)
                    },
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    repeat(columns) { col ->
                        CoverImage(
                            url = covers[(row * columns + col + row) % covers.size],
                            size = tile,
                            shape = RoundedCornerShape(10.dp),
                        )
                    }
                }
            }
        }
    }
}

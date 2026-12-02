package it.fast4x.riplay.extensions.rewind.slides

import android.os.Build
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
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

/** Opening page: a slowly drifting, blurred collage of the year's covers under a giant "Rewind". */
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
                                0f to Color.Black.copy(alpha = 0.55f),
                                0.5f to Color.Black.copy(alpha = 0.62f),
                                1f to Color.Black.copy(alpha = 0.9f),
                            )
                        )
                )
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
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

/** 3x3 grid of covers, tilted and larger than the screen, drifting upward and back. */
@Composable
private fun CoverCollage(covers: List<String?>, active: Boolean) {
    val tiles = List(9) { covers[it % covers.size] }
    val drift = rememberLoopPhase(16_000, active)
    // Blur is a no-op below Android 12; the darkening overlay keeps it readable either way.
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(14.dp) else Modifier
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationZ = -8f
                scaleX = 1.45f
                scaleY = 1.45f
                translationY = 40f * kotlin.math.sin(2f * Math.PI.toFloat() * drift.value)
                alpha = 0.9f
            }
            .then(blurModifier),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(3) { row ->
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(3) { col ->
                    CoverImage(
                        url = tiles[row * 3 + col],
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            }
        }
    }
}

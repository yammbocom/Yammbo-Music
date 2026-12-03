package it.fast4x.riplay.extensions.rewind.slides

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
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
import it.fast4x.riplay.extensions.rewind.data.rwxDescription
import it.fast4x.riplay.extensions.rewind.data.rwxTitle
import it.fast4x.riplay.extensions.rewind.ui.BodyText
import it.fast4x.riplay.extensions.rewind.ui.DisplayText
import it.fast4x.riplay.extensions.rewind.ui.Eyebrow
import it.fast4x.riplay.extensions.rewind.ui.RewindFonts
import it.fast4x.riplay.extensions.rewind.ui.SlideFrame
import it.fast4x.riplay.extensions.rewind.ui.formatNumber
import it.fast4x.riplay.extensions.rewind.ui.rememberCoverColors
import it.fast4x.riplay.extensions.rewind.ui.rememberLoopPhase
import it.fast4x.riplay.extensions.rewind.ui.rewindEnter

private fun AnnualListenerLevel.icon(): Int = when (this) {
    AnnualListenerLevel.SonicWhisper -> R.drawable.musical_note
    AnnualListenerLevel.TheSoundExplorer -> R.drawable.headphones
    AnnualListenerLevel.TheDailyWanderer -> R.drawable.music
    AnnualListenerLevel.SoulNavigator -> R.drawable.music_album
    AnnualListenerLevel.TheSonicOracle -> R.drawable.music_equalizer
    AnnualListenerLevel.TheLegend -> R.drawable.trophy
}

/** The year's listener badge, computed from the minutes of THIS slide's year. */
@Composable
fun AnnualListenerSlide(slide: RewindSlide.AnnualListener, isPageActive: Boolean = false) {
    val colors = rememberCoverColors(slide.covers.take(3))
    val minutes = slide.yearMinutes.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    val level = AnnualListenerLevel.getLevelByMinutes(minutes)
    val levels = AnnualListenerLevel.values()
    val isMax = level == AnnualListenerLevel.TheLegend
    val next = AnnualListenerLevel.getNextLevel(level)
    val (rangeStart, rangeEnd) = AnnualListenerLevel.getRangeLevel(level)
    val ringColor = colors.firstOrNull() ?: Color.White
    val pulse = rememberLoopPhase(2_400, isPageActive)

    SlideFrame(year = slide.year, active = isPageActive, colors = colors, seed = 50) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Eyebrow(
                stringResource(R.string.rwx_annual_eyebrow, slide.year),
                Modifier.rewindEnter(isPageActive, 0),
                alpha = 0.85f,
            )
            Spacer(Modifier.height(16.dp))

            // Badge: white ring that picks up the aura colour, icon in the middle.
            Box(
                Modifier
                    .rewindEnter(isPageActive, 1)
                    .size(92.dp)
                    .drawBehind {
                        val stroke = 3.dp.toPx()
                        // Sound waves leaving the badge, two out of step.
                        for (k in 0..1) {
                            val f = (pulse.value + k * 0.5f) % 1f
                            drawCircle(
                                color = ringColor.copy(alpha = (1f - f) * 0.45f),
                                radius = size.minDimension / 2f * (1f + 0.9f * f),
                                style = Stroke(2.dp.toPx()),
                            )
                        }
                        drawCircle(Color.Black.copy(alpha = 0.55f))
                        drawArc(
                            brush = Brush.sweepGradient(listOf(Color.White, ringColor, Color.White)),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(level.icon()),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            DisplayText(
                text = stringResource(level.rwxTitle),
                size = 36.sp,
                lineHeight = 38.sp,
                maxLines = 2,
                textAlign = TextAlign.Center,
                modifier = Modifier.rewindEnter(isPageActive, 2),
            )
            BodyText(
                text = stringResource(level.rwxDescription),
                size = 14.sp,
                maxLines = 3,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .rewindEnter(isPageActive, 3),
            )
            Spacer(Modifier.height(18.dp))

            // Ladder: the top level first, the one earned inverted (white pill, black text).
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                levels.reversed().forEachIndexed { i, item ->
                    val isCurrent = item == level
                    val isLocked = item.ordinal > level.ordinal
                    LadderRow(
                        number = item.ordinal + 1,
                        name = stringResource(item.rwxTitle),
                        isCurrent = isCurrent,
                        isLocked = isLocked,
                        modifier = Modifier.rewindEnter(isPageActive, 4 + i),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            BodyText(
                text = if (isMax) stringResource(R.string.rwx_max_level)
                else stringResource(
                    R.string.rwx_next_level,
                    formatNumber(AnnualListenerLevel.getDistanceToNextLevel(minutes)),
                    stringResource(next.rwxTitle),
                ),
                size = 14.sp,
                alpha = 0.9f,
                weight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.rewindEnter(isPageActive, 10),
            )
            if (!isMax) {
                val fraction = ((minutes - rangeStart).toFloat() / (rangeEnd - rangeStart).coerceAtLeast(1)).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .padding(top = 8.dp)
                        .rewindEnter(isPageActive, 11)
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(3.dp)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

@Composable
private fun LadderRow(
    number: Int,
    name: String,
    isCurrent: Boolean,
    isLocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val textColor = if (isCurrent) Color.Black else Color.White.copy(alpha = if (isLocked) 0.38f else 0.8f)
    Row(
        modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (isCurrent) Color.White else Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "%02d".format(number),
            style = TextStyle(
                fontFamily = RewindFonts.mono,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = textColor.copy(alpha = textColor.alpha * 0.8f),
            ),
            modifier = Modifier.width(28.dp),
        )
        Text(
            text = name,
            style = TextStyle(
                fontFamily = RewindFonts.geist,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 14.sp,
                color = textColor,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

package it.fast4x.riplay.extensions.rewind.slides

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yambo.music.R
import it.fast4x.riplay.extensions.rewind.data.RewindSlide
import it.fast4x.riplay.extensions.rewind.ui.BodyText
import it.fast4x.riplay.extensions.rewind.ui.DisplayText
import it.fast4x.riplay.extensions.rewind.ui.Eyebrow
import it.fast4x.riplay.extensions.rewind.ui.RewindFonts
import it.fast4x.riplay.extensions.rewind.ui.SlideFrame
import it.fast4x.riplay.extensions.rewind.ui.rememberCoverColors
import it.fast4x.riplay.extensions.rewind.ui.rewindEnter

/** Chapter card: a huge outlined number, a two-line title whose lines rise one by one. */
@Composable
fun IntermediateSlide(slide: RewindSlide.Intermediate, isPageActive: Boolean = false) {
    // Each chapter borrows the colours of a different cover.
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
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Bottom,
        ) {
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

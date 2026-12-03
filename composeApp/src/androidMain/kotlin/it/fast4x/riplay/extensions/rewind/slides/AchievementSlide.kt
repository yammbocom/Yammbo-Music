package it.fast4x.riplay.extensions.rewind.slides

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yambo.music.R
import it.fast4x.riplay.commonutils.cleanPrefix
import it.fast4x.riplay.extensions.rewind.data.AchievementData
import it.fast4x.riplay.extensions.rewind.data.RewindSlide
import it.fast4x.riplay.extensions.rewind.ui.BodyText
import it.fast4x.riplay.extensions.rewind.ui.CountUpSentence
import it.fast4x.riplay.extensions.rewind.ui.CoverImage
import it.fast4x.riplay.extensions.rewind.ui.DisplayText
import it.fast4x.riplay.extensions.rewind.ui.EqualizerBars
import it.fast4x.riplay.extensions.rewind.ui.Eyebrow
import it.fast4x.riplay.extensions.rewind.ui.RewindFonts
import it.fast4x.riplay.extensions.rewind.ui.SlideFrame
import it.fast4x.riplay.extensions.rewind.ui.breathing
import it.fast4x.riplay.extensions.rewind.ui.cleanArtists
import it.fast4x.riplay.extensions.rewind.ui.glassCard
import it.fast4x.riplay.extensions.rewind.ui.rememberCoverColors
import it.fast4x.riplay.extensions.rewind.ui.rewindEnter

/**
 * "Your song / album / artist / playlist of the year": a blurred, tinted copy of the cover fills
 * the page, the cover itself breathes in the middle, and a glass card says what the minutes mean.
 */
@Composable
private fun AchievementSlide(
    year: Int,
    eyebrow: String,
    data: AchievementData,
    levelTitle: String,
    levelDescription: String,
    minutesRes: Int,
    round: Boolean,
    isPageActive: Boolean,
    seed: Int,
) {
    val colors = rememberCoverColors(data.thumbnailUrl)
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val subtitle = cleanArtists(data.subtitle)

    SlideFrame(
        year = year,
        active = isPageActive,
        colors = colors,
        seed = seed,
        backdrop = {
            CoverImage(
                url = data.thumbnailUrl,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (canBlur) Modifier.blur(96.dp) else Modifier)
                    .alpha(if (canBlur) 0.36f else 0.2f),
                shape = RectangleShape,
            )
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val coverSize: Dp = (maxHeight - 350.dp).coerceIn(150.dp, 260.dp)
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.rewindEnter(isPageActive, 0),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Eyebrow(eyebrow, alpha = 0.85f)
                    if (data.songPreview != null) {
                        Spacer(Modifier.width(10.dp))
                        EqualizerBars(active = isPageActive)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Column(Modifier.rewindEnter(isPageActive, 1)) {
                    val shape = if (round) CircleShape else RoundedCornerShape(20.dp)
                    CoverImage(
                        url = data.thumbnailUrl,
                        size = coverSize,
                        shape = shape,
                        modifier = Modifier
                            .breathing(isPageActive)
                            .shadow(28.dp, shape, clip = false),
                    )
                }
                Spacer(Modifier.height(18.dp))
                DisplayText(
                    text = cleanPrefix(data.title.orEmpty()),
                    size = 30.sp,
                    lineHeight = 32.sp,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.rewindEnter(isPageActive, 2),
                )
                if (subtitle.isNotBlank()) {
                    BodyText(
                        text = subtitle,
                        size = 16.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .rewindEnter(isPageActive, 3),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier
                        .rewindEnter(isPageActive, 4)
                        .fillMaxWidth()
                        .glassCard(22.dp)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    DisplayText(
                        text = levelTitle,
                        size = 22.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                    CountUpSentence(
                        res = minutesRes,
                        target = data.minutes,
                        active = isPageActive,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = RewindFonts.mono,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
                        ),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    BodyText(
                        text = levelDescription,
                        size = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SongAchievementSlide(slide: RewindSlide.SongAchievement, isPageActive: Boolean = false) {
    AchievementSlide(
        year = slide.year,
        eyebrow = stringResource(R.string.rwx_fav_song),
        data = slide.data,
        levelTitle = stringResource(slide.level.title),
        levelDescription = stringResource(slide.level.description),
        minutesRes = R.string.rwx_listened_min_f,
        round = false,
        isPageActive = isPageActive,
        seed = 40,
    )
}

@Composable
fun AlbumAchievementSlide(slide: RewindSlide.AlbumAchievement, isPageActive: Boolean = false) {
    AchievementSlide(
        year = slide.year,
        eyebrow = stringResource(R.string.rwx_fav_album),
        data = slide.data,
        levelTitle = stringResource(slide.level.title),
        levelDescription = stringResource(slide.level.description),
        minutesRes = R.string.rwx_listened_min_m,
        round = false,
        isPageActive = isPageActive,
        seed = 41,
    )
}

@Composable
fun PlaylistAchievementSlide(slide: RewindSlide.PlaylistAchievement, isPageActive: Boolean = false) {
    AchievementSlide(
        year = slide.year,
        eyebrow = stringResource(R.string.rwx_fav_playlist),
        data = slide.data,
        levelTitle = stringResource(slide.level.title),
        levelDescription = stringResource(slide.level.description),
        minutesRes = R.string.rwx_listened_min_f,
        round = false,
        isPageActive = isPageActive,
        seed = 42,
    )
}

@Composable
fun ArtistAchievementSlide(slide: RewindSlide.ArtistAchievement, isPageActive: Boolean = false) {
    AchievementSlide(
        year = slide.year,
        eyebrow = stringResource(R.string.rwx_fav_artist),
        data = slide.data,
        levelTitle = stringResource(slide.level.title),
        levelDescription = stringResource(slide.level.description),
        minutesRes = R.string.rwx_listened_min_m,
        round = true,
        isPageActive = isPageActive,
        seed = 43,
    )
}

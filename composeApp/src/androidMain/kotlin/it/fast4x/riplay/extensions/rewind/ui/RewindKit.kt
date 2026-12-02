package it.fast4x.riplay.extensions.rewind.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.yambo.music.R
import it.fast4x.riplay.commonutils.thumbnail
import it.fast4x.riplay.data.models.Song
import it.fast4x.riplay.ui.styling.GeistMonoFamily
import it.fast4x.riplay.utils.getBitmapFromUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/*
 * Building blocks shared by every Rewind page. The look is Noir: a black base, giant Geist type,
 * and colour only from the album art (the aura behind each page is made of the covers' colours).
 */

// ---------------------------------------------------------------------------------------------
// Typography
// ---------------------------------------------------------------------------------------------

object RewindFonts {
    val geist = FontFamily(
        Font(R.font.geist_w300, FontWeight.Light),
        Font(R.font.geist_w400, FontWeight.Normal),
        Font(R.font.geist_w500, FontWeight.Medium),
        Font(R.font.geist_w600, FontWeight.SemiBold),
        Font(R.font.geist_w700, FontWeight.Bold),
    )
    val mono: FontFamily = GeistMonoFamily
}

fun displayStyle(
    size: TextUnit,
    weight: FontWeight = FontWeight.Bold,
    color: Color = Color.White,
): TextStyle = TextStyle(
    fontFamily = RewindFonts.geist,
    fontWeight = weight,
    fontSize = size,
    lineHeight = size * 1.0f,
    letterSpacing = (-0.04).em,
    color = color,
)

/** Giant Geist text, the main graphic element of the pages. */
@Composable
fun DisplayText(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Bold,
    color: Color = Color.White,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = size,
) {
    Text(
        text = text,
        style = displayStyle(size, weight, color).copy(lineHeight = lineHeight),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = modifier,
    )
}

/** Small mono kicker above a headline. */
@Composable
fun Eyebrow(
    text: String,
    modifier: Modifier = Modifier,
    alpha: Float = 0.65f,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        style = TextStyle(
            fontFamily = RewindFonts.mono,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            letterSpacing = 2.sp,
            color = Color.White.copy(alpha = alpha),
        ),
        textAlign = textAlign,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun BodyText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 16.sp,
    alpha: Float = 0.72f,
    weight: FontWeight = FontWeight.Normal,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = RewindFonts.geist,
            fontWeight = weight,
            fontSize = size,
            lineHeight = size * 1.4f,
            color = Color.White.copy(alpha = alpha),
        ),
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun MonoText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 12.sp,
    alpha: Float = 0.7f,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = RewindFonts.mono,
            fontWeight = FontWeight.Medium,
            fontSize = size,
            color = Color.White.copy(alpha = alpha),
        ),
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

// ---------------------------------------------------------------------------------------------
// Text helpers
// ---------------------------------------------------------------------------------------------

private val connectorTokens = setOf("y", "&", "and", "e", "x", "feat.", "feat", "ft.", "ft", "con", "with")

/** Exact artist names of a songs.artistsText: split on commas, no blanks or connectors, no repeats. */
fun splitArtists(text: String?): List<String> =
    text.orEmpty()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() && it.lowercase() !in connectorTokens }
        .distinctBy { it.lowercase() }

/** "Bad Bunny,  y , YOVNGCHIMI" -> "Bad Bunny, YOVNGCHIMI". */
fun cleanArtists(text: String?): String = splitArtists(text).joinToString(", ")

fun formatNumber(value: Long): String = NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

fun formatNumber(value: Int): String = formatNumber(value.toLong())

/** "1.012" style minutes, no unit. */
fun formatMinutes(minutes: Long): String = formatNumber(minutes)

/** "16 horas y 52 minutos"; days and hours once past 48 hours. */
@Composable
fun rememberDurationText(minutes: Long): String {
    val resources = LocalContext.current.resources
    return remember(minutes, resources.configuration) {
        fun plural(id: Int, n: Long) = resources.getQuantityString(id, n.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), formatNumber(n))
        fun join(a: String, b: String) = resources.getString(R.string.rwx_and, a, b)
        val totalHours = minutes / 60
        val parts: List<String> = if (totalHours > 48) {
            val days = totalHours / 24
            val hours = totalHours % 24
            listOfNotNull(plural(R.plurals.rwx_days, days), if (hours > 0) plural(R.plurals.rwx_hours, hours) else null)
        } else {
            val mins = minutes % 60
            listOfNotNull(
                if (totalHours > 0) plural(R.plurals.rwx_hours, totalHours) else null,
                if (mins > 0 || totalHours == 0L) plural(R.plurals.rwx_minutes, mins) else null,
            )
        }
        if (parts.size == 2) join(parts[0], parts[1]) else parts.firstOrNull().orEmpty()
    }
}

@Composable
fun pluralText(id: Int, count: Int): String =
    LocalContext.current.resources.getQuantityString(id, count, formatNumber(count))

// ---------------------------------------------------------------------------------------------
// Colours from the covers
// ---------------------------------------------------------------------------------------------

private val coverColorCache = LruCache<String, List<Color>>(96)

/** Makes a palette swatch glow on black: enough saturation and brightness, never muddy. */
private fun glow(argb: Int): Color {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(argb, hsv)
    val gray = hsv[1] < 0.12f
    hsv[1] = if (gray) hsv[1] else (hsv[1] * 1.1f + 0.1f).coerceIn(0.4f, 1f)
    hsv[2] = hsv[2].coerceIn(if (gray) 0.55f else 0.6f, 1f)
    return Color(AndroidColor.HSVToColor(hsv))
}

private suspend fun loadCoverColors(context: android.content.Context, url: String): List<Color> {
    coverColorCache.get(url)?.let { return it }
    val colors = withContext(Dispatchers.IO) {
        runCatching {
            // Same bucketed URL the visible covers ask for (coil's imageLoader, software bitmap), so
            // this is served from its caches. The DB often stores 60-120 px thumbnails.
            val bitmap = getBitmapFromUrl(context, url.thumbnail(240) ?: url)
            val small = Bitmap.createScaledBitmap(bitmap, 64, 64, true)
            val palette = Palette.from(small).generate()
            listOfNotNull(
                palette.vibrantSwatch,
                palette.darkVibrantSwatch,
                palette.lightVibrantSwatch,
                palette.mutedSwatch,
                palette.dominantSwatch,
            ).map { glow(it.rgb) }.distinct()
        }.getOrDefault(emptyList())
    }
    if (colors.isNotEmpty()) coverColorCache.put(url, colors)
    return colors
}

/** Colours of one cover; empty until loaded (or if it fails). */
@Composable
fun rememberCoverColors(url: String?): List<Color> = rememberCoverColors(listOf(url))

/** Colours of several covers, interleaved so every cover is represented. */
@Composable
fun rememberCoverColors(urls: List<String?>): List<Color> {
    val context = LocalContext.current
    val key = urls.filterNotNull().filter { it.isNotBlank() }.take(6)
    val state: State<List<Color>> = produceState(initialValue = emptyList(), key) {
        if (key.isEmpty()) return@produceState
        val perCover = coroutineScope {
            key.map { async { loadCoverColors(context, it) } }.awaitAll()
        }
        val merged = buildList {
            for (round in 0 until 2) perCover.forEach { list -> list.getOrNull(round)?.let(::add) }
        }.distinct().take(6)
        value = merged
    }
    return state.value
}

// ---------------------------------------------------------------------------------------------
// Looping phase: runs only while [active], so hidden pages cost nothing
// ---------------------------------------------------------------------------------------------

/**
 * A value that grows by 1 every [periodMs] while [active] and holds still otherwise (a hidden page
 * draws a static frame). Read it in the draw phase only.
 */
@Composable
fun rememberLoopPhase(periodMs: Int, active: Boolean): State<Float> {
    val phase = remember { Animatable(0f) }
    LaunchedEffect(active, periodMs) {
        if (active) {
            while (true) {
                phase.animateTo(phase.value + 1f, tween(periodMs, easing = LinearEasing))
                // Guards against a zero animation scale finishing instantly in a tight loop.
                withFrameNanos { }
            }
        }
    }
    return phase.asState()
}

// ---------------------------------------------------------------------------------------------
// Aura
// ---------------------------------------------------------------------------------------------

private val grainBitmap: ImageBitmap by lazy {
    val size = 128
    val random = java.util.Random(7)
    val pixels = IntArray(size * size) {
        val a = random.nextInt(256)
        AndroidColor.argb(a, 255, 255, 255)
    }
    Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * The page background: black, three big colour blobs that drift slowly, a scrim for legibility,
 * fine grain and a vignette. Everything animated is read in the draw phase only, so it never
 * recomposes. Without [colors] the blobs are faint white (the page stays monochrome).
 */
@Composable
fun RewindAura(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    seed: Int = 0,
    animate: Boolean = true,
) {
    val fallback = Color.White.copy(alpha = 0.10f)
    val c0 by animateColorAsState(colors.getOrNull(0) ?: fallback, tween(800), label = "aura0")
    val c1 by animateColorAsState(colors.getOrNull(1) ?: colors.getOrNull(0) ?: fallback, tween(800), label = "aura1")
    val c2 by animateColorAsState(
        colors.getOrNull(2) ?: colors.getOrNull(1) ?: colors.getOrNull(0) ?: fallback, tween(800), label = "aura2"
    )
    val blobAlpha by animateFloatAsState(if (colors.isEmpty()) 0.6f else 1f, tween(800), label = "auraAlpha")

    val t0 = rememberLoopPhase(14_000, animate)
    val t1 = rememberLoopPhase(18_000, animate)
    val t2 = rememberLoopPhase(22_000, animate)

    val phase = remember(seed) { (seed * 0.37f) % 1f }

    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .drawBehind {
                val w = size.width
                val h = size.height
                val radius = max(w, h) * 0.78f
                fun blob(color: Color, t: Float, px: Float, py: Float, ax: Float, ay: Float, strength: Float) {
                    val angle = (2 * PI * (t + px)).toFloat()
                    val center = Offset(
                        w * (0.5f + ax * sin(angle)),
                        h * (py + ay * cos(angle * 0.9f)),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = color.alpha * strength * blobAlpha), Color.Transparent),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }
                blob(c0, t0.value, phase, 0.22f, 0.32f, 0.10f, 0.62f)
                blob(c1, t1.value, phase + 0.33f, 0.62f, 0.38f, 0.12f, 0.50f)
                blob(c2, t2.value, phase + 0.66f, 0.92f, 0.30f, 0.08f, 0.42f)

                // Scrim: keeps text readable towards the bottom.
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Black.copy(alpha = 0.88f),
                    )
                )
                // Film grain.
                drawRect(
                    brush = ShaderBrush(ImageShader(grainBitmap, TileMode.Repeated, TileMode.Repeated)),
                    alpha = 0.07f,
                )
                // Vignette.
                drawRect(
                    Brush.radialGradient(
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.55f),
                        center = Offset(w / 2f, h / 2f),
                        radius = max(w, h) * 0.75f,
                    )
                )
            }
    )
}


// ---------------------------------------------------------------------------------------------
// Motion
// ---------------------------------------------------------------------------------------------

private val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/** Counts from 0 to [target] when [active]; resets when the page is left. */
@Composable
fun CountUpText(
    target: Long,
    active: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    prefix: String = "",
    suffix: String = "",
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(active, target) {
        if (active) {
            delay(250)
            progress.animateTo(1f, tween(1500, easing = EaseOutExpo))
        } else {
            delay(450)
            progress.snapTo(0f)
        }
    }
    val format = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    Text(
        text = prefix + format.format((progress.value * target).toLong()) + suffix,
        style = style.copy(fontFeatureSettings = "tnum"),
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

private const val MARK = "\u0001"

/** A sentence from a string resource with one %1$s, where that number counts up. */
@Composable
fun CountUpSentence(
    res: Int,
    target: Long,
    active: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    val parts = stringResource(res, MARK).split(MARK)
    CountUpText(
        target = target,
        active = active,
        style = style,
        modifier = modifier,
        textAlign = textAlign,
        prefix = parts.getOrElse(0) { "" },
        suffix = parts.getOrElse(1) { "" },
    )
}

/**
 * Staggered entrance: fades and rises into place when the page becomes [active]. Only the
 * graphics layer changes per frame, nothing recomposes.
 */
fun Modifier.rewindEnter(active: Boolean, index: Int): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            delay(120L + index * 80L)
            progress.animateTo(1f, tween(520, easing = EaseOutCubic))
        } else {
            // Wait until the page has left the screen before hiding it again.
            delay(500)
            progress.snapTo(0f)
        }
    }
    val offsetPx = with(LocalDensity.current) { 28.dp.toPx() }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}

/** Slow "breathing" scale, for hero covers. Still while not [active]. */
fun Modifier.breathing(active: Boolean = true): Modifier = composed {
    val phase = rememberLoopPhase(8_000, active)
    graphicsLayer {
        val scale = 1f + 0.035f * (0.5f - 0.5f * cos(2f * PI.toFloat() * phase.value))
        scaleX = scale
        scaleY = scale
    }
}

/** Four bars that dance while [active] (the preview is playing). */
@Composable
fun EqualizerBars(active: Boolean, modifier: Modifier = Modifier, color: Color = Color.White) {
    val phase = rememberLoopPhase(1_000, active)
    val speeds = remember { floatArrayOf(1f, 1.37f, 0.85f, 1.2f) }
    Row(
        modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        speeds.forEachIndexed { i, speed ->
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleY = if (active) {
                            0.25f + 0.75f * (0.5f - 0.5f * cos(2f * PI.toFloat() * (phase.value * speed + i * 0.23f)))
                        } else 0.2f
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    }
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(color)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Images
// ---------------------------------------------------------------------------------------------

/** A cover with a dark placeholder (music note) when there is no url. Always asks for a real size. */
@Composable
fun CoverImage(
    url: String?,
    size: Dp = Dp.Unspecified,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    val context = LocalContext.current
    val px = if (size == Dp.Unspecified) 400 else with(LocalDensity.current) { size.roundToPx() }
    Box(
        modifier
            .then(if (size == Dp.Unspecified) Modifier else Modifier.size(size))
            .clip(shape)
            .background(Color(0xFF1A1A1A)),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank()) {
            Image(
                painter = painterResource(R.drawable.musical_note),
                contentDescription = null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White.copy(alpha = 0.3f)),
                modifier = Modifier.size(if (size == Dp.Unspecified) 40.dp else size * 0.4f),
            )
        } else {
            val request = remember(url, px) {
                ImageRequest.Builder(context)
                    .data(url.thumbnail(px) ?: url)
                    .crossfade(300)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Overlapping tilted covers (up to five), centred. */
@Composable
fun CoverFan(urls: List<String?>, active: Boolean, modifier: Modifier = Modifier, size: Dp = 84.dp) {
    val covers = urls.take(5)
    if (covers.isEmpty()) return
    val count = covers.size
    Box(modifier.height(size + 28.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
        covers.forEachIndexed { i, url ->
            val offsetFromCentre = i - (count - 1) / 2f
            Box(
                Modifier
                    .offset(x = size * 0.62f * offsetFromCentre, y = 6.dp * kotlin.math.abs(offsetFromCentre))
                    .graphicsLayer { rotationZ = offsetFromCentre * 6f }
                    .rewindEnter(active, 3 + i)
                    .shadow(14.dp, RoundedCornerShape(10.dp))
            ) {
                CoverImage(url, size, shape = RoundedCornerShape(10.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Chrome-ish pieces
// ---------------------------------------------------------------------------------------------

@Composable
fun BrandFooter(year: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.app_icon),
            contentDescription = null,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White.copy(alpha = 0.55f)),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.rwx_footer, year).uppercase(Locale.getDefault()),
            style = TextStyle(
                fontFamily = RewindFonts.mono,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                letterSpacing = 1.5.sp,
                color = Color.White.copy(alpha = 0.5f),
            ),
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** Dark translucent panel over the aura. */
fun Modifier.glassCard(corner: Dp = 24.dp): Modifier = this
    .clip(RoundedCornerShape(corner))
    .background(Color.Black.copy(alpha = 0.45f))
    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(corner))

@Composable
fun WhitePill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Int? = null,
) {
    Row(
        modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black),
                modifier = Modifier.size(20.dp),
            )
            Box(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = TextStyle(
                fontFamily = RewindFonts.geist,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = Color.Black,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun GhostPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(52.dp)
            .clip(CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = RewindFonts.geist,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = Color.White,
            ),
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Page frame, insets, actions, capture
// ---------------------------------------------------------------------------------------------

/** Space the story chrome (progress bar + buttons, share pill) takes on top and bottom. */
data class RewindInsets(val top: Dp, val bottom: Dp)

val LocalRewindInsets = staticCompositionLocalOf { RewindInsets(24.dp, 24.dp) }

/** What a page can ask of the player. */
class RewindActions(
    val share: (GraphicsLayer) -> Unit,
    val restart: () -> Unit,
    val playSong: (Song) -> Unit,
)

val LocalRewindActions = compositionLocalOf<RewindActions?> { null }

/**
 * Standard page: aura background, content area between the chrome and the share pill, and the
 * branded footer (so shared screenshots carry the brand).
 */
@Composable
fun SlideFrame(
    year: Int,
    colors: List<Color>,
    seed: Int,
    modifier: Modifier = Modifier,
    showFooter: Boolean = true,
    active: Boolean = true,
    horizontalPadding: Dp = 24.dp,
    backdrop: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val insets = LocalRewindInsets.current
    Box(modifier.fillMaxSize()) {
        RewindAura(colors = colors, seed = seed, animate = active)
        backdrop()
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = insets.top + 56.dp, bottom = insets.bottom + 76.dp),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding),
                content = content,
            )
            if (showFooter) BrandFooter(year, Modifier.padding(top = 10.dp))
        }
    }
}

/**
 * Records what the modifier draws into [layer] so it can be shared as an image. Only turn it on
 * for the page that is on screen: recording costs a second draw of the whole page.
 */
fun Modifier.recordTo(
    layer: GraphicsLayer,
    enabled: Boolean = true,
    matte: Color = Color.Unspecified,
): Modifier =
    if (!enabled) this else if (matte == Color.Unspecified) drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    } else drawWithContent {
        // The matte only goes into the shared image (no transparent corners there);
        // on screen the content sits directly on the slide background.
        layer.record {
            drawRect(matte)
            this@drawWithContent.drawContent()
        }
        drawContent()
    }

/** Turns a recorded layer into a bitmap ready for [it.fast4x.riplay.extensions.visualbitmap.shareImage]. */
suspend fun GraphicsLayer.toShareBitmap(): Bitmap? = try {
    toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

/** Adds a no-ripple clickable (page-level taps). */
fun Modifier.plainClickable(onClick: () -> Unit): Modifier = composed {
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
    )
}

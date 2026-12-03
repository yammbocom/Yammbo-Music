package it.fast4x.riplay.extensions.rewind.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

private const val POSTER_WIDTH = 1080
private const val POSTER_HEIGHT = 1920
private const val SHARE_DIR = "share_images" // declared as a cache-path in xml/file_paths
private const val SHARE_FILE_PREFIX = "rewind_"

/**
 * Builds a 9:16 story poster (1080x1920, the Instagram/WhatsApp story size) from a capture.
 *
 * A full page is first cropped to its content (the header and the share button live outside
 * it, so that band is empty), then fitted on a blurred stretch of itself: the page edges are
 * soft aura gradients, so the stretch continues them and no side bars show. A small card (the
 * outro summary) floats with a margin over a soft glow of its most vivid colour.
 */
fun rewindStoryPoster(src: Bitmap, cropTopPx: Int = 0, cropBottomPx: Int = 0): Bitmap {
    val isPage = src.height.toFloat() / src.width > 1.5f
    val top = if (isPage) cropTopPx.coerceIn(0, src.height / 4) else 0
    val bottom = if (isPage) cropBottomPx.coerceIn(0, src.height / 4) else 0
    val region = android.graphics.Rect(0, top, src.width, src.height - bottom)

    val out = Bitmap.createBitmap(POSTER_WIDTH, POSTER_HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    val full = RectF(0f, 0f, POSTER_WIDTH.toFloat(), POSTER_HEIGHT.toFloat())
    canvas.drawColor(android.graphics.Color.BLACK)

    val cropped = Bitmap.createBitmap(src, region.left, region.top, region.width(), region.height())
    if (isPage) {
        // Blurred stretch of the page: shrink hard, then scale back up in two bilinear steps.
        val tiny = Bitmap.createScaledBitmap(cropped, 18, 32, true)
        val small = Bitmap.createScaledBitmap(tiny, 90, 160, true)
        canvas.drawBitmap(small, null, full, paint)
        tiny.recycle()
        small.recycle()
    } else {
        // A card has sharp details (cover, white text) that turn into blocks when blurred this
        // way, so it gets a clean glow in its most vivid colour instead, like the in-app aura.
        val glow = Palette.from(cropped).generate()
            .let { it.getVibrantColor(it.getDominantColor(android.graphics.Color.DKGRAY)) }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.shader = RadialGradient(
            POSTER_WIDTH * 0.3f, POSTER_HEIGHT * 0.22f, POSTER_HEIGHT * 0.7f,
            intArrayOf(ColorUtils.setAlphaComponent(glow, 150), android.graphics.Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(full, fill)
        fill.shader = RadialGradient(
            POSTER_WIDTH * 0.8f, POSTER_HEIGHT * 0.85f, POSTER_HEIGHT * 0.55f,
            intArrayOf(ColorUtils.setAlphaComponent(glow, 80), android.graphics.Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(full, fill)
    }

    val maxW = if (isPage) POSTER_WIDTH.toFloat() else POSTER_WIDTH * 0.88f
    val maxH = if (isPage) POSTER_HEIGHT.toFloat() else POSTER_HEIGHT * 0.8f
    // A page fills the poster (it is a hair taller than 9:16 after the crop, so only a few rows
    // of its empty top and bottom margins are lost, instead of thin side bars); a card fits.
    val scale = if (isPage) max(maxW / cropped.width, maxH / cropped.height)
    else min(maxW / cropped.width, maxH / cropped.height)
    val w = cropped.width * scale
    val h = cropped.height * scale
    val left = (POSTER_WIDTH - w) / 2f
    val y = (POSTER_HEIGHT - h) / 2f
    canvas.drawBitmap(cropped, null, RectF(left, y, left + w, y + h), paint)
    if (cropped !== src) cropped.recycle()
    return out
}

/** Writes the poster to the shared cache folder, replacing earlier Rewind shares. */
suspend fun writeRewindShareFile(
    context: Context,
    capture: Bitmap,
    cropTopPx: Int = 0,
    cropBottomPx: Int = 0,
): Uri = withContext(Dispatchers.IO) {
    val poster = rewindStoryPoster(capture, cropTopPx, cropBottomPx)
    val dir = File(context.cacheDir, SHARE_DIR).apply { mkdirs() }
    dir.listFiles { file -> file.name.startsWith(SHARE_FILE_PREFIX) }?.forEach { it.delete() }
    val file = File(dir, "$SHARE_FILE_PREFIX${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { poster.compress(Bitmap.CompressFormat.PNG, 100, it) }
    poster.recycle()
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Opens the system share sheet with the image, a caption and a preview thumbnail. */
fun launchRewindShare(context: Context, uri: Uri, caption: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        // ClipData lets the share sheet show the image preview and carries the read grant.
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, chooserTitle))
}

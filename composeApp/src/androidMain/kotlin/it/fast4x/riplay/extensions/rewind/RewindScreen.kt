package it.fast4x.riplay.extensions.rewind

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yambo.music.R
import it.fast4x.riplay.LocalPlayerServiceBinder
import it.fast4x.riplay.data.models.Song
import it.fast4x.riplay.extensions.rewind.data.RewindSlide
import it.fast4x.riplay.extensions.rewind.data.RewindViewModel
import it.fast4x.riplay.extensions.rewind.data.RewindViewModelFactory
import it.fast4x.riplay.extensions.rewind.data.buildRewindSlides
import it.fast4x.riplay.extensions.rewind.data.previewSong
import it.fast4x.riplay.extensions.rewind.slides.AlbumAchievementSlide
import it.fast4x.riplay.extensions.rewind.slides.AnnualListenerSlide
import it.fast4x.riplay.extensions.rewind.slides.ArtistAchievementSlide
import it.fast4x.riplay.extensions.rewind.slides.CountSlide
import it.fast4x.riplay.extensions.rewind.slides.IntermediateSlide
import it.fast4x.riplay.extensions.rewind.slides.IntroSlide
import it.fast4x.riplay.extensions.rewind.slides.OutroSlideComposable
import it.fast4x.riplay.extensions.rewind.slides.PlaylistAchievementSlide
import it.fast4x.riplay.extensions.rewind.slides.SongAchievementSlide
import it.fast4x.riplay.extensions.rewind.slides.TopAlbumsSlide
import it.fast4x.riplay.extensions.rewind.slides.TopArtistsSlide
import it.fast4x.riplay.extensions.rewind.slides.TopPlaylistsSlide
import it.fast4x.riplay.extensions.rewind.slides.TopSongsSlide
import it.fast4x.riplay.extensions.rewind.ui.LocalRewindActions
import it.fast4x.riplay.extensions.rewind.ui.LocalRewindInsets
import it.fast4x.riplay.extensions.rewind.ui.MonoText
import it.fast4x.riplay.extensions.rewind.ui.RewindActions
import it.fast4x.riplay.extensions.rewind.ui.RewindInsets
import it.fast4x.riplay.extensions.rewind.ui.WhitePill
import it.fast4x.riplay.extensions.rewind.ui.recordTo
import it.fast4x.riplay.extensions.rewind.ui.toShareBitmap
import it.fast4x.riplay.extensions.rewind.utils.rewindPauseMedia
import it.fast4x.riplay.extensions.rewind.utils.rewindPlayMedia
import it.fast4x.riplay.extensions.rewind.utils.rewindResumeMedia
import it.fast4x.riplay.extensions.rewind.ui.launchRewindShare
import it.fast4x.riplay.extensions.rewind.ui.writeRewindShareFile
import it.fast4x.riplay.ui.components.themed.LoaderScreen
import it.fast4x.riplay.ui.components.themed.LoadingErrorScreen
import kotlinx.coroutines.delay
import android.os.SystemClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Page turn speed and curve, for taps and the auto-advance alike. */
/**
 * How long a page needs after becoming current before it is fully drawn: the longest entrance
 * (index 14: 120 + 14 * 80 + 520 ms) and the count-up (250 + 1500 ms), plus some margin for covers.
 */
private const val SHARE_SETTLE_MS = 2_000L

private val PageTurn = tween<Float>(durationMillis = 650, easing = FastOutSlowInEasing)

@Composable
private fun RewindSlideContent(slide: RewindSlide, isPageActive: Boolean) {
    when (slide) {
        is RewindSlide.IntroSlide -> IntroSlide(slide, isPageActive)
        is RewindSlide.Intermediate -> IntermediateSlide(slide, isPageActive)
        is RewindSlide.Count -> CountSlide(slide, isPageActive)
        is RewindSlide.TopSongs -> TopSongsSlide(slide, isPageActive)
        is RewindSlide.TopAlbums -> TopAlbumsSlide(slide, isPageActive)
        is RewindSlide.TopArtists -> TopArtistsSlide(slide, isPageActive)
        is RewindSlide.TopPlaylists -> TopPlaylistsSlide(slide, isPageActive)
        is RewindSlide.SongAchievement -> SongAchievementSlide(slide, isPageActive)
        is RewindSlide.AlbumAchievement -> AlbumAchievementSlide(slide, isPageActive)
        is RewindSlide.PlaylistAchievement -> PlaylistAchievementSlide(slide, isPageActive)
        is RewindSlide.ArtistAchievement -> ArtistAchievementSlide(slide, isPageActive)
        is RewindSlide.AnnualListener -> AnnualListenerSlide(slide, isPageActive)
        is RewindSlide.OutroSlide -> OutroSlideComposable(slide, isPageActive)
    }
}

/**
 * The Rewind story player: full screen pages with an Instagram-style progress bar, tap to move,
 * hold to pause, auto-advance, and a share button that captures only the current page.
 */
@Composable
fun RewindScreen(year: Int? = null, onClose: (() -> Unit)? = null) {

    var retry by remember { mutableStateOf(0) }
    var timedOut by remember { mutableStateOf(false) }

    val factory = remember(retry) {
        RewindViewModelFactory(year)
    }
    // A new key on retry gives a fresh view model, which reloads the data
    val viewModel = viewModel(RewindViewModel::class.java, key = "rewind-$retry", factory = factory)

    val state by viewModel.uiState.collectAsState()

    // Never leave the loader spinning forever if the data does not arrive
    LaunchedEffect(retry) {
        timedOut = false
        timedOut = withTimeoutOrNull(20_000) {
            viewModel.uiState.first { !it.isLoading }
        } == null
    }

    val closeAction: () -> Unit = onClose ?: run {
        val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
        ({ dispatcher?.onBackPressed() })
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            !state.isLoading -> {
                val slides = remember(state) { buildRewindSlides(state) }
                RewindPlayer(slides = slides, year = state.year ?: 0, onClose = closeAction)
            }
            timedOut -> LoadingErrorScreen(onRetry = { retry++ })
            else -> LoaderScreen()
        }
    }
}

@Composable
private fun RewindPlayer(slides: List<RewindSlide>, year: Int, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val binder = LocalPlayerServiceBinder.current
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val lastIndex = slides.lastIndex

    var userPaused by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    val running by rememberUpdatedState(!userPaused && !holding && !sharing)
    val progress = remember { mutableFloatStateOf(0f) }

    // The share sheet is another activity: the story stays paused until we are back.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) sharing = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Previews: only pause what Rewind itself started.
    var startedPlayback by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { if (startedPlayback) rewindPauseMedia(binder) }
    }
    val playSong: (Song) -> Unit = { song ->
        rewindPlayMedia(song, binder)
        startedPlayback = true
    }

    // Pause button, long press and the share sheet also silence the preview that Rewind started.
    val audioPaused = userPaused || holding || sharing
    val audioPausedNow by rememberUpdatedState(audioPaused)

    val currentPage = pagerState.currentPage
    // When the current page became active: the share capture waits for its entrance to finish.
    val pageShownAt = remember { mutableLongStateOf(0L) }
    LaunchedEffect(currentPage) { pageShownAt.longValue = SystemClock.uptimeMillis() }
    LaunchedEffect(currentPage) {
        val preview = slides.getOrNull(currentPage)?.previewSong()
        if (preview != null) {
            delay(500)
            while (audioPausedNow) delay(150)
            playSong(preview)
        } else if (startedPlayback) {
            rewindPauseMedia(binder)
            startedPlayback = false
        }
    }
    LaunchedEffect(audioPaused) {
        if (!startedPlayback) return@LaunchedEffect
        if (audioPaused) rewindPauseMedia(binder)
        else rewindResumeMedia(slides.getOrNull(currentPage)?.previewSong(), binder)
    }

    // Auto-advance. Driven by frame times (not by animations), so it keeps working when the
    // system animation scale is 0.
    LaunchedEffect(currentPage) {
        progress.floatValue = 0f
        val duration = slides.getOrNull(currentPage)?.durationMs ?: 0L
        if (duration <= 0L) return@LaunchedEffect
        var elapsed = 0L
        var last = androidx.compose.runtime.withFrameNanos { it }
        while (elapsed < duration) {
            val now = androidx.compose.runtime.withFrameNanos { it }
            val dt = (now - last) / 1_000_000L
            last = now
            if (running && !pagerState.isScrollInProgress) elapsed += dt
            progress.floatValue = (elapsed.toFloat() / duration).coerceIn(0f, 1f)
        }
        // Launched outside this effect: halfway through the scroll currentPage already changes,
        // which restarts the effect, and an animation started here would be cancelled mid-way
        // (the page then stayed half on screen).
        if (currentPage < lastIndex) scope.launch { pagerState.animateScrollToPage(currentPage + 1, animationSpec = PageTurn) }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val insets = RewindInsets(top = maxOf(statusTop, 12.dp), bottom = maxOf(navBottom, 8.dp))

    val density = LocalDensity.current
    val layers = slides.map { rememberGraphicsLayer() }

    val actions = remember(layers) {
        RewindActions(
            share = share@{ layer ->
                if (sharing) return@share
                sharing = true
                scope.launch {
                    var launched = false
                    try {
                        // Tapped right after the page appeared: let the counters reach their
                        // final value and the covers fade in, so the image matches the app.
                        while (pagerState.isScrollInProgress) delay(50)
                        val shownFor = SystemClock.uptimeMillis() - pageShownAt.longValue
                        if (shownFor < SHARE_SETTLE_MS) delay(SHARE_SETTLE_MS - shownFor)
                        val bitmap = layer.toShareBitmap()
                        if (bitmap != null) {
                            // Drop the empty bands under the header and above the share button.
                            val uri = writeRewindShareFile(
                                context = context,
                                capture = bitmap,
                                cropTopPx = with(density) { (insets.top + 28.dp).roundToPx() },
                                cropBottomPx = with(density) { (insets.bottom + 48.dp).roundToPx() },
                            )
                            launchRewindShare(
                                context = context,
                                uri = uri,
                                caption = context.getString(R.string.rwx_share_caption, year),
                                chooserTitle = context.getString(R.string.rwx_share_chooser),
                            )
                            launched = true
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Disk full, no app to share to...: stay on the story instead of crashing.
                        e.printStackTrace()
                    } finally {
                        // When the chooser opened, ON_RESUME clears the flag on the way back.
                        if (!launched) sharing = false
                    }
                }
            },
            restart = { scope.launch { pagerState.animateScrollToPage(0) } },
            playSong = playSong,
        )
    }

    CompositionLocalProvider(
        LocalRewindInsets provides insets,
        LocalRewindActions provides actions,
    ) {
        Box(Modifier.fillMaxSize()) {

            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(slides.size) {
                        detectTapGestures(
                            onPress = {
                                holding = true
                                try { tryAwaitRelease() } finally { holding = false }
                            },
                            onTap = { offset ->
                                // Mid-turn, count from where the turn is going, not from the
                                // page that is already half gone (that skipped a page).
                                val from = if (pagerState.isScrollInProgress) pagerState.targetPage
                                else pagerState.currentPage
                                val target = if (offset.x < size.width * 0.3f) from - 1 else from + 1
                                if (target in 0..lastIndex) {
                                    scope.launch { pagerState.animateScrollToPage(target, animationSpec = PageTurn) }
                                }
                            },
                        )
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize(),
                ) { pageIndex ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Story cube: each page turns around its shared edge with the next.
                                val position = pageIndex - pagerState.currentPage - pagerState.currentPageOffsetFraction
                                if (position > -1f && position < 1f) {
                                    cameraDistance = 12f * this.density
                                    transformOrigin = TransformOrigin(if (position < 0f) 1f else 0f, 0.5f)
                                    rotationY = 90f * position
                                }
                            }
                            .drawWithContent {
                                drawContent()
                                // The face turning away darkens, like a real cube side.
                                val position = pageIndex - pagerState.currentPage - pagerState.currentPageOffsetFraction
                                val shade = kotlin.math.abs(position).coerceIn(0f, 1f) * 0.6f
                                if (shade > 0.01f) drawRect(Color.Black.copy(alpha = shade))
                            }
                            .recordTo(layers[pageIndex], enabled = pagerState.currentPage == pageIndex)
                    ) {
                        RewindSlideContent(
                            slide = slides[pageIndex],
                            isPageActive = pagerState.currentPage == pageIndex,
                        )
                    }
                }
            }

            // Top chrome: progress segments, brand, pause and close.
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)))
                    .padding(top = insets.top, start = 12.dp, end = 12.dp, bottom = 12.dp)
            ) {
                ProgressSegments(
                    count = slides.size,
                    current = currentPage,
                    currentAutoAdvances = (slides.getOrNull(currentPage)?.durationMs ?: 0L) > 0L,
                    fraction = { progress.floatValue },
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.app_icon),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(20.dp),
                        )
                        MonoText(
                            text = "${stringResource(R.string.rwx_rewind)} $year",
                            modifier = Modifier.padding(start = 8.dp),
                            alpha = 0.9f,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChromeButton(
                            icon = if (userPaused) R.drawable.play else R.drawable.pause,
                            description = stringResource(if (userPaused) R.string.rwx_resume else R.string.rwx_pause),
                            onClick = { userPaused = !userPaused },
                        )
                        ChromeButton(
                            icon = R.drawable.close,
                            description = stringResource(R.string.rwx_close),
                            onClick = onClose,
                        )
                    }
                }
            }

            // Share only the current page (the chrome is not part of the recorded layer).
            if (currentPage != lastIndex) {
                WhitePill(
                    text = stringResource(R.string.rwx_share),
                    icon = R.drawable.share_social,
                    onClick = { actions.share(layers[currentPage]) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = insets.bottom + 8.dp)
                        // Dimmed while the capture waits for the page to finish its entrance.
                        .graphicsLayer { alpha = if (sharing) 0.55f else 1f },
                )
            }
        }
    }
}

@Composable
private fun ProgressSegments(
    count: Int,
    current: Int,
    currentAutoAdvances: Boolean,
    fraction: () -> Float,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.3f))
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            scaleX = when {
                                index < current -> 1f
                                index == current -> if (currentAutoAdvances) fraction() else 1f
                                else -> 0f
                            }
                        }
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
private fun ChromeButton(icon: Int, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = description,
            colorFilter = ColorFilter.tint(Color.White),
            modifier = Modifier.size(22.dp),
        )
    }
}

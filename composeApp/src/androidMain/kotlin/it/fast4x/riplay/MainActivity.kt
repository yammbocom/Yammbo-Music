package it.fast4x.riplay

import com.yambo.music.BuildConfig
import com.yambo.music.R
import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import it.fast4x.riplay.extensions.ads.PremiumGuard
import it.fast4x.riplay.extensions.ads.promo.YamboPromoManager
import it.fast4x.riplay.extensions.ads.promo.YamboPromoPopup
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.kieronquinn.monetcompat.app.MonetCompatActivity
import com.kieronquinn.monetcompat.core.MonetActivityAccessException
import com.kieronquinn.monetcompat.core.MonetCompat
import com.kieronquinn.monetcompat.interfaces.MonetColorsChangedListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.valentinilk.shimmer.LocalShimmerTheme
import com.valentinilk.shimmer.defaultShimmerTheme
import it.fast4x.environment.Environment
import it.fast4x.environment.models.bodies.BrowseBody
import it.fast4x.environment.models.bodies.SearchBody
import it.fast4x.environment.requests.playlistPage
import it.fast4x.environment.requests.searchPage
import it.fast4x.environment.requests.song
import it.fast4x.environment.utils.from
import it.fast4x.environment.utils.EnvironmentLocale
import it.fast4x.environment.utils.LocalePreferenceItem
import it.fast4x.environment.utils.LocalePreferences
import it.fast4x.environment.utils.ProxyPreferenceItem
import it.fast4x.environment.utils.ProxyPreferences
import it.fast4x.riplay.data.Database
import it.fast4x.riplay.enums.AnimatedGradient
import it.fast4x.riplay.enums.ColorPaletteMode
import it.fast4x.riplay.enums.ColorPaletteName
import it.fast4x.riplay.enums.DnsOverHttpsType
import it.fast4x.riplay.enums.FontType
import it.fast4x.riplay.enums.HomeScreenTabs
import it.fast4x.riplay.enums.Languages
import it.fast4x.riplay.enums.NavRoutes
import it.fast4x.riplay.enums.PipModule
import it.fast4x.riplay.enums.PlayerBackgroundColors
import it.fast4x.riplay.enums.PopupType
import it.fast4x.riplay.enums.ThumbnailRoundness
import it.fast4x.riplay.extensions.nsd.discoverNsdServices
import it.fast4x.riplay.extensions.pip.PipModuleContainer
import it.fast4x.riplay.extensions.pip.PipModuleCover
import it.fast4x.riplay.extensions.pip.isInPip
import it.fast4x.riplay.extensions.pip.maybeEnterPip
import it.fast4x.riplay.extensions.pip.maybeExitPip
import it.fast4x.riplay.extensions.preferences.UiTypeKey
import it.fast4x.riplay.extensions.preferences.animatedGradientKey
import it.fast4x.riplay.extensions.preferences.appIsRunningKey
import it.fast4x.riplay.extensions.preferences.applyFontPaddingKey
import it.fast4x.riplay.extensions.preferences.backgroundProgressKey
import it.fast4x.riplay.extensions.preferences.colorPaletteModeKey
import it.fast4x.riplay.extensions.preferences.colorPaletteNameKey
import it.fast4x.riplay.extensions.preferences.customDnsOverHttpsServerKey
import it.fast4x.riplay.extensions.preferences.disableClosingPlayerSwipingDownKey
import it.fast4x.riplay.extensions.preferences.disablePlayerHorizontalSwipeKey
import it.fast4x.riplay.extensions.preferences.fontTypeKey
import it.fast4x.riplay.extensions.preferences.getEnum
import it.fast4x.riplay.extensions.preferences.isEnabledFullscreenKey
import it.fast4x.riplay.extensions.preferences.isKeepScreenOnEnabledKey
import it.fast4x.riplay.extensions.preferences.isProxyEnabledKey
import it.fast4x.riplay.extensions.preferences.languageAppKey
import it.fast4x.riplay.extensions.preferences.contentCountryKey
import it.fast4x.riplay.extensions.preferences.loadedDataKey
import it.fast4x.riplay.extensions.preferences.miniPlayerTypeKey
import it.fast4x.riplay.extensions.preferences.keepPlayerMinimizedKey
import it.fast4x.riplay.utils.keepPlayerSheetOnNextTransition
import it.fast4x.riplay.utils.isPersonalMix
import it.fast4x.riplay.utils.openPlaylistOrMix
import it.fast4x.riplay.extensions.preferences.expandedplayerKey
import it.fast4x.riplay.extensions.preferences.showButtonPlayerVideoKey
import it.fast4x.riplay.extensions.preferences.preloadNextSongKey
import it.fast4x.riplay.extensions.preferences.preloadOnMobileDataKey
import it.fast4x.riplay.extensions.preferences.playLocalCopyKey
import it.fast4x.riplay.extensions.preferences.autoDownloadFavoritesKey
import it.fast4x.riplay.extensions.preferences.castShowVideoKey
import it.fast4x.riplay.extensions.customtabs.YammboCustomTabs
import it.fast4x.riplay.extensions.yammboapi.AppEvents
import it.fast4x.riplay.extensions.yammboapi.WebListLink
import it.fast4x.riplay.extensions.yammboapi.YammboApiService
import it.fast4x.riplay.extensions.yammboapi.YammboBackend
import it.fast4x.riplay.utils.isConnectionMetered
import it.fast4x.riplay.utils.UpdateDownloader
import androidx.lifecycle.repeatOnLifecycle
import it.fast4x.riplay.extensions.preferences.navigationBarPositionKey
import it.fast4x.riplay.extensions.preferences.navigationBarTypeKey
import it.fast4x.riplay.extensions.preferences.parentalControlEnabledKey
import it.fast4x.riplay.extensions.preferences.pipModuleKey
import it.fast4x.riplay.extensions.preferences.playerBackgroundColorsKey
import it.fast4x.riplay.extensions.preferences.preferences
import it.fast4x.riplay.extensions.preferences.proxyHostnameKey
import it.fast4x.riplay.extensions.preferences.proxyModeKey
import it.fast4x.riplay.extensions.preferences.proxyPortKey
import it.fast4x.riplay.extensions.preferences.rememberPreference
import it.fast4x.riplay.extensions.preferences.rememberObservedPreference
import it.fast4x.riplay.extensions.preferences.restartActivityKey
import it.fast4x.riplay.extensions.preferences.shakeEventEnabledKey
import it.fast4x.riplay.extensions.preferences.showSearchTabKey
import it.fast4x.riplay.extensions.preferences.showTotalTimeQueueKey
import it.fast4x.riplay.extensions.preferences.thumbnailRoundnessKey
import it.fast4x.riplay.extensions.preferences.transitionEffectKey
import it.fast4x.riplay.extensions.preferences.useSystemFontKey
import it.fast4x.riplay.extensions.preferences.ytCookieKey
import it.fast4x.riplay.extensions.preferences.ytDataSyncIdKey
import it.fast4x.riplay.extensions.preferences.ytVisitorDataKey
import it.fast4x.riplay.extensions.rescuecenter.RescueScreen
import it.fast4x.riplay.data.models.Queues
import it.fast4x.riplay.data.models.defaultQueue
import it.fast4x.riplay.extensions.audiotag.AudioTagViewModel
import it.fast4x.riplay.extensions.preferences.closebackgroundPlayerKey
import it.fast4x.riplay.extensions.preferences.showAutostartPermissionDialogKey
import it.fast4x.riplay.utils.importYTMPrivatePlaylists
import it.fast4x.riplay.utils.importYTMSubscribedChannels
import it.fast4x.riplay.utils.importYTMLikedAlbums
import it.fast4x.riplay.ui.screens.settings.isYtSyncEnabled
import kotlinx.coroutines.delay
import it.fast4x.riplay.extensions.cast.CastManager
import it.fast4x.riplay.navigation.AppNavigation
import it.fast4x.riplay.service.PlayerService
import it.fast4x.riplay.utils.usesLocalPlayer
import it.fast4x.riplay.ui.components.BottomSheet
import it.fast4x.riplay.ui.components.NoirBottomChrome
import it.fast4x.riplay.ui.components.BottomSheetState
import it.fast4x.riplay.ui.components.CustomModalBottomSheet
import it.fast4x.riplay.ui.components.EmphasizedEasing
import it.fast4x.riplay.ui.components.LocalGlobalSheetState
import it.fast4x.riplay.ui.components.SheetDragHandle
import it.fast4x.riplay.ui.components.SheetShape
import it.fast4x.riplay.utils.colorPalette
import it.fast4x.riplay.ui.components.rememberBottomSheetState
import it.fast4x.riplay.ui.components.themed.ConfirmationDialog
import it.fast4x.riplay.ui.components.themed.SpotifyImportHost
import it.fast4x.riplay.utils.spotify.SpotifyImport
import it.fast4x.riplay.utils.spotify.SpotifyTrack
import it.fast4x.riplay.ui.components.themed.CrossfadeContainer
import it.fast4x.riplay.ui.components.themed.BoxWithMessages
import it.fast4x.riplay.ui.components.themed.SmartMessage
import it.fast4x.riplay.ui.screens.player.local.LocalMiniPlayer
import it.fast4x.riplay.ui.screens.player.local.LocalPlayer
import it.fast4x.riplay.ui.screens.player.local.rememberLocalPlayerSheetState
import it.fast4x.riplay.ui.screens.player.online.OnlineMiniPlayer
import it.fast4x.riplay.ui.screens.player.online.OnlinePlayer
import it.fast4x.riplay.ui.screens.player.online.components.core.OnlinePlayerView
import it.fast4x.riplay.ui.screens.settings.isYtLoggedIn
import it.fast4x.riplay.ui.styling.Appearance
import it.fast4x.riplay.ui.styling.Dimensions
import it.fast4x.riplay.ui.styling.LocalAppearance
import it.fast4x.riplay.ui.styling.colorPaletteOf
import it.fast4x.riplay.ui.styling.typographyOf
import it.fast4x.riplay.utils.asMediaItem
import it.fast4x.riplay.utils.globalContext
import it.fast4x.riplay.utils.forcePlay
import it.fast4x.riplay.utils.getDnsOverHttpsType
import it.fast4x.riplay.utils.getKeepPlayerMinimized
import it.fast4x.riplay.utils.getSystemlanguage
import it.fast4x.riplay.utils.isAtLeastAndroid13
import it.fast4x.riplay.utils.isAtLeastAndroid6
import it.fast4x.riplay.utils.isAtLeastAndroid8
import it.fast4x.riplay.utils.isEnabledFullscreen
import it.fast4x.riplay.utils.isPipModeAutoEnabled
import it.fast4x.riplay.utils.isValidHttpUrl
import it.fast4x.riplay.utils.isValidIP
import it.fast4x.riplay.utils.playNext
import it.fast4x.riplay.utils.resize
import it.fast4x.riplay.utils.setDefaultPalette
import it.fast4x.riplay.commonutils.thumbnail
import it.fast4x.riplay.extensions.databasebackup.BackupViewModel
import it.fast4x.riplay.extensions.databasebackup.DatabaseBackupManager
import it.fast4x.riplay.extensions.htmlreader.shazamSongInfoExtractor
import it.fast4x.riplay.extensions.ondevice.OnDeviceViewModel
import it.fast4x.riplay.extensions.preferences.resumeOrPausePlaybackWhenDeviceKey
import it.fast4x.riplay.extensions.storagewarning.StorageWarningChecker
import it.fast4x.riplay.extensions.preferences.resumeOrPausePlaybackWhenDeviceBtKey
import it.fast4x.riplay.extensions.preferences.showSnowfallEffectKey
import it.fast4x.riplay.extensions.ritune.toRiTuneDevice
import it.fast4x.riplay.service.experimental.AppSharedScope
import it.fast4x.riplay.service.experimental.GlobalQueueViewModel
import it.fast4x.riplay.ui.components.Snowfall
import it.fast4x.riplay.utils.GlobalSharedData.riTuneDevices
import it.fast4x.riplay.utils.WebViewInfo
import it.fast4x.riplay.utils.getWebViewInfo
import it.fast4x.riplay.utils.isAtLeastAndroid12
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.net.Proxy
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Objects
import kotlin.math.sqrt


@UnstableApi
class MainActivity :
    MonetCompatActivity()
{
    //lateinit var internetConnectivityObserver: InternetConnectivityObserver

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service is PlayerService.Binder) {
                this@MainActivity.binder = service
                service.cancelSleepTimer() // cancel sleep timer when service is connected, before app was closed

            }


        }

        override fun onServiceDisconnected(name: ComponentName?) {
            binder = null
        }

    }

    private var binder by mutableStateOf<PlayerService.Binder?>(null)
    private var intentUriData by mutableStateOf<Uri?>(null)
    private var pendingTvLinkCode by mutableStateOf<String?>(null)
    private var pendingWebList by mutableStateOf<WebListLink?>(null)

    lateinit var authManager: it.fast4x.riplay.extensions.yammboapi.YammboAuthManager
        private set

    private var sensorManager: SensorManager? = null
    private var acceleration = 0f
    private var currentAcceleration = 0f
    private var lastAcceleration = 0f
    private var shakeCounter = 0


    private val pipState: MutableState<Boolean> = mutableStateOf(false)

    var cookie: MutableState<String> =
        mutableStateOf("")
    var visitorData: MutableState<String> =
        mutableStateOf("")

    //var riTuneDevices: MutableState<List<NsdServiceInfo>> = mutableStateOf(emptyList())

    //var onlinePlayerPlayingState by mutableStateOf(false)
    var localPlayerPlayingState: MutableState<Boolean> = mutableStateOf(false)

    var selectedQueue: MutableState<Queues> = mutableStateOf(defaultQueue())

    private var onlinePlayerView: YouTubePlayerView? = null

    private var isclosebackgroundPlayerEnabled = false

    private var showAutostartPermissionDialog = false


    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            Timber.d("MainActivity all permissions are granted.")
            // After standard permissions check autostart permission
            checkAndRequestAutostartPermission()
        } else {
            Timber.w("MainActivity Some permissions are not granted.")
            permissions.entries.forEach { (permission, isGranted) ->
                if (!isGranted) {
                    Timber.w("MainActivity Permission Not GRANTED: $permission")
                }
            }
        }
    }

    private val audioTaggerViewModel: AudioTagViewModel by viewModels {
        AudioTagViewModel()
    }

    private val backupManagerViewModel: BackupViewModel by viewModels {
        BackupViewModel(DatabaseBackupManager(this, Database), this)
    }

//    private val globalQueueViewModel: GlobalQueueViewModel by lazy {
//        ViewModelProvider(AppSharedScope)[GlobalQueueViewModel::class.java]
//    }



    private val onDeviceViewModel: OnDeviceViewModel by viewModels {
        OnDeviceViewModel(application)
    }

    private fun checkAndRequestStandardPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (isAtLeastAndroid13) {
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            permissionsToRequest.add(Manifest.permission.READ_MEDIA_AUDIO)
            //In the future for local video
            //permissionsToRequest.add(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        if (isAtLeastAndroid12 && preferences.getBoolean(
                resumeOrPausePlaybackWhenDeviceBtKey,
                preferences.getBoolean(resumeOrPausePlaybackWhenDeviceKey, true)
            )
        )
            permissionsToRequest.add(Manifest.permission.BLUETOOTH_CONNECT)


        val permissionsNotGranted = permissionsToRequest.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsNotGranted.isNotEmpty()) {
            permissionLauncher.launch(permissionsNotGranted.toTypedArray())
        } else {
            Timber.d("MainActivity Standard permissions already granted.")
            if (showAutostartPermissionDialog)
                checkAndRequestAutostartPermission()
        }
    }

    private fun checkAndRequestAutostartPermission() {
        val manufacturer = Build.MANUFACTURER.lowercase()

        // Only prompt when this device actually has a dedicated autostart manager
        // screen we can open. On Samsung/Asus/stock there is none — the intent would
        // just land on the generic app-info page, which has no autostart toggle.
        val autostartIntent = buildAutostartIntent()
        if (autostartIntent != null && autostartIntent.resolveActivity(packageManager) != null) {
            Timber.d("MainActivity Found vendor with real autostart screen: $manufacturer")
            showAutostartDialog()
        } else {
            Timber.d("MainActivity No dedicated autostart screen for $manufacturer; skipping dialog.")
        }
    }

    // Returns the OEM-specific autostart manager intent, or null for vendors without one.
    private fun buildAutostartIntent(): Intent? {
        return when (Build.MANUFACTURER.lowercase()) {
            "xiaomi" -> Intent().apply {
                component = ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
            }
            "huawei" -> Intent().apply {
                component = ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity")
            }
            "oppo" -> Intent().apply {
                component = ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")
            }
            "vivo" -> Intent().apply {
                component = ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")
            }
            "oneplus" -> Intent().apply {
                component = ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity")
            }
            else -> null
        }
    }

    private fun showAutostartDialog() {
        AlertDialog.Builder(this)
            .setTitle(resources.getString(R.string.enable_autostart))
            .setMessage(getString(R.string.to_ensure_that_the_app_is_working_properly_in_the_background_e_g_for_notifications_or_music_playback_you_must_enable_autostart_do_you_want_to_open_the_settings_to_activate_it))
            .setPositiveButton(getString(R.string.open_settings_now)) { _, _ ->
                openAutostartSettings()
            }
            .setNegativeButton(getString(R.string.later), null)
            .setCancelable(false)
            .show()
    }

    private fun openAutostartSettings() {
        val intent = buildAutostartIntent()
        try {
            if (intent != null && intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
                SmartMessage(getString(R.string.autostart_search_hint), context = this)
                return
            }
        } catch (e: Exception) {
            Timber.e("MainActivity Unable to open autostart settings. $e")
        }
        // Fallback: open the generic app settings page.
        val fallbackIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(fallbackIntent)
        SmartMessage(getString(R.string.autostart_fallback_hint), context = this)
    }

    override fun onStart() {
        super.onStart()

        val intent = Intent(this, PlayerService::class.java)

        try {
            if (isAtLeastAndroid8)
                startForegroundService(intent)
            else
                startService(intent)
        } catch (e: Exception) {
            Timber.e("MainActivity onStart startService PlayerService Exception: $e")
        }

        bindService(intent, serviceConnection, BIND_AUTO_CREATE)

    }

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    @ExperimentalMaterialApi
    @ExperimentalTextApi
    @UnstableApi
    @ExperimentalComposeUiApi
    @ExperimentalPermissionsApi
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // "Hey Google, play X on Yammbo Music" (MEDIA_PLAY_FROM_SEARCH). Not on a recreation:
        // after process death the original voice intent comes back and would replace the queue.
        if (savedInstanceState == null) it.fast4x.riplay.service.VoiceSearchIntent.handle(this, intent)

        authManager = it.fast4x.riplay.extensions.yammboapi.YammboAuthManager(this)

        // One-shot migration: force keepPlayerMinimized=true for upgraders.
        // Previous versions had inconsistent defaults that left the pref at false.
        runCatching {
            val migrationKey = "keepPlayerMinimized_default_migration_v084"
            if (!preferences.getBoolean(migrationKey, false)) {
                preferences.edit()
                    .putBoolean(keepPlayerMinimizedKey, true)
                    .putBoolean(migrationKey, true)
                    .apply()
            }
        }

        // One-shot migration (0.7.147): compact player and the video button become the
        // defaults for everyone, including upgraders who had the old values stored.
        runCatching {
            val migrationKey = "player_layout_default_migration_v147"
            if (!preferences.getBoolean(migrationKey, false)) {
                preferences.edit()
                    .putBoolean(expandedplayerKey, false)
                    .putBoolean(showButtonPlayerVideoKey, true)
                    .putBoolean(migrationKey, true)
                    .apply()
            }
        }

        // One-shot migration (0.7.158, Yammbo Noir redesign): dark theme and Geist become the
        // defaults for everyone. Only an explicit Light choice and Poppins are kept.
        runCatching {
            val migrationKey = "noir_theme_migration_v158"
            if (!preferences.getBoolean(migrationKey, false)) {
                val editor = preferences.edit()
                if (preferences.getEnum(colorPaletteModeKey, ColorPaletteMode.System) != ColorPaletteMode.Light)
                    editor.putString(colorPaletteModeKey, ColorPaletteMode.Dark.name)
                if (preferences.getEnum(fontTypeKey, FontType.Rubik) != FontType.Poppins)
                    editor.putString(fontTypeKey, FontType.Geist.name)
                editor.putBoolean(migrationKey, true).apply()
            }
        }

        // One-shot migration (0.7.158): the Noir player is built on the default player styles,
        // so everyone is moved back onto them once. They can still pick other styles afterwards.
        runCatching {
            val migrationKey = "noir_player_migration_v158"
            if (!preferences.getBoolean(migrationKey, false)) {
                preferences.edit()
                    .putString(it.fast4x.riplay.extensions.preferences.playerTypeKey, it.fast4x.riplay.enums.PlayerType.Modern.name)
                    .putString(it.fast4x.riplay.extensions.preferences.playerTimelineTypeKey, it.fast4x.riplay.enums.PlayerTimelineType.Default.name)
                    .putString(it.fast4x.riplay.extensions.preferences.playerControlsTypeKey, it.fast4x.riplay.enums.PlayerControlsType.Essential.name)
                    .putString(it.fast4x.riplay.extensions.preferences.playerInfoTypeKey, it.fast4x.riplay.enums.PlayerInfoType.Essential.name)
                    .putString(it.fast4x.riplay.extensions.preferences.playerPlayButtonTypeKey, it.fast4x.riplay.enums.PlayerPlayButtonType.Disabled.name)
                    .putString(it.fast4x.riplay.extensions.preferences.playerBackgroundColorsKey, it.fast4x.riplay.enums.PlayerBackgroundColors.CoverColorGradient.name)
                    .putString(it.fast4x.riplay.extensions.preferences.lyricsAlignmentKey, it.fast4x.riplay.enums.LyricsAlignment.Left.name)
                    .putBoolean(it.fast4x.riplay.extensions.preferences.showthumbnailKey, true)
                    .putBoolean(it.fast4x.riplay.extensions.preferences.expandedplayerKey, false)
                    .putBoolean(it.fast4x.riplay.extensions.preferences.showTotalTimeQueueKey, false)
                    .putBoolean(it.fast4x.riplay.extensions.preferences.showTopActionsBarKey, true)
                    .putBoolean(it.fast4x.riplay.extensions.preferences.showPlayerActionsBarKey, true)
                    .putBoolean(migrationKey, true)
                    .apply()
            }
        }

        // Once a day, which of the data-related settings this person runs with, for the stats
        // page (how many use the data saver, preload on mobile data, automatic downloads).
        runCatching {
            val today = java.time.LocalDate.now().toString()
            val sentKey = "settings_snapshot_day"
            if (preferences.getString(sentKey, null) != today) {
                fun on(key: String, default: Boolean) = if (preferences.getBoolean(key, default)) 1 else 0
                val detail = listOf(
                    "preload=${on(preloadNextSongKey, true)}",
                    "preload_mobile=${on(preloadOnMobileDataKey, false)}",
                    "local_copy=${on(playLocalCopyKey, true)}",
                    "auto_download=${on(autoDownloadFavoritesKey, false)}",
                    "video_button=${on(showButtonPlayerVideoKey, true)}",
                    "cast_video=${on(castShowVideoKey, false)}",
                    "metered=${if (isConnectionMetered()) 1 else 0}",
                ).joinToString(",")
                AppEvents.log(AppEvents.SETTINGS, detail = detail)
                preferences.edit().putString(sentKey, today).apply()
            }
        }

        // A finished update download opens the installer from here, while the app is on screen:
        // straight away if it is, or as soon as the user comes back to it.
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
                UpdateDownloader.state.collect { state ->
                    if (state is UpdateDownloader.State.Ready) {
                        // Do not restart the app under the user's music: with something playing
                        // the install waits for the dialog button or a later resume.
                        val playing = binder?.player?.isPlaying == true ||
                            binder?.onlinePlayerState?.value == PlayerConstants.PlayerState.PLAYING
                        UpdateDownloader.installIfReady(this@MainActivity, isPlaying = playing)
                    }
                }
            }
        }

        // An update that went through leaves its APK behind: clear it on the first start after.
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            UpdateDownloader.cleanupIfInstalled(applicationContext)
        }

        // Force-enable Android Auto support (PlayerMediaBrowserService) on every launch.
        // The user explicitly wants Android Auto active by default.
        runCatching {
            val component = android.content.ComponentName(
                this,
                it.fast4x.riplay.service.PlayerMediaBrowserService::class.java
            )
            packageManager.setComponentEnabledSetting(
                component,
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                android.content.pm.PackageManager.DONT_KILL_APP
            )
        }

        // The favorites auto-download reminder lives in WorkManager, which survives updates and
        // data restores out of step with the preference; line them up on every launch.
        it.fast4x.riplay.extensions.scheduled.syncAutoDownloadFavoritesSchedule(applicationContext)

//        if (BuildConfig.DEBUG) {
//            StrictMode.setThreadPolicy(
//                StrictMode.ThreadPolicy.Builder()
//                    .detectAll()
//                    .build()
//            )
//            StrictMode.setVmPolicy(
//                StrictMode.VmPolicy.Builder()
//                    .detectAll()
//                    .build()
//            )
//        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                scrim = Color.Transparent.toArgb(),
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = Color.Transparent.toArgb(),
                darkScrim = Color.Transparent.toArgb()
            )
        )

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        enableFullscreenMode()

        startApp()

        if (preferences.getBoolean(shakeEventEnabledKey, false)) {
            sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
            Objects.requireNonNull(sensorManager)
                ?.registerListener(
                    sensorListener,
                    sensorManager
                        ?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
                    SensorManager.SENSOR_DELAY_NORMAL
                )
        }

        checkIfAppIsRunningInBackground()

        // Wake the Cast framework early so an existing session is picked up on launch
        runCatching { CastManager.initialize(this) }

        // Pull the YouTube Music library once per launch. These imports used to run only when
        // the matching tab was opened, and only with a second hidden switch on, so a freshly
        // connected account looked empty everywhere.
        lifecycleScope.launch(Dispatchers.IO) {
            if (!isYtSyncEnabled()) return@launch
            // The YouTube cookie is handed to Environment from inside the Compose tree, which
            // runs after onCreate. Importing before that would send the requests logged out and
            // come back empty, which downstream reads as "the account has nothing".
            var waited = 0
            while (Environment.cookie.isNullOrBlank() && waited < 15_000) {
                delay(500)
                waited += 500
            }
            if (Environment.cookie.isNullOrBlank()) {
                Timber.w("MainActivity: no YouTube session yet, skipping library import")
                return@launch
            }
            runCatching { importYTMPrivatePlaylists() }
                .onFailure { Timber.e("MainActivity: YTM playlists import failed: ${it.message}") }
            runCatching { importYTMSubscribedChannels() }
                .onFailure { Timber.e("MainActivity: YTM artists import failed: ${it.message}") }
            runCatching { importYTMLikedAlbums() }
                .onFailure { Timber.e("MainActivity: YTM albums import failed: ${it.message}") }
        }

        // todo ritune in the future add a try catch
        //registerNsdService()
//        discoverNsdServices(
//            onServiceFound = {
//                //riTuneDevices.value = it
//                riTuneDevices = it.map { it.toRiTuneDevice() }.toMutableStateList()
//            }
//        )

        isclosebackgroundPlayerEnabled = preferences.getBoolean(closebackgroundPlayerKey, false)

        showAutostartPermissionDialog = preferences.getBoolean(showAutostartPermissionDialogKey, true)

        checkAndRequestStandardPermissions()

    }


    private fun enableFullscreenMode() {

        // Prepare the Activity to go in immersive mode
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Old method to hide status bar
        // requestWindowFeature(Window.FEATURE_NO_TITLE)
        // this.window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)

        // New method to hide system bars
        val windowInsetsController =
            WindowCompat.getInsetsController(window, window.decorView)
        if (isEnabledFullscreen()) {
            // Configure the behavior of the hidden system bars.
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
//          windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
//          windowInsetsController.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
        }

        //Other method
//        if (Build.VERSION.SDK_INT < 16) {
//            window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
//                WindowManager.LayoutParams.FLAG_FULLSCREEN)
//        }
//        if (Build.VERSION.SDK_INT > 15) {
//            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN
//            actionBar?.hide()
//        }

    }

    private fun checkIfAppIsRunningInBackground() {
        val runningAppProcessInfo = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(runningAppProcessInfo)
        appRunningInBackground =
            runningAppProcessInfo.importance != ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND

    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        pipState.value = isInPictureInPictureMode

        // todo improve pip
//        if (isAtLeastAndroid8 && isInPictureInPictureMode)
//            setPictureInPictureParams(
//                PictureInPictureParams.Builder()
//                    .setActions(mutableListOf<RemoteAction?>(null))
//                    //.setAutoEnterEnabled(true)
//                    .build()
//            )

        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)

    }

    override fun onLowMemory() {
        super.onLowMemory()
        Timber.d("MainActivity.onLowMemory")
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level == TRIM_MEMORY_UI_HIDDEN) {
            Timber.d("MainActivity.onTrimMemory TRIM_MEMORY_UI_HIDDEN")
        }
        if (level == TRIM_MEMORY_RUNNING_LOW) {
            Timber.d("MainActivity.onTrimMemory TRIM_MEMORY_RUNNING_LOW")
        }
        if (level == TRIM_MEMORY_RUNNING_CRITICAL) {
            Timber.d("MainActivity.onTrimMemory TRIM_MEMORY_RUNNING_CRITICAL")
        }
        if (level == TRIM_MEMORY_BACKGROUND) {
            Timber.d("MainActivity.onTrimMemory TRIM_MEMORY_BACKGROUND")
        }
        if (level == TRIM_MEMORY_COMPLETE) {
            Timber.d("MainActivity.onTrimMemory TRIM_MEMORY_COMPLETE")
        }
        if (level == TRIM_MEMORY_MODERATE) {
            Timber.d("MainActivity.onTrimMemory TRIM_MEMORY_MODERATE")
        }
        if (level == TRIM_MEMORY_RUNNING_MODERATE) {
            Timber.d("MainActivity.onTrimMemory TRIM_MEMORY_RUNNING_MODERATE")
        }
    }


    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (
            isPipModeAutoEnabled() && binder?.player?.isPlaying == true
        ) maybeEnterPip()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        //if (newConfig.orientation in intArrayOf(Configuration.ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_PORTRAIT))
        Timber.d("MainActivity.onConfigurationChanged newConfig.orientation ${newConfig.orientation}")
    }


    @Composable
    fun ThemeApp(
        isDark: Boolean = false,
        content: @Composable () -> Unit
    ) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                (view.context as Activity).window.let { window ->
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                        !isDark
                    WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars =
                        !isDark
                }
            }

        }
        content()
    }

    @SuppressLint("UnusedBoxWithConstraintsScope")
    @OptIn(
        ExperimentalTextApi::class,
        ExperimentalFoundationApi::class, ExperimentalAnimationApi::class,
        ExperimentalMaterial3Api::class, FlowPreview::class
    )
    @ExperimentalPermissionsApi
    fun startApp() {

        // Hide autostart permission dialog after showing the dialog
        preferences.edit(commit = true) { putBoolean(showAutostartPermissionDialogKey, false) }

        // Used in QuickPics for load data from remote instead of last saved in SharedPreferences
        preferences.edit(commit = true) { putBoolean(loadedDataKey, false) }

        // Used for android auto to show notification to invite user launch app
        preferences.edit(commit = true) { putBoolean(appIsRunningKey, true) }

//        if (!preferences.getBoolean(closeWithBackButtonKey, false))
//            if (Build.VERSION.SDK_INT >= 33) {
//                onBackInvokedDispatcher.registerOnBackInvokedCallback(
//                    OnBackInvokedDispatcher.PRIORITY_DEFAULT
//                ) {
//                    //Log.d("onBackPress", "yeah")
//                }
//            }

        val launchedFromNotification: Boolean =
            intent?.extras?.let {
                it.getBoolean("expandPlayerBottomSheet") || it.getBoolean("fromWidget")
            } ?: false

        Timber.d("MainActivity.onCreate launchedFromNotification: $launchedFromNotification intent $intent.action")

        // Glance widgets launch this activity with a synthetic disambiguation
        // uri (glance-action:/CALLBACK?...) and a null action; without this
        // filter it fell into the hostless-uri fallback and searched
        // "CALLBACK". Real deep links (youtube, tv-link, shazam) arrive as
        // ACTION_VIEW; shared text arrives via EXTRA_TEXT.
        intentUriData = intent.data
            ?.takeIf { intent.action == Intent.ACTION_VIEW && it.scheme != "glance-action" }
            ?: intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri()

        // Handle Yammbo TV pairing deep link (QR scanned from TV while app is installed)
        intent.data?.let { handleTvLinkDeepLink(it) }

        with(preferences) {
            if (getBoolean(isKeepScreenOnEnabledKey, false)) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }

            if (getBoolean(isProxyEnabledKey, false)) {
                val hostName = getString(proxyHostnameKey, null)
                val proxyPort = getInt(proxyPortKey, 8080)
                val proxyMode = getEnum(proxyModeKey, Proxy.Type.HTTP)
                if (isValidIP(hostName)) {
                    hostName?.let { hName ->
                        ProxyPreferences.preference =
                            ProxyPreferenceItem(hName, proxyPort, proxyMode)
                    }
                } else {
                    SmartMessage(
                        "Your Proxy Hostname is invalid, please check it",
                        PopupType.Warning,
                        context = this@MainActivity
                    )
                }
            }

        }

        setContent {

            StorageWarningChecker()

            //Check if webview component exists
            var webViewInfo by remember { mutableStateOf<WebViewInfo>(WebViewInfo()) }
            LaunchedEffect(Unit) {
                webViewInfo = getWebViewInfo(this@MainActivity)
                if (!webViewInfo.isWebViewAvailable)
                    SmartMessage(
                        "Android WebView not available, please install or update system",
                        PopupType.Error,
                        durationLong = true,
                        context = this@MainActivity
                    )
            }


            // Yambo self-promo popup: fires on app resume, throttled by YamboPromoManager
            // (every 3 days, max 3 dismissals before suppression). Pro users skipped.
            val yamboPromoContext = this@MainActivity
            var showYamboPromoPopup by remember { mutableStateOf(false) }
            val yamboPromoLifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(yamboPromoLifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME &&
                        YamboPromoManager.shouldShowYamboPopup(yamboPromoContext)
                    ) {
                        YamboPromoManager.markPopupShown(yamboPromoContext)
                        showYamboPromoPopup = true
                    }
                }
                yamboPromoLifecycleOwner.lifecycle.addObserver(observer)
                onDispose { yamboPromoLifecycleOwner.lifecycle.removeObserver(observer) }
            }
            if (showYamboPromoPopup) {
                YamboPromoPopup(
                    onDismiss = {
                        YamboPromoManager.markPopupDismissed(yamboPromoContext)
                        showYamboPromoPopup = false
                    },
                    onConverted = { showYamboPromoPopup = false }
                )
            }

            // Binder observer
            val binder = this@MainActivity.binder
            LaunchedEffect(binder) {
                val serviceBinder = binder ?: return@LaunchedEffect

                serviceBinder.onlinePlayerState.collect { newState ->
                    Timber.d("MainActivity: onlinePlayerState new state from Service: $newState")
                }
            }

            val backupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/octet-stream")
            ) { uri ->
                backupManagerViewModel.performBackup(uri)
            }

            val restoreLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                backupManagerViewModel.performRestore(uri)
            }

//            try {
//                internetConnectivityObserver.unregister()
//            } catch (e: Exception) {
//                // isn't registered, can be registered without issue
//            }
//            internetConnectivityObserver = InternetConnectivityObserver(this@MainActivity)
//            val isInternetAvailable by internetConnectivityObserver.internetNetworkStatus.collectAsState(true)

            // Observe preference so theme mode updates immediately when changed from Settings
            val colorPaletteMode by rememberObservedPreference(
                colorPaletteModeKey,
                ColorPaletteMode.System
            )

            // Yammbo: update check is now driven from HomeScreen (it awaits the
            // network call before deciding whether to show the dialog).
            // Background WorkManager job still runs daily/weekly per GeneralSettings.


            val coroutineScope = rememberCoroutineScope()
            val isSystemInDarkTheme = isSystemInDarkTheme()
            val navController = rememberNavController()
            var animatedGradient by rememberPreference(
                animatedGradientKey,
                AnimatedGradient.Linear
            )
            val lightTheme =
                colorPaletteMode == ColorPaletteMode.Light || (colorPaletteMode == ColorPaletteMode.System && (!isSystemInDarkTheme()))

            val locale = Locale.getDefault()
            val languageTag = locale.toLanguageTag().replace("-Hant", "")
            val languageApp =
                globalContext().preferences.getEnum(languageAppKey, getSystemlanguage())
            // Content country chosen in settings; empty keeps the device locale country,
            // which is what every request used before the setting existed.
            val contentCountry =
                globalContext().preferences.getString(contentCountryKey, "").orEmpty()
            LocalePreferences.preference =
                LocalePreferenceItem(
                    hl = languageApp.code.takeIf { it != Languages.System.code }
                        ?: locale.language.takeIf { it != Languages.System.code }
                        ?: languageTag.takeIf { it != Languages.System.code }
                        ?: "en",
                    gl = contentCountry.takeIf { it.isNotEmpty() }
                        ?: locale.country
                        ?: "US"
                )
            Environment.locale = EnvironmentLocale(
                hl = LocalePreferences.preference?.hl,
                gl = LocalePreferences.preference?.gl
            )

            cookie.value = preferences.getString(ytCookieKey, "").toString()
            visitorData.value = preferences.getString(ytVisitorDataKey, "").toString()



            // If visitorData is empty, get it from the server with or without login
            if (visitorData.value.isEmpty() || visitorData.value == "null" || visitorData.value == "")
                runCatching {
                    Timber.d("MainActivity.setContent visitorData.isEmpty() getInitialVisitorData visitorData ${visitorData.value}")
                    visitorData.value = runBlocking {
                        Environment.getInitialVisitorData().getOrNull()
                    }.takeIf { it != "null" } ?: ""
                    // Save visitorData in SharedPreferences
                    preferences.edit { putString(ytVisitorDataKey, visitorData.value) }
                }.onFailure {
                    Timber.e("MainActivity.setContent visitorData.isEmpty() getInitialVisitorData ${it.stackTraceToString()}")
                    visitorData.value = "" //Environment._uMYwa66ycM
                }

            Environment.visitorData = visitorData.value
            Timber.d("MainActivity.setContent visitorData in use: ${visitorData.value}")

            cookie.let {
                if (isYtLoggedIn())
                    Environment.cookie = it.value
                else {
                    Environment.cookie = ""
                    cookie.value = ""
                    preferences.edit { putString(ytCookieKey, "") }
                }
            }

            val dataSyncId = preferences.getString(ytDataSyncIdKey, "").toString()
            Environment.dataSyncId = dataSyncId.let {
                it.takeIf { !it.contains("||") }
                    ?: it.takeIf { it.endsWith("||") }?.substringBefore("||")
                    ?: it.substringAfter("||")
            }

            Timber.d("MainActivity.setContent Environment variables cookie: ${Environment.cookie} visitorData: ${Environment.visitorData} dataSyncId: ${Environment.dataSyncId}")
            val customDnsOverHttpsServer =
                preferences.getString(customDnsOverHttpsServerKey, "")

            val customDnsIsOk = customDnsOverHttpsServer?.let { isValidHttpUrl(it) }
            if (customDnsIsOk == false && getDnsOverHttpsType() == DnsOverHttpsType.Custom)
                SmartMessage(
                    stringResource(R.string.custom_dns_is_invalid),
                    PopupType.Error,
                    context = this@MainActivity
                )

            val customDnsUrl = if (customDnsIsOk == true) customDnsOverHttpsServer else null
            Environment.customDnsToUse = customDnsUrl
            Environment.dnsToUse = getDnsOverHttpsType().type

            // Recreate appearance whenever theme mode or light/dark flag changes
            var appearance by rememberSaveable(
                colorPaletteMode,
                !lightTheme,
                stateSaver = Appearance
            ) {
                with(preferences) {
                    val thumbnailRoundness =
                        getEnum(thumbnailRoundnessKey, ThumbnailRoundness.Light)
                    val useSystemFont = getBoolean(useSystemFontKey, false)
                    val applyFontPadding = getBoolean(applyFontPaddingKey, false)

                    val colorPalette =
                        colorPaletteOf(ColorPaletteName.Default, colorPaletteMode, !lightTheme)

                    val fontType = getEnum(fontTypeKey, FontType.Geist)

                    setSystemBarAppearance(colorPalette.isDark)

                    mutableStateOf(
                        Appearance(
                            colorPalette = colorPalette,
                            typography = typographyOf(
                                colorPalette.text,
                                useSystemFont,
                                applyFontPadding,
                                fontType
                            ),
                            thumbnailShape = thumbnailRoundness.shape()
                        )
                    )
                }
            }

            // React to theme mode changes without requiring app restart (include palette mode key)
            DisposableEffect(binder, colorPaletteMode, !lightTheme) {

                val listener =
                    SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
                        when (key) {

                            languageAppKey -> {
                                val lang = sharedPreferences.getEnum(
                                    languageAppKey,
                                    Languages.English
                                )


                                val systemLangCode =
                                    AppCompatDelegate.getApplicationLocales().get(0).toString()

                                val sysLocale: LocaleListCompat =
                                    LocaleListCompat.forLanguageTags(systemLangCode)
                                val appLocale: LocaleListCompat =
                                    LocaleListCompat.forLanguageTags(lang.code)
                                AppCompatDelegate.setApplicationLocales(if (lang.code == "") sysLocale else appLocale)
                            }

                            // todo improve enum in live state
                            UiTypeKey,
                            disablePlayerHorizontalSwipeKey,
                            disableClosingPlayerSwipingDownKey,
                            showSearchTabKey,
                            navigationBarPositionKey,
                            navigationBarTypeKey,
                            showTotalTimeQueueKey,
                            backgroundProgressKey,
                            transitionEffectKey,
                            playerBackgroundColorsKey,
                            miniPlayerTypeKey,
                            restartActivityKey
                                -> {
                                this@MainActivity.recreate()
                                Timber.d("MainActivity.recreate()")
                            }

                            colorPaletteNameKey, colorPaletteModeKey
                                -> {
                                val newColorPaletteMode = sharedPreferences.getEnum(
                                    colorPaletteModeKey,
                                    ColorPaletteMode.Dark
                                )
                                val isNewDark =
                                    newColorPaletteMode == ColorPaletteMode.Dark || (newColorPaletteMode == ColorPaletteMode.System && isSystemInDarkTheme)

                                val colorPalette = colorPaletteOf(
                                    ColorPaletteName.Default,
                                    newColorPaletteMode,
                                    isNewDark
                                )

                                setSystemBarAppearance(colorPalette.isDark)

                                appearance = appearance.copy(
                                    colorPalette = colorPalette,
                                    typography = appearance.typography.copy(colorPalette.text),
                                )
                            }

                            thumbnailRoundnessKey -> {
                                val thumbnailRoundness =
                                    sharedPreferences.getEnum(key, ThumbnailRoundness.Heavy)

                                appearance = appearance.copy(
                                    thumbnailShape = thumbnailRoundness.shape()
                                )
                            }

                            useSystemFontKey, applyFontPaddingKey, fontTypeKey -> {
                                val useSystemFont =
                                    sharedPreferences.getBoolean(useSystemFontKey, false)
                                val applyFontPadding =
                                    sharedPreferences.getBoolean(applyFontPaddingKey, false)
                                val fontType =
                                    sharedPreferences.getEnum(fontTypeKey, FontType.Geist)

                                appearance = appearance.copy(
                                    typography = typographyOf(
                                        appearance.colorPalette.text,
                                        useSystemFont,
                                        applyFontPadding,
                                        fontType
                                    ),
                                )
                            }

                            ytCookieKey -> cookie.value =
                                sharedPreferences.getString(ytCookieKey, "").toString()

                            ytVisitorDataKey -> {
                                if (visitorData.value.isEmpty())
                                    visitorData.value =
                                        sharedPreferences.getString(ytVisitorDataKey, "").toString()
                            }
                            isEnabledFullscreenKey -> enableFullscreenMode()
                            closebackgroundPlayerKey -> isclosebackgroundPlayerEnabled =
                                sharedPreferences.getBoolean(
                                    closebackgroundPlayerKey,
                                    false
                                )

                        }
                    }

                with(preferences) {
                    registerOnSharedPreferenceChangeListener(listener)

                    onDispose {
                        unregisterOnSharedPreferenceChangeListener(listener)
                    }
                }
            }

            val rippleConfiguration =
                remember(appearance.colorPalette.text, appearance.colorPalette.isDark) {
                    RippleConfiguration(color = appearance.colorPalette.text)
                }

            val shimmerTheme = remember {
                defaultShimmerTheme.copy(
                    animationSpec = infiniteRepeatable(
                        animation = tween(
                            durationMillis = 800,
                            easing = LinearEasing,
                            delayMillis = 250,
                        ),
                        repeatMode = RepeatMode.Restart
                    ),
                    shaderColors = listOf(
                        Color.Unspecified.copy(alpha = 0.25f),
                        Color.White.copy(alpha = 0.50f),
                        Color.Unspecified.copy(alpha = 0.25f),
                    ),
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appearance.colorPalette.background0)
            ) {


                val density = LocalDensity.current
                val windowsInsets = WindowInsets.systemBars
                val bottomDp = with(density) { windowsInsets.getBottom(density).toDp() }

                val localPlayerSheetState = rememberBottomSheetState(
                    dismissedBound = 0.dp,
                    collapsedBound = 5.dp, //Dimensions.collapsedPlayer,
                    expandedBound = maxHeight
                )

                // TODO remove in the future
                val playerSheetState = rememberLocalPlayerSheetState(
                    dismissedBound = 0.dp,
                    collapsedBound = Dimensions.collapsedPlayer + bottomDp,
                    expandedBound = maxHeight,
                )


                val playerAwareWindowInsets by remember(
                    bottomDp,
                    playerSheetState.value
                ) {
                    derivedStateOf {
                        val bottom = playerSheetState.value.coerceIn(
                            bottomDp,
                            playerSheetState.collapsedBound
                        )

                        windowsInsets
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                            .add(WindowInsets(bottom = bottom))
                    }
                }


                var openTabFromShortcut = remember { -1 }
                if (intent.action in arrayOf(
                        action_songs,
                        action_albums,
                        action_library,
                        action_search,
                        action_musicidentifier
                    )
                ) {
                    openTabFromShortcut =
                        when (intent?.action) {
                            action_songs -> HomeScreenTabs.MyMusic.index
                            action_albums -> HomeScreenTabs.MyMusic.index
                            action_library -> HomeScreenTabs.MyMusic.index
                            action_search -> -2
                            action_musicidentifier -> -3
                            else -> -1
                        }
                    intent.action = null
                }

                val playerState = binder?.onlinePlayerState?.collectAsState()
                val onlinePlayerPlayingState = playerState?.value == PlayerConstants.PlayerState.PLAYING
                val playerView = binder?.onlinePlayerView?.collectAsState()
                onlinePlayerView = playerView?.value

                val pip = isInPip(
                    onChange = {
                        if (!it || (binder?.player?.isPlaying != true && !onlinePlayerPlayingState))
                            return@isInPip

                        localPlayerSheetState.expandSoft()
                    }
                )

                CrossfadeContainer(
                    state = pip
                ) { isCurrentInPip ->
                    //Timber.d("MainActivity pipState ${pipState.value} CrossfadeContainer isCurrentInPip $isCurrentInPip ")
                    val pipModule by rememberPreference(pipModuleKey, PipModule.Cover)
                    if (isCurrentInPip) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Transparent)
                        ) {
                            when (pipModule) {
                                PipModule.Cover -> {
                                    PipModuleContainer {
                                        // Implement pip mode with video
                                        //if (mediaItemIsLocal.value) {
                                            PipModuleCover(
                                                url = binder?.player?.currentMediaItem?.mediaMetadata?.artworkUri.toString()
                                                    .resize(1200, 1200)
                                            )
//                                        } else {
//                                            PipModuleCore(
//                                                onlineCore = onlineCore
//                                            )
//                                        }
                                    }
                                }
                            }

                        }

                    } else
                        CompositionLocalProvider(
                            LocalAppearance provides appearance,
                            LocalIndication provides ripple(bounded = true),
                            LocalRippleConfiguration provides rippleConfiguration,
                            LocalShimmerTheme provides shimmerTheme,
                            LocalPlayerServiceBinder provides binder,
                            LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                            LocalLayoutDirection provides LayoutDirection.Ltr,
                            LocalPlayerSheetState provides localPlayerSheetState,
                            //LocalRiTuneDevices provides riTuneDevices.value,
                            //LocalOnlinePlayerPlayingState provides onlinePlayerPlayingState,
                            LocalSelectedQueue provides selectedQueue.value,
                            LocalAudioTagger provides audioTaggerViewModel,
                            LocalBackupManager provides backupManagerViewModel,
                            //LocalGlobalQueue provides globalQueueViewModel,
                            LocalOnDeviceViewModel provides onDeviceViewModel
                            //LocalInternetAvailable provides isInternetAvailable
                        ) {
                            // Wraps the whole UI so an in-app message can be drawn over it, lifted
                            // clear of the mini player instead of covering it like the old Toast.
                            BoxWithMessages(bottomInset = Dimensions.miniPlayerHeight) {

                            if (intent.action == action_rescuecenter) {
                                RescueScreen(
                                    onBackup = {
                                        @SuppressLint("SimpleDateFormat")
                                        val dateFormat = SimpleDateFormat("yyyyMMddHHmmss")
                                        backupLauncher.launch("yammbo_${dateFormat.format(Date())}.db")
                                    },
                                    onRestore = {
                                        restoreLauncher.launch(arrayOf("application/octet-stream"))
                                    }
                                )
                            } else {
                                val appMiniPlayer: @Composable () -> Unit = {

                                        // Observe current media item REACTIVELY so this branch
                                        // re-evaluates when the song loads. Previously the read of
                                        // `binder?.currentMediaItemAsSong` was a non-observable
                                        // getter, so on cold start the lambda ran once while
                                        // currentMediaItem was still null, picked the Online branch,
                                        // and never recomposed when the song actually loaded.
                                        var currentItem by remember { mutableStateOf<MediaItem?>(null) }
                                        LaunchedEffect(binder) {
                                            val b = binder ?: return@LaunchedEffect
                                            currentItem = b.currentMediaItemFlow.value
                                            b.currentMediaItemFlow.collect { currentItem = it }
                                        }

                                        if (currentItem?.usesLocalPlayer == true)
                                            LocalMiniPlayer(
                                                showPlayer = { localPlayerSheetState.expandSoft(tween(450, easing = EmphasizedEasing)) },
                                                hidePlayer = { localPlayerSheetState.collapseSoft(tween(380, easing = EmphasizedEasing)) },
                                                navController = navController,
                                            )
                                        else {
                                            OnlineMiniPlayer(
                                                showPlayer = { localPlayerSheetState.expandSoft(tween(450, easing = EmphasizedEasing)) },
                                                hidePlayer = { localPlayerSheetState.collapseSoft(tween(380, easing = EmphasizedEasing)) },
                                                navController = navController,
                                            )
                                        }
                                }

                                AppNavigation(
                                    navController = navController,
                                    miniPlayer = appMiniPlayer,
                                    openTabFromShortcut = openTabFromShortcut,
                                    authManager = authManager
                                )

                                // Nav pill + mini player live here, outside the NavHost, so they stay
                                // still across navigation. Below the full player sheet in z-order.
                                NoirBottomChrome(
                                    navController = navController,
                                    miniPlayer = appMiniPlayer
                                )

                                SpotifyImportHost()

                                pendingWebList?.let { list ->
                                    val name = list.title.orEmpty().ifBlank { "Yammbo Music" }
                                    ConfirmationDialog(
                                        text = pluralStringResource(
                                            R.plurals.web_list_save_message, list.songs.size, name, list.songs.size
                                        ),
                                        confirmText = stringResource(R.string.web_list_save_button),
                                        onDismiss = {
                                            pendingWebList = null
                                            // Or it would come back when the activity is recreated
                                            intent?.data = null
                                        },
                                        onConfirm = {
                                            SpotifyImport.startFromTracks(
                                                name,
                                                list.songs.mapIndexed { index, song ->
                                                    // The importer tells songs apart by this id
                                                    SpotifyTrack("web:$index", song.title, song.artist.orEmpty(), song.durationMs ?: 0L)
                                                }
                                            )
                                            SpotifyImport.openDialog()
                                        }
                                    )
                                }

                                pendingTvLinkCode?.let { code ->
                                    ConfirmationDialog(
                                        text = stringResource(R.string.tv_link_confirm_title) +
                                                "\n\n" +
                                                stringResource(R.string.tv_link_confirm_message, code),
                                        confirmText = stringResource(R.string.tv_link_confirm_button),
                                        cancelText = stringResource(R.string.cancel),
                                        onDismiss = ::dismissTvLink,
                                        onConfirm = { confirmTvLink(code) }
                                    )
                                }

                                // Popup shown when online playback fails for
                                // content that likely requires the user's
                                // YouTube account and the user is not logged in.
                                // Offers to connect the account (Settings ->
                                // Accounts) instead of only showing a toast.
                                binder?.let { serviceBinder ->
                                    val needsYtLogin by serviceBinder.playbackNeedsYtLogin.collectAsState()
                                    if (needsYtLogin) {
                                        ConfirmationDialog(
                                            text = stringResource(R.string.yt_login_needed_title) +
                                                    "\n\n" +
                                                    stringResource(R.string.yt_login_needed_message),
                                            confirmText = stringResource(R.string.yt_login_needed_connect),
                                            cancelText = stringResource(R.string.cancel),
                                            onDismiss = {
                                                serviceBinder.playbackNeedsYtLogin.value = false
                                            },
                                            onConfirm = {
                                                navController.navigate(NavRoutes.settings.name)
                                            }
                                        )
                                    }
                                }

                                val isSnowEffectEnabled by rememberObservedPreference(showSnowfallEffectKey, false)
                                if (isSnowEffectEnabled)
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Snowfall()
                                    }

                                checkIfAppIsRunningInBackground()
                                if (appRunningInBackground) localPlayerSheetState.collapseSoft()

                                val thumbnailRoundness by rememberPreference(
                                    thumbnailRoundnessKey,
                                    ThumbnailRoundness.Heavy
                                )

                                val localPlayer: @Composable () -> Unit = {
                                    LocalPlayer(
                                        navController = navController,
                                        onDismiss = {
                                            localPlayerSheetState.collapseSoft()
                                        }
                                    )
                                }




                                val onlinePlayer: @Composable () -> Unit = {
                                    OnlinePlayer(
                                        navController = navController,
                                        onlineCore = {
                                            binder?.player?.currentMediaItem?.let{
                                                OnlinePlayerView(
                                                    onlinePlayerView = onlinePlayerView,
                                                    mediaItem = it,
                                                )
                                            }
                                        },
                                        playerSheetState = localPlayerSheetState,
                                        onDismiss = {
                                            localPlayerSheetState.collapseSoft(tween(380, easing = EmphasizedEasing))
                                        },
                                    )
                                }



                                BottomSheet(
                                    state = localPlayerSheetState,
                                    collapsedContent = {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            //Text(text = "BottomSheet", modifier = Modifier.align(Alignment.Center))
                                        }
                                    },
                                    contentAlwaysAvailable = true,
                                    morphFromMini = true
                                ) {
                                    // Same reactive read as the mini player: the plain getter
                                    // does not recompose on a media item change, so a station
                                    // started after a song kept the online player (wrong
                                    // play/pause state, position shown x1000, queue time).
                                    var currentFullItem by remember {
                                        mutableStateOf<MediaItem?>(binder?.currentMediaItemFlow?.value)
                                    }
                                    LaunchedEffect(binder) {
                                        val b = binder ?: return@LaunchedEffect
                                        currentFullItem = b.currentMediaItemFlow.value
                                        b.currentMediaItemFlow.collect { currentFullItem = it }
                                    }
                                    if (currentFullItem?.usesLocalPlayer == true)
                                        localPlayer()
                                    else
                                        onlinePlayer()
                                }

                                val menuState = LocalGlobalSheetState.current
                                CustomModalBottomSheet(
                                    showSheet = menuState.isDisplayed && !menuState.isDetached,
                                    onDismissRequest = menuState::hide,
                                    containerColor = colorPalette().background1,
                                    // The default 32 % black turns a light player into flat grey; keep the
                                    // page readable behind light sheets and a little deeper on dark ones.
                                    scrimColor = Color.Black.copy(
                                        alpha = if (colorPalette().background0.luminance() > 0.5f) 0.18f else 0.45f
                                    ),
                                    tonalElevation = 0.dp,
                                    sheetState = rememberModalBottomSheetState(
                                        skipPartiallyExpanded = true
                                    ),
                                    dragHandle = { SheetDragHandle() },
                                    shape = SheetShape
                                ) {
                                    // Capped below the top of the screen so every entry stays
                                    // within thumb reach; longer menus scroll inside the cap.
                                    val sheetMaxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.68f
                                    Box(modifier = Modifier.heightIn(max = sheetMaxHeight)) {
                                        menuState.content()
                                    }
                                }
                                // Detached content (the share sheet opened from a menu) opens its
                                // own window, so it is composed here after the menu sheet closes.
                                if (menuState.isDisplayed && menuState.isDetached) {
                                    menuState.content()
                                }

                                /*
                                if (showSelectorRiTuneDevices) {
                                    menuState.display {
                                        SheetBody {
                                            Box(
                                                modifier = Modifier
                                                    .background(colorPalette().background0)
                                                    .fillMaxSize()
                                            ) {

                                                LazyColumn(
                                                    state = rememberLazyListState(),
                                                    contentPadding = PaddingValues(all = 10.dp),
                                                    modifier = Modifier
                                                        .background(
                                                            colorPalette().background0
                                                        )
                                                        .height(400.dp)
                                                ) {
                                                    item {
                                                        Text(
                                                            text = "Available RiTune Devices",
                                                            color = colorPalette().text,
                                                            modifier = Modifier.padding(bottom = 10.dp)
                                                        )


                                                    }
                                                    items(
                                                        items = riTuneDevices.distinctBy { it.host },
                                                        //key = { it.host }
                                                    ) { device ->
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(36.dp)
                                                                .clickable {
                                                                    var dev = riTuneDevices[ riTuneDevices.indexOf(device) ]
                                                                    dev.selected = !dev.selected
                                                                    menuState.hide()
                                                                    showSelectorRiTuneDevices =
                                                                        false
                                                                },
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            IconButton(
                                                                icon = if (device.selected) R.drawable.cast_connected else R.drawable.cast_disconnected,
                                                                color = colorPalette().text,
                                                                enabled = true,
                                                                onClick = {},
                                                                modifier = Modifier
                                                                    .size(32.dp),
                                                            )
                                                            Spacer(modifier = Modifier.width(16.dp))
                                                            Text(
                                                                text = device.name,
                                                                color = colorPalette().text
                                                            )
                                                        }
                                                    }
                                                }

                                                LinearProgressIndicator(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(1.dp)
                                                        .align(Alignment.BottomCenter),
                                                )

                                            }
                                        }
                                    }
                                }

                                 */

                            }
                            }
                        }

                }
                DisposableEffect(binder?.player) {
                    val player = binder?.player ?: return@DisposableEffect onDispose { }

                    //Timber.d("MainActivity DisposableEffecty mediaItemAsSong ${binder!!.currentMediaItemAsSong}")

                    if (player.currentMediaItem == null) {
                        if (localPlayerSheetState.isExpanded) {
                            localPlayerSheetState.collapseSoft()
                        }
                    } else {
                        if (launchedFromNotification) {
                            intent.replaceExtras(Bundle())
                            if (getKeepPlayerMinimized())
                                localPlayerSheetState.collapseSoft()
                            else localPlayerSheetState.expandSoft()
                        } else {
                            localPlayerSheetState.collapseSoft()
                        }

                    }

                    val listener = object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            Timber.d("MainActivity Player.Listener onIsPlayingChanged isPlaying $isPlaying")
                            localPlayerPlayingState.value = isPlaying
                        }
                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            Timber.d("MainActivity Player.Listener onMediaItemTransition mediaItem ${mediaItem?.mediaId} reason $reason foreground $appRunningInBackground")

                            if (mediaItem == null) {
                                maybeExitPip()
                                localPlayerSheetState.collapseSoft()
                                return
                            }

                            mediaItem.let {
                                //currentSecond.value = 0F

                                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
                                    if (keepPlayerSheetOnNextTransition) {
                                        // Song/video swap from inside the full player: leave it open.
                                        keepPlayerSheetOnNextTransition = false
                                    } else if (it.mediaMetadata.extras?.getBoolean("isFromPersistentQueue") != true) {
                                        if (getKeepPlayerMinimized())
                                            localPlayerSheetState.collapseSoft()
                                        else localPlayerSheetState.expandSoft()
                                    } else {
                                        localPlayerSheetState.collapseSoft()
                                    }
                                }

                                // Dynamic palette removed in theme simplification

                            }

                        }

                    }

                    player.addListener(listener)

                    onDispose { player.removeListener(listener) }
                }


            }

            LaunchedEffect(intentUriData) {
                var uri = intentUriData ?: return@LaunchedEffect
                // A Spotify playlist or album shared from the Spotify app: import it.
                if (SpotifyImport.onSharedText(uri.toString())) {
                    intentUriData = null
                    return@LaunchedEffect
                }
                if (uri.host == "www.shazam.com") {
                    uri = "${"https://"}${
                        uri.toString().substringAfter("https://").substringBeforeLast("\"")
                    }".toUri()
                }

                Timber.d("MainActivity LaunchedEffect intentUriData $uri path ${uri.pathSegments.firstOrNull()} host ${uri.host}")
                Timber.d("MainActivity LaunchedEffect intentUriData scheme ${"https://"}${uri.toString().substringAfter("https://").substringBeforeLast("\"")}")

                SmartMessage(
                    message = "${"Yammbo Music "}${getString(R.string.opening_url)}",
                    durationLong = true,
                    context = this@MainActivity
                )

                val playSong: suspend (Environment.SongItem) -> Unit = { song ->
                    val binder = snapshotFlow { binder }.filterNotNull().first()
                    withContext(Dispatchers.Main) {
                        // Only explicit songs are held back, and only with parental control
                        // on: this used to refuse every explicit song, control on or off.
                        if (!(song.explicit && preferences.getBoolean(parentalControlEnabledKey, false)))
                            binder.player.forcePlay(song.asMediaItem)
                        else
                            SmartMessage(
                                "Parental control is enabled",
                                PopupType.Warning,
                                context = this@MainActivity
                            )
                    }
                }
                // False when YouTube does not know the id, so the caller can fall back.
                val playVideoId: suspend (String) -> Boolean = { videoId ->
                    Environment.song(videoId)?.getOrNull()?.let { playSong(it); true } ?: false
                }
                val searchFor: (String?) -> Unit = { text ->
                    text?.trim()?.takeIf { it.isNotEmpty() }?.let {
                        navController.navigate(route = "${NavRoutes.search.name}?text=${URLEncoder.encode(it, "UTF-8")}")
                    }
                }
                // Plays the first song the search finds; shows the results when it finds none.
                val searchAndPlay: suspend (String?) -> Unit = { text ->
                    text?.trim()?.takeIf { it.isNotEmpty() }?.let { query ->
                        val song = Environment.searchPage(
                            body = SearchBody(query = query, params = Environment.SearchFilter.Song.value),
                            fromMusicShelfRendererContent = Environment.SongItem.Companion::from
                        )?.getOrNull()?.items?.firstOrNull()
                        if (song != null) playSong(song) else searchFor(query)
                    }
                }
                val openAlbumOfPlaylist: suspend (String) -> Unit = { playlistId ->
                    Environment.playlistPage(BrowseBody(browseId = "VL$playlistId"))
                        ?.getOrNull()?.songsPage?.items?.firstOrNull()?.album?.endpoint?.browseId
                        ?.let { navController.navigate(route = "${NavRoutes.album.name}/$it") }
                }

                // Links to our own site: shared songs, albums, artists, playlists and podcasts,
                // and the emails. With the app installed Android opens them here (App Links,
                // verified by /.well-known/assetlinks.json). Ids are YouTube's, as the app shares
                // them; links shared from the website carry catalogue numbers, which the server
                // turns into the video (or the title and artist to search and play). Anything
                // unresolved falls back to searching the name in the slug.
                if (YammboBackend.isOurs(uri.host)) {
                    val segments = uri.pathSegments
                    val id = segments.getOrNull(1)
                    val slugText = segments.getOrNull(2)?.replace('-', ' ')
                    lifecycleScope.launch(Dispatchers.Main) {
                        runCatching {
                            when (segments.firstOrNull()) {
                                "track" -> when {
                                    id == null -> {}
                                    id.all { it.isDigit() } -> {
                                        val web = YammboApiService.resolveWebTrack(id)
                                        if (web?.videoId?.let { playVideoId(it) } != true)
                                            searchAndPlay(
                                                web?.let { listOfNotNull(it.title, it.artist).joinToString(" ") }
                                                    ?.takeIf { it.isNotBlank() } ?: slugText
                                            )
                                    }
                                    Regex("^[A-Za-z0-9_-]{11}$").matches(id) ->
                                        if (!playVideoId(id)) searchAndPlay(slugText)
                                    else -> searchAndPlay(slugText)
                                }
                                "album" -> when {
                                    id?.startsWith("MPRE") == true -> navController.navigate(route = "${NavRoutes.album.name}/$id")
                                    id?.startsWith("OLAK5uy_") == true -> openAlbumOfPlaylist(id)
                                    else -> searchFor(slugText)
                                }
                                "artist" ->
                                    if (id?.startsWith("UC") == true) navController.navigate(route = "${NavRoutes.artist.name}/$id")
                                    else searchFor(slugText)
                                // The website's own ids: a list is "d" + a number, a playlist a UUID.
                                "list" -> openWebList(uri, "list", id)
                                "playlist" -> when {
                                    id == null -> {}
                                    WEB_PLAYLIST_ID.matches(id) -> openWebList(uri, "playlist", id)
                                    id.startsWith("MPSP") -> navController.navigate(route = "${NavRoutes.podcast.name}/$id")
                                    id.startsWith("OLAK5uy_") -> openAlbumOfPlaylist(id)
                                    id.all { it.isDigit() } -> searchFor(slugText)
                                    else -> {
                                        val key = if (id.startsWith("VL")) id else "VL$id"
                                        // Personal mixes play as a radio, so wait for the player binder
                                        openPlaylistOrMix(navController, if (isPersonalMix(key)) snapshotFlow { this@MainActivity.binder }.filterNotNull().first() else this@MainActivity.binder, key)
                                    }
                                }
                                // A number is a show of the website's own directory, unknown to YouTube.
                                "podcast" -> id?.let {
                                    if (it.all(Char::isDigit)) YammboCustomTabs.open(this@MainActivity, uri.toString())
                                    else navController.navigate(route = "${NavRoutes.podcast.name}/$it")
                                }
                                "open" -> if (id == "premium") PremiumGuard.openPricing(this@MainActivity)
                                // "tv-link" is handled by handleTvLinkDeepLink; "open/…" otherwise
                                // just brings the app up.
                                else -> {}
                            }
                        }.onFailure { Timber.e("MainActivity yammbo link $uri failed: ${it.message}") }
                    }
                    intentUriData = null
                    return@LaunchedEffect
                }

                lifecycleScope.launch(Dispatchers.Main) {
                    when (val path = uri.pathSegments.firstOrNull()) {
                        "playlist" -> uri.getQueryParameter("list")?.let { playlistId ->
                            val browseId = "VL$playlistId"

                            if (playlistId.startsWith("OLAK5uy_")) {
                                Environment.playlistPage(BrowseBody(browseId = browseId))
                                    ?.getOrNull()?.let {
                                        it.songsPage?.items?.firstOrNull()?.album?.endpoint?.browseId?.let { browseId ->
                                            navController.navigate(route = "${NavRoutes.album.name}/$browseId")

                                        }
                                    }
                            } else {
                                // Personal mixes play as a radio, so wait for the player binder
                                openPlaylistOrMix(navController, if (isPersonalMix(browseId)) snapshotFlow { this@MainActivity.binder }.filterNotNull().first() else this@MainActivity.binder, browseId)
                            }
                        }

                        "channel", "c" -> uri.lastPathSegment?.let { channelId ->
                            try {
                                navController.navigate(route = "${NavRoutes.artist.name}/$channelId")
                            } catch (e: Exception) {
                                Timber.e("MainActivity.setContent intentUriData ${e.stackTraceToString()}")
                            }
                        }

                        "search" -> uri.getQueryParameter("q")?.let { query ->
                            val encodedQuery = URLEncoder.encode(query, "UTF-8")
                            navController.navigate(route = "${NavRoutes.search.name}?text=$encodedQuery")
                        }

                        else -> when {
                            path == "watch" -> uri.getQueryParameter("v")
                            uri.host == "youtu.be" -> path
                            path != "watch" && uri.host == null -> {
                                path?.let { query ->
                                    val encodedQuery = URLEncoder.encode(query, "UTF-8")
                                    navController.navigate(route = "${NavRoutes.search.name}?text=$encodedQuery")
                                }
                                null
                            }
                            uri.host == "www.shazam.com" && (path == "track" || path == "song") -> {
                                shazamSongInfoExtractor(uri.toString(), { artist, title, error ->
                                    Timber.d("MainActivity shazamSongInfoExtractor result $artist $title $error")
                                    if (title.isNotEmpty())
                                        navController.navigate(route = "${NavRoutes.search.name}?text=${title} ${artist}")

                                })
                                null
                            }

                            else -> null
                        }?.let { videoId -> playVideoId(videoId) }
                    }
                }
                intentUriData = null
            }

        }

    }

    fun updateSelectedQueue() {
        Database.asyncTransaction {
            selectedQueue.value = Database.selectedQueue() ?: defaultQueue()
        }
    }

    private val sensorListener: SensorEventListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {

            if (preferences.getBoolean(shakeEventEnabledKey, false)) {
                // Fetching x,y,z values
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                lastAcceleration = currentAcceleration

                // Getting current accelerations
                // with the help of fetched x,y,z values
                currentAcceleration = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
                val delta: Float = currentAcceleration - lastAcceleration
                acceleration = acceleration * 0.9f + delta

                // Display a Toast message if
                // acceleration value is over 12
                if (acceleration > 12) {
                    shakeCounter++
                    //Toast.makeText(applicationContext, "Shake event detected", Toast.LENGTH_SHORT).show()
                }
                if (shakeCounter >= 1) {
                    //Toast.makeText(applicationContext, "Shaked $shakeCounter times", Toast.LENGTH_SHORT).show()
                    shakeCounter = 0
                    binder?.player?.playNext()
                }

            }

        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
    }

    override fun onResume() {
        super.onResume()

        // maybe is needed when webview lost audiofocus — but never while the TV has the sound,
        // or coming back to the app would start playing out of the phone as well.
        if (!CastManager.isConnected.value) binder?.onlinePlayer?.setVolume(100)

        preferences.edit(commit = true) { putBoolean(appIsRunningKey, true) }

        runCatching {
            sensorManager?.registerListener(
                sensorListener, sensorManager!!.getDefaultSensor(
                    Sensor.TYPE_ACCELEROMETER
                ), SensorManager.SENSOR_DELAY_NORMAL
            )
        }.onFailure {
            Timber.e("MainActivity.onResume registerListener sensorManager ${it.stackTraceToString()}")
        }
        appRunningInBackground = false

        refreshSubscriptionStatusIfNeeded()

        Timber.d("MainActivity.onResume $appRunningInBackground")
    }

    // Re-check subscription on every resume so cancelled/expired subs flip
    // the app back to free-tier restrictions without requiring logout/login.
    // Cheap: single GET to /app-music/subscription-status, runs in IO scope.
    private fun refreshSubscriptionStatusIfNeeded() {
        if (!::authManager.isInitialized) return
        if (!authManager.isLoggedIn()) return
        val userId = authManager.getUserId()
        if (userId <= 0) return

        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                it.fast4x.riplay.extensions.yammboapi.YammboApiService
                    .checkSubscription(userId, authManager.getAccessToken())
                    .onSuccess { response ->
                        authManager.saveSubscriptionStatus(response)
                    }
            }.onFailure { e ->
                Timber.w("MainActivity.refreshSubscriptionStatus failed: ${e.message}")
            }
        }
    }

    override fun onPause() {
        super.onPause()

        preferences.edit(commit = true) { putBoolean(appIsRunningKey, false) }

        runCatching {
            sensorListener.let { sensorManager?.unregisterListener(it) }
        }.onFailure {
            Timber.e("MainActivity.onPause unregisterListener sensorListener ${it.stackTraceToString()}")
        }
        appRunningInBackground = true

        Timber.d("MainActivity.onPause $appRunningInBackground")
    }

    @UnstableApi
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Same guard as onCreate: ignore the synthetic Glance widget uri
        // (glance-action:/CALLBACK?...), which is not a user deep link.
        intentUriData = intent.data
            ?.takeIf { intent.action == Intent.ACTION_VIEW && it.scheme != "glance-action" }
            ?: intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri()
        intent.data?.let { handleTvLinkDeepLink(it) }
        it.fast4x.riplay.service.VoiceSearchIntent.handle(this, intent)
    }

    /** Offers to save a list shared from the website; opens its page when the app cannot read it. */
    private suspend fun openWebList(uri: Uri, kind: String, id: String?) {
        val list = id?.takeIf { WEB_PLAYLIST_ID.matches(it) || WEB_LIST_ID.matches(it) }
            ?.let { YammboApiService.resolveWebList(kind, it) }
        if (list != null) pendingWebList = list else YammboCustomTabs.open(this, uri.toString())
    }

    /**
     * When the user scans the TV QR code on their phone, Android routes
     * https://music.yammbo.com/tv-link?code=... here via the intent filter.
     * Confirming hands this account's session to whoever holds the code, and any web page or
     * message can open that link, so it only asks: [confirmTvLink] runs from the dialog.
     */
    private fun handleTvLinkDeepLink(uri: Uri) {
        if (!YammboBackend.isOurs(uri.host)) return
        if (uri.pathSegments.firstOrNull() != "tv-link") return

        val code = uri.getQueryParameter("code")?.trim()?.uppercase().orEmpty()
        if (code.isEmpty()) return

        if (!authManager.isLoggedIn() || authManager.getAccessToken().isNullOrEmpty()) {
            SmartMessage(
                getString(R.string.tv_link_sign_in_first),
                type = PopupType.Warning,
                context = this
            )
            return
        }
        pendingTvLinkCode = code
    }

    /** Closes the dialog, and drops the link so a rotation does not ask again. */
    private fun dismissTvLink() {
        pendingTvLinkCode = null
        if (intent?.data?.pathSegments?.firstOrNull() == "tv-link") intent.data = null
    }

    private fun confirmTvLink(code: String) {
        val token = authManager.getAccessToken()?.takeIf { it.isNotEmpty() } ?: return
        lifecycleScope.launch {
            val status = it.fast4x.riplay.extensions.yammboapi.YammboApiService
                .tvLinkConfirmFromApp(code, token).getOrNull() ?: -1
            val (message, type) = when (status) {
                200 -> R.string.tv_link_done to PopupType.Success
                401 -> R.string.tv_link_session_expired to PopupType.Error
                404, 422 -> R.string.tv_link_invalid_code to PopupType.Error
                409 -> R.string.tv_link_used_code to PopupType.Warning
                410 -> R.string.tv_link_expired_code to PopupType.Error
                else -> R.string.tv_link_failed to PopupType.Error
            }
            SmartMessage(getString(message), type = type, context = this@MainActivity)
        }
    }

    override fun onStop() {
        super.onStop()

        Timber.d("MainActivity.onStop")
        runCatching {
            unbindService(serviceConnection)
        }.onFailure {
            Timber.e("MainActivity.onStop unbindService ${it.stackTraceToString()}")
        }

    }

    @UnstableApi
    override fun onDestroy() {
        super.onDestroy()

        Timber.d("MainActivity.onDestroy")
        preferences.edit(commit = true) { putBoolean(appIsRunningKey, false) }

        // Clean temp files at close (upstream 3bba8302e), adapted: only cacheDir,
        // preserving the song cache and coil images. filesDir is NOT touched
        // (holds logs, Firebase state and the private song cache).
        runCatching {
            val keep = setOf("coil", "yammbo_cache", "yammbo_no_cache", "http_cache")
            cacheDir.listFiles()
                ?.filter { it.name !in keep }
                ?.forEach { it.deleteRecursively() }
        }.onFailure {
            Timber.e("MainActivity.onDestroy cache clean failed: ${it.message}")
        }

    }

    private fun setSystemBarAppearance(isDark: Boolean) {
        with(WindowCompat.getInsetsController(window, window.decorView.rootView)) {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }

        if (!isAtLeastAndroid6) {
            window.statusBarColor =
                (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }

        if (!isAtLeastAndroid8) {
            window.navigationBarColor =
                (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
    }

    companion object {
        private val WEB_PLAYLIST_ID = Regex("^[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}$")
        private val WEB_LIST_ID = Regex("^d[0-9]+$")

        const val action_search = "it.fast4x.riplay.action.search"
        const val action_songs = "it.fast4x.riplay.action.songs"
        const val action_albums = "it.fast4x.riplay.action.albums"
        const val action_library = "it.fast4x.riplay.action.library"
        const val action_rescuecenter = "it.fast4x.riplay.action.rescuecenter"
        const val action_musicidentifier = "it.fast4x.riplay.action.musicidentifier"
    }



}

var appRunningInBackground: Boolean = false

val LocalPlayerServiceBinder = staticCompositionLocalOf<PlayerService.Binder?> { null }

val LocalPlayerAwareWindowInsets = staticCompositionLocalOf<WindowInsets> { TODO() }

@OptIn(ExperimentalMaterial3Api::class)
val LocalPlayerSheetState =
    staticCompositionLocalOf<BottomSheetState> { error("No sheet state provided") }

//val LocalOnlinePlayerPlayingState =
//    staticCompositionLocalOf<Boolean> { error("No player sheet state provided") }

//val LocalRiTuneDevices =
//    staticCompositionLocalOf<List<NsdServiceInfo>> { error("No RiTune devices provided") }

val LocalSelectedQueue = staticCompositionLocalOf<Queues?> { error("No selected queue provided") }

val LocalAudioTagger = staticCompositionLocalOf<AudioTagViewModel> { error("No audio tagger provided") }

val LocalBackupManager = staticCompositionLocalOf<BackupViewModel> { error("No backup manager provided") }

//val LocalGlobalQueue = staticCompositionLocalOf<GlobalQueueViewModel> { error("No player service queue provided") }

val LocalOnDeviceViewModel = staticCompositionLocalOf<OnDeviceViewModel> { error("No on device view model provided") }




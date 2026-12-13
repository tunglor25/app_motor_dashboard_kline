package vn.ab.dashnative

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.app.NotificationCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.delay
import vn.ab.dashnative.ble.BleConnectionState
import vn.ab.dashnative.ble.BleUuids
import vn.ab.dashnative.data.DashboardViewModel
import vn.ab.dashnative.data.OtaUpdateState
import vn.ab.dashnative.music.MediaSessionReader
import vn.ab.dashnative.permissions.BlePermissions
import vn.ab.dashnative.ui.AirBladeDashboardScreen
import vn.ab.dashnative.ui.AutoOtaPromptOverlay
import vn.ab.dashnative.ui.ClassicDashboardScreen
import vn.ab.dashnative.ui.CrazyDashboardScreen
import vn.ab.dashnative.ui.CyberDashboardScreen
import vn.ab.dashnative.ui.DailyDashboardScreen
import vn.ab.dashnative.ui.DashboardScreen
import vn.ab.dashnative.ui.DiagnosticsScreen
import vn.ab.dashnative.ui.DragScreen
import vn.ab.dashnative.ui.LogViewerScreen
import vn.ab.dashnative.ui.Screen
import vn.ab.dashnative.ui.SettingsScreen
import vn.ab.dashnative.ui.StealthPortraitDashboardScreen
import vn.ab.dashnative.ui.SuperbikeDashboardScreen
import vn.ab.dashnative.ui.TripHistoryScreen
import vn.ab.dashnative.ui.TripResultScreen
import vn.ab.dashnative.ui.components.DynamicIslandCapsuleOverlay
import vn.ab.dashnative.ui.theme.MotoDashTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DashboardViewModel by viewModels()
    private val returnedFromBackground = mutableStateOf(false)
    private var wentToBackgroundAt = 0L

    private val requestPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) requestBluetoothEnableIfNeeded()
    }

    private val requestEnableBluetooth = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (isBluetoothEnabled()) viewModel.connect()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val mediaSessionReader = MediaSessionReader(this)

        setContent {
            MotoDashTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val bootMusicUploadState by viewModel.bootMusicUploadState.collectAsStateWithLifecycle()
                val otaUpdateState by viewModel.otaUpdateState.collectAsStateWithLifecycle()
                val otaPromptDismissed by viewModel.otaPromptDismissed.collectAsStateWithLifecycle()
                val logs by viewModel.logs.collectAsStateWithLifecycle()
                val logRawPackets by viewModel.logRawPackets.collectAsStateWithLifecycle()
                val view = LocalView.current
                var notificationAccessGranted by remember { mutableStateOf(mediaSessionReader.isNotificationAccessGranted()) }

                LaunchedEffect(state.settings.autoConnect) {
                    if (state.settings.autoConnect) startConnectFlow()
                }

                LaunchedEffect(state.settings.wakeLock) {
                    if (state.settings.wakeLock) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
                LaunchedEffect(state.settings.fullscreen) {
                    val controller = WindowInsetsControllerCompat(window, view)
                    if (state.settings.fullscreen) {
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }
                }

                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val justReturned by returnedFromBackground

                LaunchedEffect(justReturned) {
                    if (justReturned) {
                        delay(4500)
                        returnedFromBackground.value = false
                    }
                }

                LaunchedEffect(state.settings.theme) {
                    if (state.settings.theme != "portrait" && state.settings.theme != "landscape") {
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                    startDestination = Screen.Dashboard.route,
                    enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
                    exitTransition = { slideOutHorizontally(targetOffsetX = { -it / 4 }) + fadeOut() },
                    popEnterTransition = { slideInHorizontally(initialOffsetX = { -it / 4 }) + fadeIn() },
                    popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() },
                ) {
                    composable(Screen.Dashboard.route) {
                        val onGearClick = { navController.navigate(Screen.Settings.route) }
                        val onLogsClick = { navController.navigate(Screen.Logs.route) }
                        val onTripSaved: (String) -> Unit = { id ->
                            viewModel.consumeSavedTripId()
                            navController.navigate(Screen.TripResult.route(id))
                        }
                        when (state.settings.theme) {
                            "portrait", "landscape" -> StealthPortraitDashboardScreen(
                                state = state,
                                initialMode = if (state.settings.theme == "landscape") "landscape" else "portrait",
                                onConnectClick = { startConnectFlow() },
                                onGearClick = onGearClick,
                                onLogsClick = onLogsClick,
                                onDiagnosticsClick = { navController.navigate(Screen.Diagnostics.route) },
                                onTripHistoryClick = { navController.navigate(Screen.TripHistory.route) },
                                onDragClick = { navController.navigate(Screen.Drag.route) },
                                onTripShortClick = viewModel::startTripRecording,
                                onTripLongPress = viewModel::stopTripRecordingAndSave,
                                onSetDemoMode = viewModel::setDemoMode,
                                onClearDtc = viewModel::clearDtc,
                                onTriggerC4 = viewModel::triggerC4Mode,
                                onSetUnitSpeed = viewModel::setUnitSpeed,
                                onSetUnitTemp = viewModel::setUnitTemp,
                                onSetStealthMode = viewModel::setStealthMode,
                                onSetDspProfile = viewModel::setDspProfile,
                                onResetPeaks = viewModel::resetTripPeaks,
                                onTripSaved = onTripSaved,
                            )
                            "cyber" -> CyberDashboardScreen(
                                state = state,
                                mediaSessionReader = mediaSessionReader,
                                onConnectClick = { startConnectFlow() },
                                onGearClick = onGearClick,
                                onLogsClick = onLogsClick,
                                onTripShortClick = viewModel::startTripRecording,
                                onTripLongPress = viewModel::stopTripRecordingAndSave,
                                onTripSaved = onTripSaved,
                            )
                            "airblade" -> AirBladeDashboardScreen(
                                state = state,
                                mediaSessionReader = mediaSessionReader,
                                onConnectClick = { startConnectFlow() },
                                onGearClick = onGearClick,
                                onLogsClick = onLogsClick,
                                onTripShortClick = viewModel::startTripRecording,
                                onTripLongPress = viewModel::stopTripRecordingAndSave,
                                onTripSaved = onTripSaved,
                            )
                            "superbike" -> SuperbikeDashboardScreen(
                                state = state,
                                mediaSessionReader = mediaSessionReader,
                                onSelClick = viewModel::toggleLapTimer,
                                onConnectClick = { startConnectFlow() },
                                onGearClick = onGearClick,
                                onLogsClick = onLogsClick,
                                onTripShortClick = viewModel::startTripRecording,
                                onTripLongPress = viewModel::stopTripRecordingAndSave,
                                onTripSaved = onTripSaved,
                            )
                            "crazy" -> CrazyDashboardScreen(
                                state = state,
                                mediaSessionReader = mediaSessionReader,
                                onConnectClick = { startConnectFlow() },
                                onGearClick = onGearClick,
                                onLogsClick = onLogsClick,
                                onTripShortClick = viewModel::startTripRecording,
                                onTripLongPress = viewModel::stopTripRecordingAndSave,
                                onTripSaved = onTripSaved,
                            )
                            "daily" -> DailyDashboardScreen(
                                state = state,
                                mediaSessionReader = mediaSessionReader,
                                onConnectClick = { startConnectFlow() },
                                onGearClick = onGearClick,
                                onTripShortClick = viewModel::startTripRecording,
                                onTripLongPress = viewModel::stopTripRecordingAndSave,
                                onTripSaved = onTripSaved,
                            )
                            "classic" -> ClassicDashboardScreen(
                                state = state,
                                mediaSessionReader = mediaSessionReader,
                                onConnectClick = { startConnectFlow() },
                                onGearClick = onGearClick,
                                onTripShortClick = viewModel::startTripRecording,
                                onTripLongPress = viewModel::stopTripRecordingAndSave,
                                onTripSaved = onTripSaved,
                            )
                            else -> DashboardScreen(
                                state = state,
                                mediaSessionReader = mediaSessionReader,
                                onSelClick = viewModel::toggleLapTimer,
                                onConnectClick = { startConnectFlow() },
                                onGearClick = onGearClick,
                                onLogsClick = onLogsClick,
                                onTripShortClick = viewModel::startTripRecording,
                                onTripLongPress = viewModel::stopTripRecordingAndSave,
                                onSetShortClick = viewModel::toggleLapTimer,
                                onSetLongPress = viewModel::resetAll,
                                onTripSaved = onTripSaved,
                            )
                        }
                    }
                    composable(Screen.Settings.route) {
                        LaunchedEffect(Unit) { notificationAccessGranted = mediaSessionReader.isNotificationAccessGranted() }
                        SettingsScreen(
                            settings = state.settings,
                            connectionState = state.connectionState,
                            notificationAccessGranted = notificationAccessGranted,
                            onSetTheme = viewModel::setTheme,
                            onSetBrandLogo = viewModel::setBrandLogo,
                            onSetUnitSpeed = viewModel::setUnitSpeed,
                            onSetUnitTemp = viewModel::setUnitTemp,
                            onSetSpeedWarnEnabled = viewModel::setSpeedWarnEnabled,
                            onSetShiftWarnEnabled = viewModel::setShiftWarnEnabled,
                            onSetRpmWarnVal = viewModel::setRpmWarnVal,
                            onSetAutoConnect = viewModel::setAutoConnect,
                            onSetWakeLock = viewModel::setWakeLock,
                            onSetFullscreen = viewModel::setFullscreen,
                            onSetDemoMode = viewModel::setDemoMode,
                            onTriggerC4Mode = viewModel::triggerC4Mode,
                            onSetAutoHideMusic = viewModel::setAutoHideMusic,
                            onSetSoundBootMusic = viewModel::setSoundBootMusic,
                            onSetSoundConnection = viewModel::setSoundConnection,
                            onSetSoundShiftWarn = viewModel::setSoundShiftWarn,
                            onSetSoundSpeedWarn = viewModel::setSoundSpeedWarn,
                            onSetSoundEctWarn = viewModel::setSoundEctWarn,
                            onSetSoundIgnitionWarn = viewModel::setSoundIgnitionWarn,
                            bootMusicUploadState = bootMusicUploadState,
                            onPickBootMusic = viewModel::uploadBootMusic,
                            onUseDefaultBootMusic = viewModel::useDefaultBootMusic,
                            onSelectBootTrack = viewModel::selectBootTrack,
                            onSelectWarnTrack = viewModel::selectWarnTrack,
                            onSetSpeakerVolume = viewModel::setSpeakerVolume,
                            onSetBleDeviceName = viewModel::setBleDeviceName,
                            espFwVersion = state.reading.fwVersion,
                            wifiOtaActive = state.reading.wifiOtaActive,
                            otaUpdateState = otaUpdateState,
                            onStartBundledBleOta = viewModel::startBundledBleOta,
                            onUploadCustomOtaFirmware = viewModel::uploadCustomOtaFirmware,
                            onToggleWifiOta = viewModel::toggleWifiOta,
                            onStartBundledWifiOta = viewModel::startBundledWifiOta,
                            onDisconnect = viewModel::disconnectBle,
                            onReconnect = { startConnectFlow() },
                            isTripRecording = state.isTripRecording,
                            liveTripStats = state.liveTripStats,
                            onStartTrip = viewModel::startTripRecording,
                            onStopTrip = viewModel::stopTripRecordingAndSave,
                            onCancelTrip = viewModel::cancelTripRecording,
                            onNavigateTripHistory = { navController.navigate(Screen.TripHistory.route) },
                            onNavigateDiagnostics = { navController.navigate(Screen.Diagnostics.route) },
                            onNavigateLogs = { navController.navigate(Screen.Logs.route) },
                            onNavigateDrag = { navController.navigate(Screen.Drag.route) },
                            onClearAllTrips = viewModel::clearAllTrips,
                            onOpenNotificationAccessSettings = {
                                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Screen.Diagnostics.route) {
                        DiagnosticsScreen(
                            reading = state.reading,
                            unitTemp = state.settings.unitTemp,
                            onBack = { navController.popBackStack() },
                            onClearDtc = viewModel::clearDtc,
                            onOpenLogs = { navController.navigate(Screen.Logs.route) },
                        )
                    }
                    composable(Screen.Logs.route) {
                        LogViewerScreen(
                            connectionState = state.connectionState,
                            reading = state.reading,
                            logs = logs,
                            logRawPackets = logRawPackets,
                            onToggleLogRawPackets = viewModel::setLogRawPackets,
                            onClearLogs = viewModel::clearLogs,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Screen.Drag.route) {
                        DragScreen(
                            recorder = viewModel.dragRecorder,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(Screen.TripHistory.route) {
                        TripHistoryScreen(
                            tripRepository = viewModel.tripRepository,
                            isTripRecording = state.isTripRecording,
                            liveStats = state.liveTripStats,
                            onStartTrip = viewModel::startTripRecording,
                            onStopTrip = viewModel::stopTripRecordingAndSave,
                            onCancelTrip = viewModel::cancelTripRecording,
                            onOpenTrip = { id -> navController.navigate(Screen.TripResult.route(id)) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        Screen.TripResult.route,
                        arguments = listOf(navArgument("tripId") { type = NavType.StringType }),
                    ) { backStackEntry ->
                        val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
                        TripResultScreen(
                            tripId = tripId,
                            tripRepository = viewModel.tripRepository,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }

                val isHtmlTheme = state.settings.theme == "portrait" || state.settings.theme == "landscape"
                if (currentRoute == Screen.Dashboard.route && (!isHtmlTheme || justReturned)) {
                    DynamicIslandCapsuleOverlay(
                        state = state,
                        justReturnedFromBackground = justReturned,
                        onDismissReturnedBanner = { returnedFromBackground.value = false },
                        onStartTrip = viewModel::startTripRecording,
                        onStopTrip = viewModel::stopTripRecordingAndSave,
                        onOpenTripHistory = { navController.navigate(Screen.TripHistory.route) },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }

                val showAutoOtaBanner = !state.settings.demoMode &&
                    state.connectionState == BleConnectionState.Connected &&
                    state.reading.fwVersion in 1 until BleUuids.BUNDLED_FW_VERSION &&
                    !otaPromptDismissed
                if (showAutoOtaBanner || otaUpdateState !is OtaUpdateState.Idle) {
                    AutoOtaPromptOverlay(
                        espFwVersion = if (state.reading.fwVersion > 0) state.reading.fwVersion else 10,
                        otaUpdateState = otaUpdateState,
                        onStartBundledBleOta = viewModel::startBundledBleOta,
                        onDismiss = {
                            viewModel.dismissOtaPrompt()
                            viewModel.consumeOtaUpdateState()
                        },
                    )
                }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        mgr?.cancel(9201)
        if (wentToBackgroundAt > 0L) {
            returnedFromBackground.value = true
            wentToBackgroundAt = 0L
        }
    }

    override fun onStop() {
        super.onStop()
        wentToBackgroundAt = System.currentTimeMillis()
        postBackgroundGuardianNotification()
    }

    private fun postBackgroundGuardianNotification() {
        runCatching {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "motodash_bg_guardian"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    channelId,
                    "MotoDash Chạy Ngầm Bảo Vệ Xe",
                    NotificationManager.IMPORTANCE_LOW,
                )
                mgr.createNotificationChannel(ch)
            }
            val s = viewModel.uiState.value
            val title = if (s.isTripRecording) {
                "🔴 MotoDash Đang Ghi Hành Trình Ngầm"
            } else {
                "🛡️ MotoDash Đang Chạy Ngầm Bảo Vệ Xe"
            }
            val body = if (s.isTripRecording) {
                "Đã ghi ${"%.2f".format(s.liveTripStats.distanceKm)} km · BLE ECU & 5 lớp chống báo nhầm quên tắt khóa vẫn đang hoạt động."
            } else {
                "Kết nối BLE ECU + Chống báo nhầm quên tắt khóa 5 lớp vẫn đang hoạt động ngầm."
            }
            val pi = PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setContentIntent(pi)
                .build()
            mgr.notify(9201, notif)
        }
    }

    private fun startConnectFlow() {
        if (!BlePermissions.allGranted(this)) {
            requestPermissions.launch(BlePermissions.required())
            return
        }
        requestBluetoothEnableIfNeeded()
    }

    private fun requestBluetoothEnableIfNeeded() {
        if (isBluetoothEnabled()) {
            viewModel.connect()
        } else {
            requestEnableBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
    }

    private fun isBluetoothEnabled(): Boolean {
        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter?.isEnabled == true
    }
}

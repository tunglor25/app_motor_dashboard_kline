package vn.ab.dashnative.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject
import vn.ab.dashnative.ble.BleConnectionState
import vn.ab.dashnative.data.DashboardUiState
import vn.ab.dashnative.ui.components.ShiftFlashOverlay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun StealthPortraitDashboardScreen(
    state: DashboardUiState,
    initialMode: String = "portrait",
    onConnectClick: () -> Unit,
    onGearClick: () -> Unit,
    onLogsClick: () -> Unit,
    onDiagnosticsClick: () -> Unit = {},
    onTripHistoryClick: () -> Unit = {},
    onDragClick: () -> Unit = {},
    onTripShortClick: () -> Unit = {},
    onTripLongPress: () -> Unit = {},
    onSetDemoMode: (Boolean) -> Unit = {},
    onClearDtc: () -> Unit = {},
    onTriggerC4: () -> Unit = {},
    onSetUnitSpeed: (String) -> Unit = {},
    onSetUnitTemp: (String) -> Unit = {},
    onSetStealthMode: (Boolean) -> Unit = {},
    onSetDspProfile: (Int) -> Unit = {},
    onSetVolume: (Int) -> Unit = {},
    onResetPeaks: () -> Unit = {},
    onTripSaved: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state.savedTripId) {
        state.savedTripId?.let(onTripSaved)
    }

    val context = LocalContext.current
    val activity = context as? Activity

    DisposableEffect(initialMode) {
        activity?.requestedOrientation = when (initialMode) {
            "landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            "portrait" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
        }
    }

    val currentState by rememberUpdatedState(state)
    val currentConnectClick by rememberUpdatedState(onConnectClick)
    val currentGearClick by rememberUpdatedState(onGearClick)
    val currentLogsClick by rememberUpdatedState(onLogsClick)
    val currentDiagnosticsClick by rememberUpdatedState(onDiagnosticsClick)
    val currentTripHistoryClick by rememberUpdatedState(onTripHistoryClick)
    val currentDragClick by rememberUpdatedState(onDragClick)
    val currentTripShortClick by rememberUpdatedState(onTripShortClick)
    val currentTripLongPress by rememberUpdatedState(onTripLongPress)
    val currentSetDemoMode by rememberUpdatedState(onSetDemoMode)
    val currentClearDtc by rememberUpdatedState(onClearDtc)
    val currentTriggerC4 by rememberUpdatedState(onTriggerC4)
    val currentSetUnitSpeed by rememberUpdatedState(onSetUnitSpeed)
    val currentSetUnitTemp by rememberUpdatedState(onSetUnitTemp)
    val currentSetStealthMode by rememberUpdatedState(onSetStealthMode)
    val currentSetDspProfile by rememberUpdatedState(onSetDspProfile)
    val currentSetVolume by rememberUpdatedState(onSetVolume)
    val currentResetPeaks by rememberUpdatedState(onResetPeaks)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val bridge = remember {
        object {
            @JavascriptInterface
            fun connectBle() {
                mainHandler.post { currentConnectClick() }
            }

            @JavascriptInterface
            fun openSettings() {
                mainHandler.post { currentGearClick() }
            }

            @JavascriptInterface
            fun openLogs() {
                mainHandler.post { currentLogsClick() }
            }

            @JavascriptInterface
            fun openDiagnostics() {
                mainHandler.post { currentDiagnosticsClick() }
            }

            @JavascriptInterface
            fun openTripHistory() {
                mainHandler.post { currentTripHistoryClick() }
            }

            @JavascriptInterface
            fun openDrag() {
                mainHandler.post { currentDragClick() }
            }

            @JavascriptInterface
            fun toggleTrip() {
                mainHandler.post {
                    if (currentState.isTripRecording) {
                        currentTripLongPress()
                    } else {
                        currentTripShortClick()
                    }
                }
            }

            @JavascriptInterface
            fun startTrip() {
                mainHandler.post {
                    if (!currentState.isTripRecording) {
                        currentTripShortClick()
                    }
                }
            }

            @JavascriptInterface
            fun stopTrip() {
                mainHandler.post {
                    if (currentState.isTripRecording) {
                        currentTripLongPress()
                    }
                }
            }

            @JavascriptInterface
            fun setDemoMode(enabled: Boolean) {
                mainHandler.post { currentSetDemoMode(enabled) }
            }

            @JavascriptInterface
            fun clearDtc() {
                mainHandler.post { currentClearDtc() }
            }

            @JavascriptInterface
            fun triggerC4() {
                mainHandler.post { currentTriggerC4() }
            }

            @JavascriptInterface
            fun setUnitSpeed(unit: String) {
                mainHandler.post { currentSetUnitSpeed(unit) }
            }

            @JavascriptInterface
            fun setUnitTemp(unit: String) {
                mainHandler.post { currentSetUnitTemp(unit) }
            }

            @JavascriptInterface
            fun setStealthMode(enabled: Boolean) {
                mainHandler.post { currentSetStealthMode(enabled) }
            }

            @JavascriptInterface
            fun setDspProfile(profile: Int) {
                mainHandler.post { currentSetDspProfile(profile) }
            }

            @JavascriptInterface
            fun setVolume(volIdx: Int) {
                mainHandler.post { currentSetVolume(volIdx) }
            }

            @JavascriptInterface
            fun resetPeaks() {
                mainHandler.post { currentResetPeaks() }
            }

            @JavascriptInterface
            fun setOrientationMode(mode: String) {
                mainHandler.post {
                    activity?.requestedOrientation = when (mode) {
                        "landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        "portrait" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
                    }
                }
            }
        }
    }

    LaunchedEffect(
        state.reading,
        state.connectionState,
        state.settings,
        state.tripKm,
        state.isTripRecording,
        state.liveTripStats,
        pageLoaded,
    ) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageLoaded) return@LaunchedEffect

        val r = state.reading
        val isDemo = state.settings.demoMode
        val bleConnected = !isDemo && state.connectionState == BleConnectionState.Connected
        val bleStateStr = when {
            isDemo -> "DEMO"
            state.connectionState == BleConnectionState.Connected -> "ONLINE"
            state.connectionState == BleConnectionState.Scanning -> "SCANNING"
            state.connectionState == BleConnectionState.Connecting -> "CONNECTING"
            else -> "OFFLINE"
        }
        val hasReading = !isDemo && (r.rpm != null || r.speed != null || r.battery != null || r.ect != null)

        val json = JSONObject().apply {
            put("bleConnected", bleConnected)
            put("bleState", bleStateStr)
            put("ecuConnected", r.ecuConnected)
            put("hasReading", hasReading)
            put("demoMode", state.settings.demoMode)
            put("isTripRecording", state.isTripRecording)
            put("bleDeviceName", state.settings.bleDeviceName)
            put("unitSpeed", state.settings.unitSpeed)
            put("unitTemp", state.settings.unitTemp)
            r.rpm?.let { put("rpm", it) } ?: put("rpm", JSONObject.NULL)
            r.speed?.let { put("speed", it) } ?: put("speed", JSONObject.NULL)
            r.ect?.let { put("ect", it) } ?: put("ect", JSONObject.NULL)
            r.tps?.let { put("tps", it) } ?: put("tps", JSONObject.NULL)
            r.battery?.let { put("volt", it.toDouble()) } ?: put("volt", JSONObject.NULL)
            r.iat?.let { put("iat", it) } ?: put("iat", JSONObject.NULL)
            r.o2Voltage?.let { put("o2", it.toDouble()) } ?: put("o2", JSONObject.NULL)
            r.engineLoad?.let { put("engineLoad", it) } ?: put("engineLoad", JSONObject.NULL)
            r.ignitionTiming?.let { put("ignitionTiming", it) } ?: put("ignitionTiming", JSONObject.NULL)
            r.injectorTi?.let { put("injectorTi", it) } ?: put("injectorTi", JSONObject.NULL)
            r.runTimeSec?.let { put("runTime", it) } ?: put("runTime", JSONObject.NULL)
            put("tripKm", if (state.isTripRecording) state.liveTripStats.distanceKm else state.tripKm.toDouble())
            put("liveTripDistKm", state.liveTripStats.distanceKm)
            put("liveTripElapsedMs", state.liveTripStats.elapsedMs)
            put("liveTripMaxSpeed", state.liveTripStats.maxSpeedGpsKmh)
            put("sideStandDown", r.sideStandDown)
            put("brakePressed", r.brakePressed)
            put("idlingStopActive", r.idlingStopActive)
            put("dtcPresent", r.dtcCodes.isNotEmpty())
            put("dtcCount", r.dtcCodes.size)
            put("fwVersion", r.fwVersion)
            r.mapKpa?.let { put("mapKpa", it) } ?: put("mapKpa", JSONObject.NULL)
            r.stft?.let { put("stft", it) } ?: put("stft", JSONObject.NULL)
            r.ltft?.let { put("ltft", it) } ?: put("ltft", JSONObject.NULL)
            r.baroKpa?.let { put("baroKpa", it) } ?: put("baroKpa", JSONObject.NULL)
            put("fuelSysStatus", r.fuelSysStatus)
            put("healthFlags", r.healthFlags)
            put("stealthMode", r.stealthMode)
            put("lowBatt", r.lowBattery)
            put("chargeFault", r.chargeFault)
            put("coldEngine", r.coldEngine)
            put("warmReady", r.warmReady)
            put("overheat", r.overheat)
            put("honda72Mode", r.honda72Mode)
            r.tripPeakRpm?.let { put("tripPeakRpm", it) } ?: put("tripPeakRpm", JSONObject.NULL)
            r.tripMaxSpeed?.let { put("tripMaxSpeed", it) } ?: put("tripMaxSpeed", JSONObject.NULL)
            r.tripMaxEct?.let { put("tripMaxEct", it) } ?: put("tripMaxEct", JSONObject.NULL)
            put("packetCount", r.packetCount)
            put("packetHz", r.packetHz.toDouble())
        }

        wv.evaluateJavascript("window.updateFromNative && window.updateFromNative($json);", null)
    }

    LaunchedEffect(initialMode, pageLoaded) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageLoaded) return@LaunchedEffect
        wv.evaluateJavascript("window.setOrientPreference && window.setOrientPreference('$initialMode');", null)
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF07080B)),
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    setBackgroundColor(AndroidColor.parseColor("#07080b"))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    settings.allowContentAccess = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false

                    addJavascriptInterface(bridge, "AndroidDash")
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            pageLoaded = true
                        }
                    }

                    val targetFile = if (initialMode == "landscape") "landscape.html?mode=landscape" else "portrait.html?mode=portrait"
                    loadUrl("file:///android_asset/$targetFile")
                    webViewRef = this
                }
            },
        )

        ShiftFlashOverlay(rpm = state.reading.rpm, threshold = state.settings.shiftRpmThreshold)
    }
}

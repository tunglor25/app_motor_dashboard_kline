import SwiftUI
import UIKit

struct ContentView: View {
    @ObservedObject var viewModel: DashboardViewModel
    @ObservedObject var mediaSessionReader: MediaSessionReader
    @ObservedObject private var guardian = BackgroundGuardianManager.shared
    @StateObject private var locationPermissionManager = LocationPermissionManager()

    @State private var path: [Route] = []
    @State private var notificationAccessGranted = false

    var body: some View {
        ZStack(alignment: .top) {
            NavigationStack(path: $path) {
                DashboardContainerView(
                    state: viewModel.state,
                    mediaSessionReader: mediaSessionReader,
                    onSelClick: viewModel.toggleLapTimer,
                    onConnectClick: startConnectFlow,
                    onGearClick: { path.append(.settings) },
                    onLogsClick: { path.append(.logs) },
                    onDiagnosticsClick: { path.append(.diagnostics) },
                    onTripHistoryClick: { path.append(.tripHistory) },
                    onDragClick: { path.append(.drag) },
                    onSetDemoMode: viewModel.setDemoMode,
                    onClearDtc: viewModel.clearDtc,
                    onTriggerC4: viewModel.triggerC4Mode,
                    onSetUnitSpeed: viewModel.setUnitSpeed,
                    onSetUnitTemp: viewModel.setUnitTemp,
                    onSetStealthMode: viewModel.setStealthMode,
                    onSetDspProfile: viewModel.setDspProfile,
                    onResetPeaks: viewModel.resetTripPeaks,
                    onTripShortClick: viewModel.startTripRecording,
                    onTripLongPress: viewModel.stopTripRecordingAndSave,
                    onSetShortClick: viewModel.toggleLapTimer,
                    onSetLongPress: viewModel.resetAll,
                    onTripSaved: { id in
                        viewModel.consumeSavedTripId()
                        path.append(.tripResult(id))
                    }
                )
                .toolbar(.hidden, for: .navigationBar)
                .navigationDestination(for: Route.self) { route in
                    destinationView(for: route)
                        .toolbar(.hidden, for: .navigationBar)
                }
            }

            if path.isEmpty {
                DynamicIslandCapsuleOverlay(
                    state: viewModel.state,
                    guardian: guardian,
                    onStartTrip: viewModel.startTripRecording,
                    onStopTrip: viewModel.stopTripRecordingAndSave,
                    onOpenTripHistory: { path.append(.tripHistory) }
                )
                .ignoresSafeArea(.all, edges: .top)
                .zIndex(50)
            }

            let showAutoOtaBanner = !viewModel.state.settings.demoMode &&
                viewModel.state.connectionState == .connected &&
                viewModel.state.reading.fwVersion > 0 &&
                viewModel.state.reading.fwVersion < BleUuids.bundledFwVersion &&
                !viewModel.otaPromptDismissed
            if showAutoOtaBanner || viewModel.otaUpdateState != .idle {
                AutoOtaPromptOverlay(
                    espFwVersion: viewModel.state.reading.fwVersion > 0 ? viewModel.state.reading.fwVersion : 10,
                    otaUpdateState: viewModel.otaUpdateState,
                    onStartBundledBleOta: viewModel.startBundledBleOta,
                    onDismiss: {
                        viewModel.dismissOtaPrompt()
                        viewModel.consumeOtaUpdateState()
                    }
                )
            }
        }
        .onAppear {
            notificationAccessGranted = mediaSessionReader.isAuthorized()
            if viewModel.state.settings.autoConnect {
                startConnectFlow()
            }
        }
        .onChange(of: viewModel.state.settings.wakeLock) { newValue in
            UIApplication.shared.isIdleTimerDisabled = newValue
        }
        .onChange(of: viewModel.state.settings.autoConnect) { newValue in
            if newValue { startConnectFlow() }
        }
    }

    @ViewBuilder
    private func destinationView(for route: Route) -> some View {
        switch route {
        case .settings:
            SettingsScreen(
                settings: viewModel.state.settings,
                connectionState: viewModel.state.connectionState,
                notificationAccessGranted: notificationAccessGranted,
                uploadState: viewModel.uploadState,
                onSetTheme: viewModel.setTheme,
                onSetBrandLogo: viewModel.setBrandLogo,
                onSetBleDeviceName: viewModel.setBleDeviceName,
                onSetUnitSpeed: viewModel.setUnitSpeed,
                onSetUnitTemp: viewModel.setUnitTemp,
                onSetSpeedWarnEnabled: viewModel.setSpeedWarnEnabled,
                onSetShiftWarnEnabled: viewModel.setShiftWarnEnabled,
                onSetRpmWarnVal: viewModel.setRpmWarnVal,
                onSetAutoConnect: viewModel.setAutoConnect,
                onSetWakeLock: viewModel.setWakeLock,
                onSetFullscreen: viewModel.setFullscreen,
                onSetDemoMode: viewModel.setDemoMode,
                onTriggerC4Mode: viewModel.triggerC4Mode,
                onSetAutoHideMusic: viewModel.setAutoHideMusic,
                onSetSoundBootMusic: viewModel.setSoundBootMusic,
                onSetSoundConnection: viewModel.setSoundConnection,
                onSetSoundShiftWarn: viewModel.setSoundShiftWarn,
                onSetSoundSpeedWarn: viewModel.setSoundSpeedWarn,
                onSetSoundEctWarn: viewModel.setSoundEctWarn,
                onSetSoundIgnitionWarn: viewModel.setSoundIgnitionWarn,
                onSelectBootTrack: viewModel.selectBootTrack,
                onSelectWarnTrack: viewModel.selectWarnTrack,
                onSetSpeakerVolume: viewModel.setSpeakerVolume,
                onUploadBootMusic: viewModel.uploadBootMusicFromUrl,
                onUseDefaultBootMusic: viewModel.useDefaultBootMusic,
                espFwVersion: viewModel.state.reading.fwVersion,
                wifiOtaActive: viewModel.state.reading.wifiOtaActive,
                otaUpdateState: viewModel.otaUpdateState,
                onStartBundledBleOta: viewModel.startBundledBleOta,
                onUploadCustomOtaFirmware: viewModel.uploadCustomOtaFirmwareFromUrl,
                onToggleWifiOta: viewModel.toggleWifiOta,
                onStartBundledWifiOta: viewModel.startBundledWifiOta,
                onDisconnect: viewModel.disconnectBle,
                onReconnect: startConnectFlow,
                isTripRecording: viewModel.state.isTripRecording,
                liveTripStats: viewModel.state.liveTripStats,
                onStartTrip: viewModel.startTripRecording,
                onStopTrip: viewModel.stopTripRecordingAndSave,
                onCancelTrip: viewModel.cancelTripRecording,
                onNavigateTripHistory: { path.append(.tripHistory) },
                onNavigateDiagnostics: { path.append(.diagnostics) },
                onNavigateLogs: { path.append(.logs) },
                onNavigateDrag: { path.append(.drag) },
                onClearAllTrips: viewModel.clearAllTrips,
                onOpenNotificationAccessSettings: requestMusicAuthorization,
                onBack: goBack
            )
        case .diagnostics:
            DiagnosticsScreen(
                reading: viewModel.state.reading,
                unitTemp: viewModel.state.settings.unitTemp,
                onBack: goBack,
                onClearDtc: viewModel.clearDtc,
                onNavigateLogs: { path.append(.logs) }
            )
        case .logs:
            LogViewerScreen(
                logs: viewModel.logs,
                reading: viewModel.state.reading,
                connectionState: viewModel.state.connectionState,
                logRawPackets: viewModel.logRawPackets,
                onSetLogRawPackets: viewModel.setLogRawPackets,
                onClearLogs: viewModel.clearLogs,
                onBack: goBack
            )
        case .drag:
            DragScreen(recorder: viewModel.dragRecorder, onBack: goBack)
        case .tripHistory:
            TripHistoryScreen(
                tripRepository: viewModel.tripRepository,
                isTripRecording: viewModel.state.isTripRecording,
                liveStats: viewModel.state.liveTripStats,
                onStartTrip: viewModel.startTripRecording,
                onStopTrip: viewModel.stopTripRecordingAndSave,
                onCancelTrip: viewModel.cancelTripRecording,
                onOpenTrip: { id in path.append(.tripResult(id)) },
                onBack: goBack
            )
        case .tripResult(let id):
            TripResultScreen(tripId: id, tripRepository: viewModel.tripRepository, onBack: goBack)
        }
    }

    private func goBack() {
        if !path.isEmpty { path.removeLast() }
    }

    private func startConnectFlow() {
        locationPermissionManager.requestWhenInUseIfNeeded()
        viewModel.connect()
    }

    private func requestMusicAuthorization() {
        mediaSessionReader.requestAuthorization { granted in
            notificationAccessGranted = granted
        }
    }
}

private struct DashboardContainerView: View {
    let state: DashboardUiState
    @ObservedObject var mediaSessionReader: MediaSessionReader
    let onSelClick: () -> Void
    let onConnectClick: () -> Void
    let onGearClick: () -> Void
    var onLogsClick: () -> Void = {}
    var onDiagnosticsClick: () -> Void = {}
    var onTripHistoryClick: () -> Void = {}
    var onDragClick: () -> Void = {}
    var onSetDemoMode: (Bool) -> Void = { _ in }
    var onClearDtc: () -> Void = {}
    var onTriggerC4: () -> Void = {}
    var onSetUnitSpeed: (String) -> Void = { _ in }
    var onSetUnitTemp: (String) -> Void = { _ in }
    var onSetStealthMode: (Bool) -> Void = { _ in }
    var onSetDspProfile: (Int) -> Void = { _ in }
    var onResetPeaks: () -> Void = {}
    let onTripShortClick: () -> Void
    let onTripLongPress: () -> Void
    let onSetShortClick: () -> Void
    let onSetLongPress: () -> Void
    let onTripSaved: (String) -> Void

    var body: some View {
        Group {
            switch state.settings.theme {
            case "portrait", "landscape":
                StealthPortraitDashboardScreen(
                    state: state,
                    initialMode: state.settings.theme == "landscape" ? "landscape" : "portrait",
                    onConnectClick: onConnectClick,
                    onGearClick: onGearClick,
                    onLogsClick: onLogsClick,
                    onDiagnosticsClick: onDiagnosticsClick,
                    onTripHistoryClick: onTripHistoryClick,
                    onDragClick: onDragClick,
                    onTripShortClick: onTripShortClick,
                    onTripLongPress: onTripLongPress,
                    onSetDemoMode: onSetDemoMode,
                    onClearDtc: onClearDtc,
                    onTriggerC4: onTriggerC4,
                    onSetUnitSpeed: onSetUnitSpeed,
                    onSetUnitTemp: onSetUnitTemp,
                    onSetStealthMode: onSetStealthMode,
                    onSetDspProfile: onSetDspProfile,
                    onResetPeaks: onResetPeaks,
                    onTripSaved: onTripSaved
                )
            case "cyber":
                CyberDashboardScreen(
                    state: state,
                    mediaSessionReader: mediaSessionReader,
                    onConnectClick: onConnectClick,
                    onGearClick: onGearClick,
                    onTripShortClick: onTripShortClick,
                    onTripLongPress: onTripLongPress,
                    onTripSaved: onTripSaved
                )
            case "airblade":
                AirBladeDashboardScreen(
                    state: state,
                    mediaSessionReader: mediaSessionReader,
                    onConnectClick: onConnectClick,
                    onGearClick: onGearClick,
                    onTripShortClick: onTripShortClick,
                    onTripLongPress: onTripLongPress,
                    onTripSaved: onTripSaved
                )
            case "superbike":
                SuperbikeDashboardScreen(
                    state: state,
                    mediaSessionReader: mediaSessionReader,
                    onConnectClick: onConnectClick,
                    onGearClick: onGearClick,
                    onTripShortClick: onTripShortClick,
                    onTripLongPress: onTripLongPress,
                    onTripSaved: onTripSaved
                )
            case "daily":
                DailyDashboardScreen(
                    state: state,
                    mediaSessionReader: mediaSessionReader,
                    onConnectClick: onConnectClick,
                    onGearClick: onGearClick,
                    onTripShortClick: onTripShortClick,
                    onTripLongPress: onTripLongPress,
                    onTripSaved: onTripSaved
                )
            case "classic":
                ClassicDashboardScreen(
                    state: state,
                    mediaSessionReader: mediaSessionReader,
                    onConnectClick: onConnectClick,
                    onGearClick: onGearClick,
                    onTripShortClick: onTripShortClick,
                    onTripLongPress: onTripLongPress,
                    onTripSaved: onTripSaved
                )
            case "crazy":
                CrazyDashboardScreen(
                    state: state,
                    mediaSessionReader: mediaSessionReader,
                    onConnectClick: onConnectClick,
                    onGearClick: onGearClick,
                    onTripShortClick: onTripShortClick,
                    onTripLongPress: onTripLongPress,
                    onTripSaved: onTripSaved
                )
            default:
                DashboardScreen(
                    state: state,
                    mediaSessionReader: mediaSessionReader,
                    onSelClick: onSelClick,
                    onConnectClick: onConnectClick,
                    onGearClick: onGearClick,
                    onTripShortClick: onTripShortClick,
                    onTripLongPress: onTripLongPress,
                    onSetShortClick: onSetShortClick,
                    onSetLongPress: onSetLongPress,
                    onTripSaved: onTripSaved
                )
            }
        }
    }
}

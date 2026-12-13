import SwiftUI
import UniformTypeIdentifiers

struct SettingsScreen: View {
    let settings: AppSettings
    let connectionState: BleConnectionState
    let notificationAccessGranted: Bool
    var uploadState: AudioUploadState = .idle
    let onSetTheme: (String) -> Void
    var onSetBrandLogo: (String) -> Void = { _ in }
    var onSetBleDeviceName: (String) -> Void = { _ in }
    let onSetUnitSpeed: (String) -> Void
    let onSetUnitTemp: (String) -> Void
    let onSetSpeedWarnEnabled: (Bool) -> Void
    let onSetShiftWarnEnabled: (Bool) -> Void
    let onSetRpmWarnVal: (Int) -> Void
    let onSetAutoConnect: (Bool) -> Void
    let onSetWakeLock: (Bool) -> Void
    let onSetFullscreen: (Bool) -> Void
    let onSetDemoMode: (Bool) -> Void
    let onTriggerC4Mode: () -> Void
    var espFwVersion: Int = 0
    var wifiOtaActive: Bool = false
    var otaUpdateState: OtaUpdateState = .idle
    var onStartBundledBleOta: () -> Void = {}
    var onUploadCustomOtaFirmware: (URL) -> Void = { _ in }
    var onToggleWifiOta: (Bool?) -> Void = { _ in }
    var onStartBundledWifiOta: () -> Void = {}
    let onDisconnect: () -> Void
    let onReconnect: () -> Void
    var isTripRecording: Bool = false
    var liveTripStats: LiveTripStats = LiveTripStats()
    var onStartTrip: () -> Void = {}
    var onStopTrip: () -> Void = {}
    var onCancelTrip: () -> Void = {}
    let onNavigateTripHistory: () -> Void
    let onNavigateDiagnostics: () -> Void
    var onNavigateLogs: () -> Void = {}
    var onNavigateDrag: () -> Void = {}
    let onClearAllTrips: () -> Void
    let onOpenNotificationAccessSettings: () -> Void
    let onBack: () -> Void

    @State private var confirmClear = false
    @State private var tab = 0
    @State private var showFileImporter = false
    @State private var showOtaFileImporter = false

    var body: some View {
        VStack(spacing: 0) {
            VStack(spacing: 12) {
                ScreenHeader(title: "Cài đặt", onBack: onBack)
                SegmentedTabBar(selected: tab, onSelect: { tab = $0 })
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .padding(.bottom, 12)
            .background(Color.dashBackground)

            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    switch tab {
                    case 0:
                        GeneralTab(
                            settings: settings,
                            connectionState: connectionState,
                            onSetTheme: onSetTheme,
                            onSetBrandLogo: onSetBrandLogo,
                            onSetBleDeviceName: onSetBleDeviceName,
                            onSetUnitSpeed: onSetUnitSpeed,
                            onSetUnitTemp: onSetUnitTemp,
                            onSetSpeedWarnEnabled: onSetSpeedWarnEnabled,
                            onSetShiftWarnEnabled: onSetShiftWarnEnabled,
                            onSetRpmWarnVal: onSetRpmWarnVal,
                            onSetAutoConnect: onSetAutoConnect,
                            onSetWakeLock: onSetWakeLock,
                            onSetFullscreen: onSetFullscreen,
                            espFwVersion: espFwVersion,
                            wifiOtaActive: wifiOtaActive,
                            otaUpdateState: otaUpdateState,
                            onStartBundledBleOta: onStartBundledBleOta,
                            onPickCustomOtaFile: { showOtaFileImporter = true },
                            onToggleWifiOta: onToggleWifiOta,
                            onStartBundledWifiOta: onStartBundledWifiOta,
                            onDisconnect: onDisconnect,
                            onReconnect: onReconnect,
                            onNavigateDiagnostics: onNavigateDiagnostics,
                            onNavigateLogs: onNavigateLogs,
                            onNavigateDrag: onNavigateDrag
                        )
                    case 1:
                        SoundTab(
                            settings: settings,
                            connectionState: connectionState,
                            uploadState: uploadState,
                            onSetSoundBootMusic: onSetSoundBootMusicCompat,
                            onSelectBootTrack: onSelectBootTrackCompat,
                            onSelectWarnTrack: onSelectWarnTrackCompat,
                            onSetSpeakerVolume: onSetSpeakerVolumeCompat,
                            onSetSoundConnection: onSetSoundConnectionCompat,
                            onSetSoundShiftWarn: onSetSoundShiftWarnCompat,
                            onSetSoundSpeedWarn: onSetSoundSpeedWarnCompat,
                            onSetSoundEctWarn: onSetSoundEctWarnCompat,
                            onSetSoundIgnitionWarn: onSetSoundIgnitionWarnCompat,
                            onPickBootMusicFile: { showFileImporter = true },
                            onUseDefaultBootMusic: onUseDefaultBootMusic
                        )
                    case 2:
                        TripTab(
                            isTripRecording: isTripRecording,
                            liveTripStats: liveTripStats,
                            onStartTrip: onStartTrip,
                            onStopTrip: onStopTrip,
                            onCancelTrip: onCancelTrip,
                            confirmClear: confirmClear,
                            onNavigateTripHistory: onNavigateTripHistory,
                            onClearAllTrips: {
                                if confirmClear {
                                    onClearAllTrips()
                                    confirmClear = false
                                } else {
                                    confirmClear = true
                                }
                            }
                        )
                    default:
                        MusicTab(
                            autoHideMusic: settings.autoHideMusic,
                            onSetAutoHideMusic: onSetAutoHideMusic,
                            notificationAccessGranted: notificationAccessGranted,
                            onOpenNotificationAccessSettings: onOpenNotificationAccessSettings
                        )
                    }

                    Text("Honda Air Blade 125 · ISO 14230-4 K-Line · v3.0")
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 12))
                        .frame(maxWidth: .infinity, alignment: .center)
                        .padding(.top, 24)
                        .padding(.bottom, 16)
                }
                .padding(.horizontal, 16)
                .padding(.top, 4)
            }
        }
        .dashboardBackground()
        .fileImporter(
            isPresented: $showFileImporter,
            allowedContentTypes: [.audio, .wav],
            allowsMultipleSelection: false
        ) { result in
            if case .success(let urls) = result, let url = urls.first {
                onUploadBootMusic(url)
            }
        }
        .fileImporter(
            isPresented: $showOtaFileImporter,
            allowedContentTypes: [.data, .item],
            allowsMultipleSelection: false
        ) { result in
            if case .success(let urls) = result, let url = urls.first {
                onUploadCustomOtaFirmware(url)
            }
        }
    }

    // Forward stored closure properties cleanly into child structs
    private var onSetSoundBootMusicCompat: (Bool) -> Void { onSetSoundBootMusic }
    private var onSetSoundConnectionCompat: (Bool) -> Void { onSetSoundConnection }
    private var onSetSoundShiftWarnCompat: (Bool) -> Void { onSetSoundShiftWarn }
    private var onSetSoundSpeedWarnCompat: (Bool) -> Void { onSetSoundSpeedWarn }
    private var onSetSoundEctWarnCompat: (Bool) -> Void { onSetSoundEctWarn }
    private var onSetSoundIgnitionWarnCompat: (Bool) -> Void { onSetSoundIgnitionWarn }
    private var onSelectBootTrackCompat: (Int, String) -> Void { onSelectBootTrack }
    private var onSelectWarnTrackCompat: (Int, String) -> Void { onSelectWarnTrack }
    private var onSetSpeakerVolumeCompat: (Int, String) -> Void { onSetSpeakerVolume }
}

private struct SegmentedTabBar: View {
    let selected: Int
    let onSelect: (Int) -> Void
    private let labels = ["Chung", "Âm thanh", "Hành trình", "Nhạc"]

    var body: some View {
        HStack(spacing: 4) {
            ForEach(labels.indices, id: \.self) { index in
                let active = selected == index
                Button(action: { onSelect(index) }) {
                    Text(labels[index])
                        .font(.system(size: 13, weight: active ? .semibold : .medium))
                        .foregroundColor(active ? .white : .dashTextSecondary)
                        .lineLimit(1)
                        .minimumScaleFactor(0.8)
                        .frame(maxWidth: .infinity)
                        .frame(height: 36)
                        .background(active ? Color.dashSurfaceRaised : Color.clear)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(4)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 11).stroke(Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 11))
    }
}

private struct GeneralTab: View {
    let settings: AppSettings
    let connectionState: BleConnectionState
    let onSetTheme: (String) -> Void
    let onSetBrandLogo: (String) -> Void
    let onSetBleDeviceName: (String) -> Void
    let onSetUnitSpeed: (String) -> Void
    let onSetUnitTemp: (String) -> Void
    let onSetSpeedWarnEnabled: (Bool) -> Void
    let onSetShiftWarnEnabled: (Bool) -> Void
    let onSetRpmWarnVal: (Int) -> Void
    let onSetAutoConnect: (Bool) -> Void
    let onSetWakeLock: (Bool) -> Void
    let onSetFullscreen: (Bool) -> Void
    let espFwVersion: Int
    let wifiOtaActive: Bool
    let otaUpdateState: OtaUpdateState
    let onStartBundledBleOta: () -> Void
    let onPickCustomOtaFile: () -> Void
    let onToggleWifiOta: (Bool?) -> Void
    let onStartBundledWifiOta: () -> Void
    let onDisconnect: () -> Void
    let onReconnect: () -> Void
    let onNavigateDiagnostics: () -> Void
    let onNavigateLogs: () -> Void
    let onNavigateDrag: () -> Void

    @State private var bleNameDraft: String = ""

    private var statusInfo: (String, Color, String) {
        switch connectionState {
        case .connected: return ("Đã kết nối ECU", .dashGreen, "checkmark.circle.fill")
        case .connecting, .scanning: return ("Đang kết nối...", .dashAmber, "dot.radiowaves.left.and.right")
        default: return ("Chưa kết nối", .dashTextSecondary, "antenna.radiowaves.left.and.right.slash")
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            SectionTitle("Kết nối Bluetooth")
            BluetoothHero(
                bleName: settings.bleDeviceName,
                statusText: statusInfo.0,
                statusColor: statusInfo.1,
                systemImage: statusInfo.2,
                onReconnect: onReconnect,
                onDisconnect: onDisconnect
            )

            GroupCard {
                ToggleRow(
                    symbol: "arrow.triangle.2.circlepath",
                    color: .dashCyan,
                    label: "Tự động kết nối",
                    desc: "Tự quét \(settings.bleDeviceName) khi mở app",
                    checked: settings.autoConnect,
                    onCheckedChange: onSetAutoConnect
                )
                DashDivider()
                VStack(alignment: .leading, spacing: 8) {
                    Text("Tên thiết bị Bluetooth (ESP32-S3)")
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 12, weight: .medium))
                    HStack(spacing: 8) {
                        TextField("Nhập tên thiết bị...", text: $bleNameDraft)
                            .foregroundColor(.white)
                            .font(.system(size: 14))
                            .padding(.horizontal, 12)
                            .frame(height: 40)
                            .background(Color.black.opacity(0.3))
                            .overlay(RoundedRectangle(cornerRadius: 9).stroke(Color.dashCardBorder, lineWidth: 1))
                            .clipShape(RoundedRectangle(cornerRadius: 9))
                        Button(action: {
                            let target = bleNameDraft.trimmingCharacters(in: .whitespacesAndNewlines)
                            if !target.isEmpty { onSetBleDeviceName(target) }
                        }) {
                            Text("Lưu tên")
                                .foregroundColor(.white)
                                .font(.system(size: 13, weight: .semibold))
                                .padding(.horizontal, 14)
                                .frame(height: 40)
                                .background(Color.dashCyan.opacity(0.22))
                                .overlay(RoundedRectangle(cornerRadius: 9).stroke(Color.dashCyan.opacity(0.5), lineWidth: 1))
                                .clipShape(RoundedRectangle(cornerRadius: 9))
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 12)
                .onAppear {
                    if bleNameDraft.isEmpty { bleNameDraft = settings.bleDeviceName }
                }
            }
            .padding(.top, 10)

            let espVerText: String = {
                guard connectionState == .connected else { return "Chưa kết nối" }
                return espFwVersion > 0 ? "v\(espFwVersion / 10).\(espFwVersion % 10)" : "v1.0"
            }()
            let bundledVerText = "v\(BleUuids.bundledFwVersion / 10).\(BleUuids.bundledFwVersion % 10)"
            let needsUpdate = (connectionState == .connected && espFwVersion > 0 && espFwVersion < BleUuids.bundledFwVersion)
            let isOtaBusy: Bool = {
                if case .uploading = otaUpdateState { return true }
                return false
            }()

            SectionTitle("Cập nhật Firmware ESP32-S3")
            GroupCard {
                VStack(alignment: .leading, spacing: 10) {
                    InfoPairRow(label: "Firmware hiện tại", value: needsUpdate ? "\(espVerText) (Cũ)" : espVerText, color: needsUpdate ? .dashAmber : .dashGreen)
                    InfoPairRow(label: "Phiên bản trong App", value: bundledVerText, color: .dashCyan)
                    InfoPairRow(label: "Wi-Fi Web OTA", value: wifiOtaActive ? "Đang bật (192.168.4.1)" : "Đang tắt", color: wifiOtaActive ? .dashGreen : .dashTextSecondary)

                    switch otaUpdateState {
                    case .uploading(let progress, let method):
                        VStack(alignment: .leading, spacing: 6) {
                            GeometryReader { geo in
                                ZStack(alignment: .leading) {
                                    RoundedRectangle(cornerRadius: 99).fill(Color.white.opacity(0.08))
                                    RoundedRectangle(cornerRadius: 99).fill(Color.dashCyan)
                                        .frame(width: max(8, geo.size.width * CGFloat(min(max(progress, 0.02), 1.0))))
                                }
                            }
                            .frame(height: 8)
                            Text("Đang nạp qua \(method): \(Int(min(max(progress * 100, 0), 100)))%")
                                .foregroundColor(.dashCyan)
                                .font(.system(size: 12, weight: .semibold))
                        }
                    case .success:
                        Text("Cập nhật hoàn tất. Mạch đang khởi động lại.")
                            .foregroundColor(.dashGreen)
                            .font(.system(size: 12, weight: .semibold))
                    case .error(let msg):
                        Text(msg).foregroundColor(.dashRed).font(.system(size: 12))
                    case .idle:
                        EmptyView()
                    }

                    ActionPillButton(title: "Nạp \(bundledVerText) qua Bluetooth", accent: needsUpdate ? .dashAmber : .dashCyan) {
                        if !isOtaBusy { onStartBundledBleOta() }
                    }

                    HStack(spacing: 8) {
                        ActionPillButton(title: "Chọn file .bin", accent: .white) {
                            if !isOtaBusy { onPickCustomOtaFile() }
                        }
                        ActionPillButton(title: wifiOtaActive ? "Tắt Wi-Fi OTA" : "Bật Wi-Fi OTA", accent: wifiOtaActive ? .dashGreen : .dashAmber) {
                            if !isOtaBusy { onToggleWifiOta(nil) }
                        }
                    }

                    ActionPillButton(title: "Nạp nhanh qua Wi-Fi (HONDA_AB125_OTA)", accent: .dashGreen) {
                        if !isOtaBusy { onStartBundledWifiOta() }
                    }
                }
                .padding(14)
            }

            SectionTitle("Giao diện & Đơn vị")
            GroupCard {
                VStack(spacing: 8) {
                    HStack(spacing: 8) {
                        ChoiceChip(label: "Cockpit Dọc", selected: settings.theme == "portrait") { onSetTheme("portrait") }
                        ChoiceChip(label: "Cockpit Ngang", selected: settings.theme == "landscape") { onSetTheme("landscape") }
                    }
                    HStack(spacing: 8) {
                        ChoiceChip(label: "km/h", selected: settings.unitSpeed == "kmh") { onSetUnitSpeed("kmh") }
                        ChoiceChip(label: "mph", selected: settings.unitSpeed == "mph") { onSetUnitSpeed("mph") }
                        ChoiceChip(label: "°C", selected: settings.unitTemp == "c") { onSetUnitTemp("c") }
                        ChoiceChip(label: "°F", selected: settings.unitTemp == "f") { onSetUnitTemp("f") }
                    }
                }
                .padding(12)
            }

            SectionTitle("Cảnh báo vận hành")
            GroupCard {
                ToggleRow(symbol: "exclamationmark.triangle", color: .dashRed, label: "Cảnh báo quá tốc", desc: "Theo giới hạn tốc độ GPS", checked: settings.speedWarnEnabled, onCheckedChange: onSetSpeedWarnEnabled)
                DashDivider()
                ToggleRow(symbol: "gauge.with.needle", color: .dashAmber, label: "Cảnh báo Shift Light", desc: "Nháy viền đỏ khi đạt ngưỡng tua máy", checked: settings.shiftWarnEnabled, onCheckedChange: onSetShiftWarnEnabled)
                if settings.shiftWarnEnabled {
                    DashDivider()
                    HStack {
                        IconBadge(symbol: "flame.fill", color: .dashAmber)
                        Text("Ngưỡng Shift Light")
                            .foregroundColor(.white)
                            .font(.system(size: 14, weight: .medium))
                            .padding(.leading, 10)
                        Spacer()
                        StepperButton(text: "−") { onSetRpmWarnVal(min(max(settings.rpmWarnVal - 1, 4), 16)) }
                        Text("\(settings.rpmWarnVal).000")
                            .foregroundColor(.white)
                            .font(.system(size: 14, weight: .bold).monospacedDigit())
                            .frame(minWidth: 52)
                        StepperButton(text: "+") { onSetRpmWarnVal(min(max(settings.rpmWarnVal + 1, 4), 16)) }
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
                }
            }

            SectionTitle("Chẩn đoán & Màn hình")
            GroupCard {
                NavRow(symbol: "waveform.path.ecg", color: .dashRed, label: "Chẩn đoán ECU K-Line", desc: "Thông số cảm biến & xóa mã lỗi DTC", onClick: onNavigateDiagnostics)
                DashDivider()
                NavRow(symbol: "stopwatch", color: .dashCyan, label: "Đo gia tốc", desc: "Bấm giờ 0–40, 0–60 km/h và 100m", onClick: onNavigateDrag)
                DashDivider()
                NavRow(symbol: "doc.text", color: .dashGreen, label: "Nhật ký hệ thống", desc: "Theo dõi gói BLE, K-Line và khung HEX", onClick: onNavigateLogs)
                DashDivider()
                ToggleRow(symbol: "sun.max", color: .dashCyan, label: "Giữ sáng màn hình", desc: nil, checked: settings.wakeLock, onCheckedChange: onSetWakeLock)
                DashDivider()
                ToggleRow(symbol: "arrow.up.left.and.arrow.down.right", color: .dashCyan, label: "Toàn màn hình", desc: nil, checked: settings.fullscreen, onCheckedChange: onSetFullscreen)
            }
        }
    }
}

private struct SoundTab: View {
    let settings: AppSettings
    let connectionState: BleConnectionState
    let uploadState: AudioUploadState
    let onSetSoundBootMusic: (Bool) -> Void
    let onSelectBootTrack: (Int, String) -> Void
    let onSelectWarnTrack: (Int, String) -> Void
    let onSetSpeakerVolume: (Int, String) -> Void
    let onSetSoundConnection: (Bool) -> Void
    let onSetSoundShiftWarn: (Bool) -> Void
    let onSetSoundSpeedWarn: (Bool) -> Void
    let onSetSoundEctWarn: (Bool) -> Void
    let onSetSoundIgnitionWarn: (Bool) -> Void
    let onPickBootMusicFile: () -> Void
    let onUseDefaultBootMusic: () -> Void

    private var selectedBootTrack: Int { settings.bootTrackId }
    private var selectedWarnTrack: Int { settings.warnTrackId }
    private var selectedVolIdx: Int { settings.speakerVolIdx }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            SectionTitle("Nhạc khởi động xe (24 kHz)")
            GroupCard {
                UniformTrackRow(
                    symbol: "waveform",
                    accent: .dashCyan,
                    title: "Okaerinasai (Anime)",
                    subtitle: "Giọng nữ Nhật 24 kHz + 2 tiếng bíp chào",
                    selected: settings.soundBootMusic && selectedBootTrack == 0
                ) { onSelectBootTrack(0, "#6 Okaerinasai") }
                DashDivider()
                UniformTrackRow(
                    symbol: "airplane.departure",
                    accent: .dashGreen,
                    title: "Gundam Cockpit Online",
                    subtitle: "Âm hiệu buồng lái chiến đấu 24 kHz",
                    selected: settings.soundBootMusic && selectedBootTrack == 1
                ) { onSelectBootTrack(1, "#7 Gundam") }
                DashDivider()
                UniformTrackRow(
                    symbol: "mic.fill",
                    accent: .dashAmber,
                    title: "Độ Mixi Chào Anh Em",
                    subtitle: "Âm thanh hiệu chỉnh 24 kHz",
                    selected: settings.soundBootMusic && selectedBootTrack == 2
                ) { onSelectBootTrack(2, "#12 Độ Mixi") }
                DashDivider()
                UniformTrackRow(
                    symbol: "speaker.slash",
                    accent: .dashRed,
                    title: "Tắt nhạc khởi động",
                    subtitle: "Im lặng khi bật khóa điện",
                    selected: !settings.soundBootMusic || selectedBootTrack == 255
                ) { onSelectBootTrack(255, "Tắt nhạc khởi động") }
            }

            SectionTitle("Cảnh báo quên tắt khóa")
            GroupCard {
                UniformTrackRow(
                    symbol: "bell.badge",
                    accent: .dashRed,
                    title: "Giọng nhắc Tiếng Việt (#9)",
                    subtitle: "Cảnh báo giọng nói 24 kHz + còi HXD",
                    selected: settings.soundIgnitionWarn && selectedWarnTrack == 3
                ) { onSelectWarnTrack(3, "#9 Tiếng Việt") }
                DashDivider()
                UniformTrackRow(
                    symbol: "bell.and.waves.left.and.right",
                    accent: .dashAmber,
                    title: "Giọng nhắc Tiếng Nhật (#11)",
                    subtitle: "Cảnh báo giọng Nhật 24 kHz + còi HXD",
                    selected: settings.soundIgnitionWarn && selectedWarnTrack == 4
                ) { onSelectWarnTrack(4, "#11 Tiếng Nhật") }
                DashDivider()
                UniformTrackRow(
                    symbol: "key.radiowaves.forward",
                    accent: .dashCyan,
                    title: "Chỉ bíp còi Smartkey",
                    subtitle: "2 tiếng bíp ngắn 45 ms lịch sự, tắt loa ngoài",
                    selected: settings.soundIgnitionWarn && selectedWarnTrack == 5
                ) { onSelectWarnTrack(5, "Chỉ bíp Smartkey") }
                DashDivider()
                UniformTrackRow(
                    symbol: "bell.slash",
                    accent: .dashRed,
                    title: "Tắt cảnh báo quên khóa",
                    subtitle: "Không phát giọng nhắc hay tiếng còi",
                    selected: !settings.soundIgnitionWarn || selectedWarnTrack == 255
                ) { onSelectWarnTrack(255, "Tắt cảnh báo") }
            }

            SectionTitle("Âm lượng loa MAX98357A")
            GroupCard {
                HStack(spacing: 4) {
                    ChoiceChip(label: "Tắt", selected: selectedVolIdx == 4) { onSetSpeakerVolume(4, "0% Tắt") }
                    ChoiceChip(label: "50%", selected: selectedVolIdx == 3) { onSetSpeakerVolume(3, "50%") }
                    ChoiceChip(label: "100%", selected: selectedVolIdx == 2) { onSetSpeakerVolume(2, "100%") }
                    ChoiceChip(label: "135%", selected: selectedVolIdx == 0) { onSetSpeakerVolume(0, "135%") }
                    ChoiceChip(label: "200%", selected: selectedVolIdx == 1) { onSetSpeakerVolume(1, "200%") }
                }
                .padding(8)
            }

            SectionTitle("Sự kiện âm báo")
            GroupCard {
                ToggleRow(symbol: "music.note", color: .dashCyan, label: "Nhạc chào mở máy", desc: "Phát khi bật khóa xe", checked: settings.soundBootMusic, onCheckedChange: onSetSoundBootMusic)
                DashDivider()
                ToggleRow(symbol: "antenna.radiowaves.left.and.right", color: .dashGreen, label: "Âm báo kết nối BLE", desc: "Bíp khi ghép nối hoặc ngắt", checked: settings.soundConnection, onCheckedChange: onSetSoundConnection)
                DashDivider()
                ToggleRow(symbol: "gauge.with.needle", color: .dashAmber, label: "Báo ngưỡng vòng tua", desc: "Bíp khi chạm ngưỡng Shift Light", checked: settings.soundShiftWarn, onCheckedChange: onSetSoundShiftWarn)
                DashDivider()
                ToggleRow(symbol: "speedometer", color: .dashRed, label: "Báo quá tốc độ", desc: "Bíp khi vượt ngưỡng km/h", checked: settings.soundSpeedWarn, onCheckedChange: onSetSoundSpeedWarn)
                DashDivider()
                ToggleRow(symbol: "thermometer.high", color: .dashRed, label: "Báo quá nhiệt nước mát", desc: "Bíp khẩn cấp khi nhiệt >= 105°C", checked: settings.soundEctWarn, onCheckedChange: onSetSoundEctWarn)
                DashDivider()
                ToggleRow(symbol: "key", color: .dashAmber, label: "Báo quên tắt khóa", desc: "Nhắc khi dừng xe quên vặn OFF", checked: settings.soundIgnitionWarn, onCheckedChange: onSetSoundIgnitionWarn)
            }

            SectionTitle("Nạp file WAV tùy chỉnh")
            GroupCard {
                let connected = connectionState == .connected
                let busy: Bool = {
                    if case .uploading = uploadState { return true }
                    return false
                }()
                let statusDesc: String = {
                    switch uploadState {
                    case .idle: return connected ? "Hỗ trợ WAV 16/24 kHz 16-bit" : "Cần kết nối BLE trước"
                    case .uploading(let pct): return "Đang truyền: \(Int(pct * 100))%"
                    case .done: return "Đã nạp xong"
                    case .error(let msg): return "Lỗi: \(msg)"
                    }
                }()
                NavRow(symbol: "square.and.arrow.up", color: connected ? .dashCyan : .dashTextSecondary, label: "Chọn file WAV nạp qua BLE", desc: statusDesc) {
                    if connected && !busy { onPickBootMusicFile() }
                }
                DashDivider()
                NavRow(symbol: "arrow.counterclockwise", color: .dashAmber, label: "Khôi phục nhạc mặc định", desc: "Dùng bộ 5 nhạc trong bộ nhớ ESP32-S3") {
                    if connected && !busy { onUseDefaultBootMusic() }
                }
            }
        }
    }
}

private struct TripTab: View {
    let isTripRecording: Bool
    let liveTripStats: LiveTripStats
    let onStartTrip: () -> Void
    let onStopTrip: () -> Void
    let onCancelTrip: () -> Void
    let confirmClear: Bool
    let onNavigateTripHistory: () -> Void
    let onClearAllTrips: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            SectionTitle("Ghi hành trình trực tiếp")
            GroupCard {
                if isTripRecording {
                    NavRow(
                        symbol: "stop.circle.fill",
                        color: .dashRed,
                        label: "Dừng và lưu hành trình",
                        desc: String(format: "%.2f km · Đỉnh %d km/h", liveTripStats.distanceKm, Int(liveTripStats.maxSpeedGpsKmh)),
                        labelColor: .dashRed,
                        onClick: onStopTrip
                    )
                    DashDivider()
                    NavRow(symbol: "xmark.circle", color: .dashAmber, label: "Hủy lượt ghi hiện tại", desc: "Dừng mà không lưu vào lịch sử", onClick: onCancelTrip)
                } else {
                    NavRow(symbol: "record.circle", color: .dashGreen, label: "Bắt đầu ghi hành trình mới", desc: "Ghi lộ trình GPS và dữ liệu ECU", labelColor: .dashGreen, onClick: onStartTrip)
                }
            }

            SectionTitle("Quản lý lịch sử")
            GroupCard {
                NavRow(symbol: "map", color: .dashCyan, label: "Lịch sử hành trình", desc: "Xem bản đồ và thống kê các chuyến đi", onClick: onNavigateTripHistory)
                DashDivider()
                NavRow(
                    symbol: "trash",
                    color: .dashRed,
                    label: "Xóa toàn bộ lịch sử",
                    desc: confirmClear ? "Chạm lần nữa để xác nhận xóa" : "Xóa dữ liệu chuyến đi khỏi bộ nhớ máy",
                    labelColor: .dashRed,
                    onClick: onClearAllTrips
                )
            }
        }
    }
}

private struct MusicTab: View {
    let autoHideMusic: Bool
    let onSetAutoHideMusic: (Bool) -> Void
    let notificationAccessGranted: Bool
    let onOpenNotificationAccessSettings: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            SectionTitle("Trình phát nhạc")
            GroupCard {
                ToggleRow(symbol: "music.note.list", color: .dashCyan, label: "Tự động ẩn", desc: "Ẩn tiện ích khi không phát nhạc", checked: autoHideMusic, onCheckedChange: onSetAutoHideMusic)
                DashDivider()
                NavRow(
                    symbol: notificationAccessGranted ? "checkmark.shield.fill" : "exclamationmark.shield",
                    color: notificationAccessGranted ? .dashGreen : .dashRed,
                    label: "Quyền truy cập thư viện nhạc",
                    desc: notificationAccessGranted ? "Đã cấp quyền" : "Chạm để cấp quyền hiển thị bài hát",
                    onClick: onOpenNotificationAccessSettings
                )
            }
        }
    }
}

// MARK: - Shared Commercial UI Primitives

private struct BluetoothHero: View {
    var bleName: String
    let statusText: String
    let statusColor: Color
    let systemImage: String
    let onReconnect: () -> Void
    let onDisconnect: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 12) {
                IconBadge(symbol: systemImage, color: statusColor, size: 42)
                VStack(alignment: .leading, spacing: 2) {
                    Text(bleName)
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 12, weight: .medium))
                    Text(statusText)
                        .foregroundColor(statusColor)
                        .font(.system(size: 16, weight: .bold))
                }
                Spacer()
            }
            .padding(14)

            DashDivider()

            HStack(spacing: 0) {
                Button(action: onReconnect) {
                    Text("Kết nối lại")
                        .foregroundColor(.dashCyan)
                        .font(.system(size: 14, weight: .semibold))
                        .frame(maxWidth: .infinity)
                        .frame(height: 44)
                }
                .buttonStyle(.plain)

                Rectangle().fill(Color.dashDivider).frame(width: 1, height: 44)

                Button(action: onDisconnect) {
                    Text("Ngắt kết nối")
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 14, weight: .semibold))
                        .frame(maxWidth: .infinity)
                        .frame(height: 44)
                }
                .buttonStyle(.plain)
            }
        }
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }
}

private struct GroupCard<Content: View>: View {
    let content: Content
    init(@ViewBuilder content: () -> Content) { self.content = content() }

    var body: some View {
        VStack(spacing: 0) { content }
            .background(Color.dashCardBackground)
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 14))
    }
}

private struct DashDivider: View {
    var body: some View { Rectangle().fill(Color.dashDivider).frame(height: 1) }
}

private struct SectionTitle: View {
    let text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text)
            .foregroundColor(.dashTextSecondary)
            .font(.system(size: 13, weight: .semibold))
            .padding(.top, 20)
            .padding(.bottom, 8)
            .padding(.leading, 4)
    }
}

private struct IconBadge: View {
    let symbol: String
    let color: Color
    var size: CGFloat = 34

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: 9).fill(color.opacity(0.14))
            Image(systemName: symbol)
                .font(.system(size: size * 0.44, weight: .semibold))
                .foregroundColor(color)
        }
        .frame(width: size, height: size)
    }
}

private struct UniformTrackRow: View {
    let symbol: String
    let accent: Color
    let title: String
    let subtitle: String
    let selected: Bool
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 12) {
                IconBadge(symbol: symbol, color: selected ? accent : .dashTextSecondary, size: 36)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .foregroundColor(selected ? .white : .white.opacity(0.9))
                        .font(.system(size: 14, weight: .semibold))
                        .lineLimit(1)
                    Text(subtitle)
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 12))
                        .lineLimit(1)
                }
                Spacer(minLength: 8)
                Image(systemName: selected ? "checkmark.circle.fill" : "play.circle")
                    .font(.system(size: 19, weight: .medium))
                    .foregroundColor(selected ? accent : .dashTextSecondary)
            }
            .padding(.horizontal, 14)
            .frame(height: 64)
            .background(selected ? accent.opacity(0.10) : Color.clear)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private struct ToggleRow: View {
    let symbol: String
    let color: Color
    let label: String
    let desc: String?
    let checked: Bool
    let onCheckedChange: (Bool) -> Void

    var body: some View {
        HStack(spacing: 12) {
            IconBadge(symbol: symbol, color: color)
            VStack(alignment: .leading, spacing: 2) {
                Text(label).foregroundColor(.white).font(.system(size: 14, weight: .medium))
                if let desc {
                    Text(desc).foregroundColor(.dashTextSecondary).font(.system(size: 12)).lineLimit(2)
                }
            }
            Spacer(minLength: 8)
            Toggle("", isOn: Binding(get: { checked }, set: onCheckedChange))
                .labelsHidden()
                .tint(.dashCyan)
        }
        .padding(.horizontal, 14)
        .frame(minHeight: 56)
        .padding(.vertical, 6)
    }
}

private struct NavRow: View {
    let symbol: String
    let color: Color
    let label: String
    let desc: String?
    var labelColor: Color = .white
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 12) {
                IconBadge(symbol: symbol, color: color)
                VStack(alignment: .leading, spacing: 2) {
                    Text(label).foregroundColor(labelColor).font(.system(size: 14, weight: .medium))
                    if let desc {
                        Text(desc).foregroundColor(.dashTextSecondary).font(.system(size: 12)).lineLimit(2)
                    }
                }
                Spacer(minLength: 8)
                Image(systemName: "chevron.right")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundColor(.dashTextSecondary)
            }
            .padding(.horizontal, 14)
            .frame(minHeight: 56)
            .padding(.vertical, 6)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private struct ChoiceChip: View {
    let label: String
    let selected: Bool
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            Text(label)
                .foregroundColor(selected ? .white : .dashTextSecondary)
                .font(.system(size: 13, weight: selected ? .semibold : .medium))
                .lineLimit(1)
                .minimumScaleFactor(0.8)
                .frame(maxWidth: .infinity)
                .frame(height: 38)
                .background(selected ? Color.dashSurfaceRaised : Color.black.opacity(0.25))
                .overlay(
                    RoundedRectangle(cornerRadius: 9)
                        .stroke(selected ? Color.dashCyan.opacity(0.65) : Color.dashCardBorder, lineWidth: 1)
                )
                .clipShape(RoundedRectangle(cornerRadius: 9))
        }
        .buttonStyle(.plain)
    }
}

private struct InfoPairRow: View {
    let label: String
    let value: String
    let color: Color

    var body: some View {
        HStack {
            Text(label).foregroundColor(.dashTextSecondary).font(.system(size: 13))
            Spacer()
            Text(value).foregroundColor(color).font(.system(size: 13, weight: .semibold).monospacedDigit())
        }
    }
}

private struct ActionPillButton: View {
    let title: String
    let accent: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .foregroundColor(accent)
                .font(.system(size: 13, weight: .semibold))
                .lineLimit(1)
                .minimumScaleFactor(0.8)
                .frame(maxWidth: .infinity)
                .frame(height: 42)
                .background(accent.opacity(0.14))
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(accent.opacity(0.45), lineWidth: 1))
                .clipShape(RoundedRectangle(cornerRadius: 10))
        }
        .buttonStyle(.plain)
    }
}

private struct StepperButton: View {
    let text: String
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            Text(text)
                .foregroundColor(.white)
                .font(.system(size: 16, weight: .bold))
                .frame(width: 34, height: 34)
                .background(Color.dashSurfaceRaised)
                .clipShape(Circle())
        }
        .buttonStyle(.plain)
    }
}

struct AutoOtaPromptOverlay: View {
    let espFwVersion: Int
    let otaUpdateState: OtaUpdateState
    let onStartBundledBleOta: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        let curVer = "v\(espFwVersion / 10).\(espFwVersion % 10)"
        let newVer = "v\(BleUuids.bundledFwVersion / 10).\(BleUuids.bundledFwVersion % 10)"
        VStack {
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Text("Cập nhật Firmware (\(curVer) → \(newVer))")
                        .foregroundColor(.white)
                        .font(.system(size: 14, weight: .bold))
                    Spacer()
                    Button(action: onDismiss) {
                        Image(systemName: "xmark")
                            .foregroundColor(.dashTextSecondary)
                            .font(.system(size: 13, weight: .semibold))
                            .frame(width: 28, height: 28)
                    }
                    .buttonStyle(.plain)
                }

                switch otaUpdateState {
                case .uploading(let progress, _):
                    let pct = Int(min(max(progress * 100, 0), 100))
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            RoundedRectangle(cornerRadius: 99).fill(Color.white.opacity(0.1))
                            RoundedRectangle(cornerRadius: 99).fill(Color.dashGreen)
                                .frame(width: max(8, geo.size.width * CGFloat(min(max(progress, 0.02), 1.0))))
                        }
                    }
                    .frame(height: 8)
                    Text("Đang nạp Firmware \(newVer)... \(pct)%")
                        .foregroundColor(.dashGreen)
                        .font(.system(size: 12, weight: .semibold))
                case .success:
                    Text("Cập nhật hoàn tất. ESP32-S3 đang khởi động lại.")
                        .foregroundColor(.dashGreen)
                        .font(.system(size: 12, weight: .semibold))
                case .error(let msg):
                    Text(msg).foregroundColor(.dashRed).font(.system(size: 12))
                    HStack(spacing: 8) {
                        ActionPillButton(title: "Thử lại", accent: .dashCyan, action: onStartBundledBleOta)
                        ActionPillButton(title: "Đóng", accent: .dashTextSecondary, action: onDismiss)
                    }
                case .idle:
                    Text("Phát hiện mạch đang chạy \(curVer). Bấm cập nhật để nâng lên \(newVer) qua Bluetooth.")
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 12))
                    HStack(spacing: 8) {
                        ActionPillButton(title: "Cập nhật ngay", accent: .dashGreen, action: onStartBundledBleOta)
                        ActionPillButton(title: "Để sau", accent: .dashTextSecondary, action: onDismiss)
                    }
                }
            }
            .padding(16)
            .background(Color.dashCardBackground)
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCyan.opacity(0.55), lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 14))
            .padding(.horizontal, 16)
            .padding(.top, 12)
            Spacer()
        }
    }
}

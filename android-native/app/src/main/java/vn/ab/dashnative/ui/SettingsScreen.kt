package vn.ab.dashnative.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Bluetooth as BluetoothIcon
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.ble.BleConnectionState
import vn.ab.dashnative.ble.BleUuids
import vn.ab.dashnative.data.AppSettings
import vn.ab.dashnative.data.BootMusicUploadState
import vn.ab.dashnative.data.LiveTripStats
import vn.ab.dashnative.data.OtaUpdateState
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashBackground
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashDivider
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.DashSurfaceRaised
import vn.ab.dashnative.ui.theme.DashTextSecondary

@Composable
fun SettingsScreen(
    settings: AppSettings,
    connectionState: BleConnectionState,
    notificationAccessGranted: Boolean,
    onSetTheme: (String) -> Unit,
    onSetBrandLogo: (String) -> Unit = {},
    onSetUnitSpeed: (String) -> Unit,
    onSetUnitTemp: (String) -> Unit,
    onSetSpeedWarnEnabled: (Boolean) -> Unit,
    onSetShiftWarnEnabled: (Boolean) -> Unit,
    onSetRpmWarnVal: (Int) -> Unit,
    onSetAutoConnect: (Boolean) -> Unit,
    onSetWakeLock: (Boolean) -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    onSetDemoMode: (Boolean) -> Unit,
    onTriggerC4Mode: () -> Unit,
    onSetAutoHideMusic: (Boolean) -> Unit,
    onSetSoundBootMusic: (Boolean) -> Unit = {},
    onSetSoundConnection: (Boolean) -> Unit = {},
    onSetSoundShiftWarn: (Boolean) -> Unit = {},
    onSetSoundSpeedWarn: (Boolean) -> Unit = {},
    onSetSoundEctWarn: (Boolean) -> Unit = {},
    onSetSoundIgnitionWarn: (Boolean) -> Unit = {},
    bootMusicUploadState: BootMusicUploadState = BootMusicUploadState.Idle,
    onPickBootMusic: (Uri) -> Unit = {},
    onUseDefaultBootMusic: () -> Unit = {},
    onSelectBootTrack: (Int, String) -> Unit = { _, _ -> },
    onSelectWarnTrack: (Int, String) -> Unit = { _, _ -> },
    onSetSpeakerVolume: (Int, String) -> Unit = { _, _ -> },
    onSetBleDeviceName: (String) -> Unit = {},
    espFwVersion: Int = 0,
    wifiOtaActive: Boolean = false,
    otaUpdateState: OtaUpdateState = OtaUpdateState.Idle,
    onStartBundledBleOta: () -> Unit = {},
    onUploadCustomOtaFirmware: (Uri) -> Unit = {},
    onToggleWifiOta: (Boolean?) -> Unit = {},
    onStartBundledWifiOta: () -> Unit = {},
    onDisconnect: () -> Unit,
    onReconnect: () -> Unit,
    isTripRecording: Boolean = false,
    liveTripStats: LiveTripStats = LiveTripStats(),
    onStartTrip: () -> Unit = {},
    onStopTrip: () -> Unit = {},
    onCancelTrip: () -> Unit = {},
    onNavigateTripHistory: () -> Unit,
    onNavigateDiagnostics: () -> Unit,
    onNavigateLogs: () -> Unit = {},
    onNavigateDrag: () -> Unit,
    onClearAllTrips: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmClear by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .dashboardBackground()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DashBackground)
                .padding(top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScreenHeader(title = "Cài đặt", onBack = onBack)
            SegmentedTabBar(selected = tab, onSelect = { tab = it })
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            when (tab) {
                0 -> GeneralTab(
                    settings = settings,
                    connectionState = connectionState,
                    onSetTheme = onSetTheme,
                    onSetUnitSpeed = onSetUnitSpeed,
                    onSetUnitTemp = onSetUnitTemp,
                    onSetSpeedWarnEnabled = onSetSpeedWarnEnabled,
                    onSetShiftWarnEnabled = onSetShiftWarnEnabled,
                    onSetRpmWarnVal = onSetRpmWarnVal,
                    onSetAutoConnect = onSetAutoConnect,
                    onSetWakeLock = onSetWakeLock,
                    onSetFullscreen = onSetFullscreen,
                    onSetBleDeviceName = onSetBleDeviceName,
                    espFwVersion = espFwVersion,
                    wifiOtaActive = wifiOtaActive,
                    otaUpdateState = otaUpdateState,
                    onStartBundledBleOta = onStartBundledBleOta,
                    onUploadCustomOtaFirmware = onUploadCustomOtaFirmware,
                    onToggleWifiOta = onToggleWifiOta,
                    onStartBundledWifiOta = onStartBundledWifiOta,
                    onDisconnect = onDisconnect,
                    onReconnect = onReconnect,
                    onNavigateDiagnostics = onNavigateDiagnostics,
                    onNavigateLogs = onNavigateLogs,
                    onNavigateDrag = onNavigateDrag,
                )
                1 -> SoundTab(
                    settings = settings,
                    onSetSoundBootMusic = onSetSoundBootMusic,
                    onSetSoundConnection = onSetSoundConnection,
                    onSetSoundShiftWarn = onSetSoundShiftWarn,
                    onSetSoundSpeedWarn = onSetSoundSpeedWarn,
                    onSetSoundEctWarn = onSetSoundEctWarn,
                    onSetSoundIgnitionWarn = onSetSoundIgnitionWarn,
                    bootMusicUploadState = bootMusicUploadState,
                    onPickBootMusic = onPickBootMusic,
                    onUseDefaultBootMusic = onUseDefaultBootMusic,
                    onSelectBootTrack = onSelectBootTrack,
                    onSelectWarnTrack = onSelectWarnTrack,
                    onSetSpeakerVolume = onSetSpeakerVolume,
                )
                2 -> TripTab(
                    isTripRecording = isTripRecording,
                    liveTripStats = liveTripStats,
                    onStartTrip = onStartTrip,
                    onStopTrip = onStopTrip,
                    onCancelTrip = onCancelTrip,
                    confirmClear = confirmClear,
                    onNavigateTripHistory = onNavigateTripHistory,
                    onClearAllTrips = {
                        if (confirmClear) {
                            onClearAllTrips()
                            confirmClear = false
                        } else {
                            confirmClear = true
                        }
                    },
                )
                else -> MusicTab(
                    autoHideMusic = settings.autoHideMusic,
                    onSetAutoHideMusic = onSetAutoHideMusic,
                    notificationAccessGranted = notificationAccessGranted,
                    onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                )
            }

            Text(
                text = "Honda Air Blade 125 · ISO 14230-4 K-Line · v3.0",
                color = DashTextSecondary,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 24.dp, bottom = 20.dp),
            )
        }
    }
}

@Composable
private fun SegmentedTabBar(selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("Chung", "Âm thanh", "Hành trình", "Nhạc")
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(DashCardBackground)
            .border(1.dp, DashCardBorder, RoundedCornerShape(11.dp))
            .padding(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val active = selected == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) DashSurfaceRaised else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (active) Color.White else DashTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun GeneralTab(
    settings: AppSettings,
    connectionState: BleConnectionState,
    onSetTheme: (String) -> Unit,
    onSetUnitSpeed: (String) -> Unit,
    onSetUnitTemp: (String) -> Unit,
    onSetSpeedWarnEnabled: (Boolean) -> Unit,
    onSetShiftWarnEnabled: (Boolean) -> Unit,
    onSetRpmWarnVal: (Int) -> Unit,
    onSetAutoConnect: (Boolean) -> Unit,
    onSetWakeLock: (Boolean) -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    onSetBleDeviceName: (String) -> Unit,
    espFwVersion: Int,
    wifiOtaActive: Boolean,
    otaUpdateState: OtaUpdateState,
    onStartBundledBleOta: () -> Unit,
    onUploadCustomOtaFirmware: (Uri) -> Unit,
    onToggleWifiOta: (Boolean?) -> Unit,
    onStartBundledWifiOta: () -> Unit,
    onDisconnect: () -> Unit,
    onReconnect: () -> Unit,
    onNavigateDiagnostics: () -> Unit,
    onNavigateLogs: () -> Unit,
    onNavigateDrag: () -> Unit,
) {
    val otaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) onUploadCustomOtaFirmware(uri)
    }

    val (statusText, statusColor, statusIcon) = when (connectionState) {
        BleConnectionState.Connected -> Triple("Đã kết nối ECU", DashGreen, Icons.Default.BluetoothConnected)
        BleConnectionState.Connecting, BleConnectionState.Scanning -> Triple("Đang kết nối...", DashAmber, Icons.Default.BluetoothSearching)
        else -> Triple("Chưa kết nối", DashTextSecondary, Icons.Default.BluetoothIcon)
    }

    SectionTitle("Kết nối Bluetooth")
    BluetoothHero(
        bleName = settings.bleDeviceName,
        statusText = statusText,
        statusColor = statusColor,
        icon = statusIcon,
        onReconnect = onReconnect,
        onDisconnect = onDisconnect,
    )

    Spacer(Modifier.height(10.dp))
    GroupCard {
        ToggleRow(Icons.Default.Refresh, DashCyan, "Tự động kết nối", "Tự quét ${settings.bleDeviceName} khi mở app", settings.autoConnect, onSetAutoConnect)
        DashDividerLine()
        var bleNameDraft by remember(settings.bleDeviceName) { mutableStateOf(settings.bleDeviceName) }
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Tên thiết bị Bluetooth (ESP32-S3)", color = DashTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color.Black.opacityCompat(0.3f))
                        .border(1.dp, DashCardBorder, RoundedCornerShape(9.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = bleNameDraft,
                        onValueChange = { if (it.length <= 24) bleNameDraft = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(DashCyan),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(DashCyan.copy(alpha = 0.2f))
                        .border(1.dp, DashCyan.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                        .clickable {
                            val t = bleNameDraft.trim()
                            if (t.isNotEmpty()) onSetBleDeviceName(t)
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "Lưu tên", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    val espVerText = when {
        connectionState != BleConnectionState.Connected -> "Chưa kết nối"
        espFwVersion > 0 -> "v${espFwVersion / 10}.${espFwVersion % 10}"
        else -> "v1.0"
    }
    val bundledVerText = "v${BleUuids.BUNDLED_FW_VERSION / 10}.${BleUuids.BUNDLED_FW_VERSION % 10}"
    val needsUpdate = (connectionState == BleConnectionState.Connected && espFwVersion > 0 && espFwVersion < BleUuids.BUNDLED_FW_VERSION)
    val isOtaBusy = otaUpdateState is OtaUpdateState.Uploading

    SectionTitle("Cập nhật Firmware ESP32-S3")
    GroupCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoPairRow("Firmware hiện tại", if (needsUpdate) "$espVerText (Cũ)" else espVerText, if (needsUpdate) DashAmber else DashGreen)
            InfoPairRow("Phiên bản trong App", bundledVerText, DashCyan)
            InfoPairRow("Wi-Fi Web OTA", if (wifiOtaActive) "Đang bật (192.168.4.1)" else "Đang tắt", if (wifiOtaActive) DashGreen else DashTextSecondary)

            when (otaUpdateState) {
                is OtaUpdateState.Uploading -> {
                    val pct = (otaUpdateState.progress * 100).toInt().coerceIn(0, 100)
                    Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = 0.08f))) {
                        Box(modifier = Modifier.fillMaxWidth(otaUpdateState.progress.coerceIn(0.02f, 1f)).height(8.dp).background(DashCyan, RoundedCornerShape(99.dp)))
                    }
                    Text("Đang nạp qua ${otaUpdateState.method}: $pct%", color = DashCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                is OtaUpdateState.Success -> Text("Cập nhật hoàn tất. Mạch đang khởi động lại.", color = DashGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                is OtaUpdateState.Error -> Text(otaUpdateState.message, color = DashRed, fontSize = 12.sp)
                OtaUpdateState.Idle -> Unit
            }

            ActionPillButton("Nạp $bundledVerText qua Bluetooth", if (needsUpdate) DashAmber else DashCyan) {
                if (!isOtaBusy) onStartBundledBleOta()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ActionPillButton("Chọn file .bin", Color.White, modifier = Modifier.weight(1f)) {
                    if (!isOtaBusy) otaLauncher.launch("*/*")
                }
                ActionPillButton(if (wifiOtaActive) "Tắt Wi-Fi OTA" else "Bật Wi-Fi OTA", if (wifiOtaActive) DashGreen else DashAmber, modifier = Modifier.weight(1f)) {
                    if (!isOtaBusy) onToggleWifiOta(null)
                }
            }
            ActionPillButton("Nạp nhanh qua Wi-Fi (HONDA_AB125_OTA)", DashGreen) {
                if (!isOtaBusy) onStartBundledWifiOta()
            }
        }
    }

    SectionTitle("Giao diện & Đơn vị")
    GroupCard {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Cockpit Dọc", settings.theme == "portrait", Modifier.weight(1f)) { onSetTheme("portrait") }
                ChoiceChip("Cockpit Ngang", settings.theme == "landscape", Modifier.weight(1f)) { onSetTheme("landscape") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("km/h", settings.unitSpeed == "kmh", Modifier.weight(1f)) { onSetUnitSpeed("kmh") }
                ChoiceChip("mph", settings.unitSpeed == "mph", Modifier.weight(1f)) { onSetUnitSpeed("mph") }
                ChoiceChip("°C", settings.unitTemp == "c", Modifier.weight(1f)) { onSetUnitTemp("c") }
                ChoiceChip("°F", settings.unitTemp == "f", Modifier.weight(1f)) { onSetUnitTemp("f") }
            }
        }
    }

    SectionTitle("Cảnh báo vận hành")
    GroupCard {
        ToggleRow(Icons.Default.Warning, DashRed, "Cảnh báo quá tốc", "Theo giới hạn tốc độ GPS", settings.speedWarnEnabled, onSetSpeedWarnEnabled)
        DashDividerLine()
        ToggleRow(Icons.Default.Speed, DashAmber, "Cảnh báo Shift Light", "Nháy viền đỏ khi đạt ngưỡng tua máy", settings.shiftWarnEnabled, onSetShiftWarnEnabled)
        if (settings.shiftWarnEnabled) {
            DashDividerLine()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Default.LocalFireDepartment, DashAmber)
                Text("Ngưỡng Shift Light", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 12.dp).weight(1f))
                StepperButton("−") { onSetRpmWarnVal((settings.rpmWarnVal - 1).coerceIn(4, 16)) }
                Text("${settings.rpmWarnVal}.000", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp))
                StepperButton("+") { onSetRpmWarnVal((settings.rpmWarnVal + 1).coerceIn(4, 16)) }
            }
        }
    }

    SectionTitle("Chẩn đoán & Màn hình")
    GroupCard {
        NavRow(Icons.Default.GraphicEq, DashRed, "Chẩn đoán ECU K-Line", "Thông số cảm biến & xóa mã lỗi DTC", onClick = onNavigateDiagnostics)
        DashDividerLine()
        NavRow(Icons.Default.Timer, DashCyan, "Đo gia tốc", "Bấm giờ 0–40, 0–60 km/h và 100m", onClick = onNavigateDrag)
        DashDividerLine()
        NavRow(Icons.Default.Description, DashGreen, "Nhật ký hệ thống", "Theo dõi gói BLE, K-Line và khung HEX", onClick = onNavigateLogs)
        DashDividerLine()
        ToggleRow(Icons.Default.WbSunny, DashCyan, "Giữ sáng màn hình", null, settings.wakeLock, onSetWakeLock)
        DashDividerLine()
        ToggleRow(Icons.Default.Fullscreen, DashCyan, "Toàn màn hình", null, settings.fullscreen, onSetFullscreen)
    }
}

@Composable
private fun SoundTab(
    settings: AppSettings,
    onSetSoundBootMusic: (Boolean) -> Unit,
    onSetSoundConnection: (Boolean) -> Unit,
    onSetSoundShiftWarn: (Boolean) -> Unit,
    onSetSoundSpeedWarn: (Boolean) -> Unit,
    onSetSoundEctWarn: (Boolean) -> Unit,
    onSetSoundIgnitionWarn: (Boolean) -> Unit,
    bootMusicUploadState: BootMusicUploadState,
    onPickBootMusic: (Uri) -> Unit,
    onUseDefaultBootMusic: () -> Unit,
    onSelectBootTrack: (Int, String) -> Unit,
    onSelectWarnTrack: (Int, String) -> Unit,
    onSetSpeakerVolume: (Int, String) -> Unit,
) {
    val selectedBootTrack = settings.bootTrackId
    val selectedWarnTrack = settings.warnTrackId
    val selectedVolIdx = settings.speakerVolIdx

    SectionTitle("Nhạc khởi động xe (24 kHz)")
    GroupCard {
        UniformTrackRow(Icons.Default.MusicNote, DashCyan, "Okaerinasai (Anime)", "Giọng nữ Nhật 24 kHz + 2 tiếng bíp chào", settings.soundBootMusic && selectedBootTrack == 0) {
            onSelectBootTrack(0, "#6 Okaerinasai")
        }
        DashDividerLine()
        UniformTrackRow(Icons.Default.GraphicEq, DashGreen, "Gundam Cockpit Online", "Âm hiệu buồng lái chiến đấu 24 kHz", settings.soundBootMusic && selectedBootTrack == 1) {
            onSelectBootTrack(1, "#7 Gundam")
        }
        DashDividerLine()
        UniformTrackRow(Icons.Default.Mic, DashAmber, "Độ Mixi Chào Anh Em", "Âm thanh hiệu chỉnh 24 kHz", settings.soundBootMusic && selectedBootTrack == 2) {
            onSelectBootTrack(2, "#12 Độ Mixi")
        }
        DashDividerLine()
        UniformTrackRow(Icons.Default.VolumeOff, DashRed, "Tắt nhạc khởi động", "Im lặng khi bật khóa điện", !settings.soundBootMusic || selectedBootTrack == 255) {
            onSelectBootTrack(255, "Tắt nhạc khởi động")
        }
    }

    SectionTitle("Cảnh báo quên tắt khóa")
    GroupCard {
        UniformTrackRow(Icons.Default.Notifications, DashRed, "Giọng nhắc Tiếng Việt (#9)", "Cảnh báo giọng nói 24 kHz + còi HXD", settings.soundIgnitionWarn && selectedWarnTrack == 3) {
            onSelectWarnTrack(3, "#9 Tiếng Việt")
        }
        DashDividerLine()
        UniformTrackRow(Icons.Default.Notifications, DashAmber, "Giọng nhắc Tiếng Nhật (#11)", "Cảnh báo giọng Nhật 24 kHz + còi HXD", settings.soundIgnitionWarn && selectedWarnTrack == 4) {
            onSelectWarnTrack(4, "#11 Tiếng Nhật")
        }
        DashDividerLine()
        UniformTrackRow(Icons.Default.Key, DashCyan, "Chỉ bíp còi Smartkey", "2 tiếng bíp ngắn 45 ms lịch sự, tắt loa ngoài", settings.soundIgnitionWarn && selectedWarnTrack == 5) {
            onSelectWarnTrack(5, "Chỉ bíp Smartkey")
        }
        DashDividerLine()
        UniformTrackRow(Icons.Default.NotificationsOff, DashRed, "Tắt cảnh báo quên khóa", "Không phát giọng nhắc hay tiếng còi", !settings.soundIgnitionWarn || selectedWarnTrack == 255) {
            onSelectWarnTrack(255, "Tắt cảnh báo")
        }
    }

    SectionTitle("Âm lượng loa MAX98357A")
    GroupCard {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            ChoiceChip("Tắt", selectedVolIdx == 4, Modifier.weight(1f)) { onSetSpeakerVolume(4, "0% Tắt") }
            ChoiceChip("50%", selectedVolIdx == 3, Modifier.weight(1f)) { onSetSpeakerVolume(3, "50%") }
            ChoiceChip("100%", selectedVolIdx == 2, Modifier.weight(1f)) { onSetSpeakerVolume(2, "100%") }
            ChoiceChip("135%", selectedVolIdx == 0, Modifier.weight(1f)) { onSetSpeakerVolume(0, "135%") }
            ChoiceChip("200%", selectedVolIdx == 1, Modifier.weight(1f)) { onSetSpeakerVolume(1, "200%") }
        }
    }

    SectionTitle("Sự kiện âm báo")
    GroupCard {
        ToggleRow(Icons.Default.MusicNote, DashCyan, "Nhạc chào mở máy", "Phát khi bật khóa xe", settings.soundBootMusic, onSetSoundBootMusic)
        DashDividerLine()
        ToggleRow(Icons.Default.BluetoothConnected, DashGreen, "Âm báo kết nối BLE", "Bíp khi ghép nối hoặc ngắt", settings.soundConnection, onSetSoundConnection)
        DashDividerLine()
        ToggleRow(Icons.Default.Speed, DashAmber, "Báo ngưỡng vòng tua", "Bíp khi chạm ngưỡng Shift Light", settings.soundShiftWarn, onSetSoundShiftWarn)
        DashDividerLine()
        ToggleRow(Icons.Default.Warning, DashRed, "Báo quá tốc độ", "Bíp khi vượt ngưỡng km/h", settings.soundSpeedWarn, onSetSoundSpeedWarn)
        DashDividerLine()
        ToggleRow(Icons.Default.LocalFireDepartment, DashRed, "Báo quá nhiệt nước mát", "Bíp khẩn cấp khi nhiệt >= 105°C", settings.soundEctWarn, onSetSoundEctWarn)
        DashDividerLine()
        ToggleRow(Icons.Default.Key, DashAmber, "Báo quên tắt khóa", "Nhắc khi dừng xe quên vặn OFF", settings.soundIgnitionWarn, onSetSoundIgnitionWarn)
    }

    SectionTitle("Nạp file WAV tùy chỉnh")
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPickBootMusic(uri)
    }
    GroupCard {
        val busy = bootMusicUploadState is BootMusicUploadState.Converting || bootMusicUploadState is BootMusicUploadState.Uploading
        val statusText = when (bootMusicUploadState) {
            is BootMusicUploadState.Idle -> "Hỗ trợ WAV 16/24 kHz 16-bit"
            is BootMusicUploadState.Converting -> "Đang chuyển đổi âm thanh..."
            is BootMusicUploadState.Uploading -> "Đang truyền: ${(bootMusicUploadState.progress * 100).toInt()}%"
            is BootMusicUploadState.Success -> "Đã nạp xong"
            is BootMusicUploadState.Error -> "Lỗi: ${bootMusicUploadState.message}"
        }
        NavRow(Icons.Default.UploadFile, DashCyan, "Chọn file WAV nạp qua BLE", statusText) {
            if (!busy) filePicker.launch(arrayOf("audio/*"))
        }
        DashDividerLine()
        NavRow(Icons.Default.Restore, DashAmber, "Khôi phục nhạc mặc định", "Dùng bộ 5 nhạc trong bộ nhớ ESP32-S3") {
            if (!busy) onUseDefaultBootMusic()
        }
    }
}

@Composable
private fun TripTab(
    isTripRecording: Boolean,
    liveTripStats: LiveTripStats,
    onStartTrip: () -> Unit,
    onStopTrip: () -> Unit,
    onCancelTrip: () -> Unit,
    confirmClear: Boolean,
    onNavigateTripHistory: () -> Unit,
    onClearAllTrips: () -> Unit,
) {
    SectionTitle("Ghi hành trình trực tiếp")
    GroupCard {
        if (isTripRecording) {
            NavRow(
                Icons.Default.StopCircle,
                DashRed,
                "Dừng và lưu hành trình",
                "${"%.2f".format(liveTripStats.distanceKm)} km · Đỉnh ${liveTripStats.maxSpeedGpsKmh.toInt()} km/h",
                labelColor = DashRed,
                onClick = onStopTrip,
            )
            DashDividerLine()
            NavRow(Icons.Default.Close, DashAmber, "Hủy lượt ghi hiện tại", "Dừng mà không lưu vào lịch sử", onClick = onCancelTrip)
        } else {
            NavRow(Icons.Default.FiberManualRecord, DashGreen, "Bắt đầu ghi hành trình mới", "Ghi lộ trình GPS và dữ liệu ECU", labelColor = DashGreen, onClick = onStartTrip)
        }
    }

    SectionTitle("Quản lý lịch sử")
    GroupCard {
        NavRow(Icons.Default.Map, DashCyan, "Lịch sử hành trình", "Xem bản đồ và thống kê các chuyến đi", onClick = onNavigateTripHistory)
        DashDividerLine()
        NavRow(
            Icons.Default.Delete,
            DashRed,
            "Xóa toàn bộ lịch sử",
            if (confirmClear) "Chạm lần nữa để xác nhận xóa" else "Xóa dữ liệu chuyến đi khỏi bộ nhớ máy",
            labelColor = DashRed,
            onClick = onClearAllTrips,
        )
    }
}

@Composable
private fun MusicTab(
    autoHideMusic: Boolean,
    onSetAutoHideMusic: (Boolean) -> Unit,
    notificationAccessGranted: Boolean,
    onOpenNotificationAccessSettings: () -> Unit,
) {
    SectionTitle("Trình phát nhạc")
    GroupCard {
        ToggleRow(Icons.Default.LibraryMusic, DashCyan, "Tự động ẩn", "Ẩn tiện ích khi không phát nhạc", autoHideMusic, onSetAutoHideMusic)
        DashDividerLine()
        NavRow(
            Icons.Default.Notifications,
            if (notificationAccessGranted) DashGreen else DashRed,
            "Quyền truy cập thông báo Media",
            if (notificationAccessGranted) "Đã cấp quyền" else "Chạm để cấp quyền hiển thị bài hát",
            onClick = onOpenNotificationAccessSettings,
        )
    }
}

// MARK: Shared Commercial Compose Primitives

@Composable
private fun BluetoothHero(
    bleName: String,
    statusText: String,
    statusColor: Color,
    icon: ImageVector,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    GroupCard {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, statusColor, size = 42.dp)
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(bleName, color = DashTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(statusText, color = statusColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        DashDividerLine()
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f).height(44.dp).clickable(onClick = onReconnect), contentAlignment = Alignment.Center) {
                Text("Kết nối lại", color = DashCyan, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(modifier = Modifier.width(1.dp).height(44.dp).background(DashDivider))
            Box(modifier = Modifier.weight(1f).height(44.dp).clickable(onClick = onDisconnect), contentAlignment = Alignment.Center) {
                Text("Ngắt kết nối", color = DashTextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun GroupCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DashCardBackground)
            .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp)),
        content = content,
    )
}

@Composable
private fun DashDividerLine() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DashDivider))
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = DashTextSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp, start = 4.dp),
    )
}

@Composable
private fun IconBadge(icon: ImageVector, color: Color, size: Dp = 34.dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(9.dp)).background(color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
private fun UniformTrackRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(if (selected) accent.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, if (selected) accent else DashTextSecondary, size = 36.dp)
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = if (selected) Color.White else Color.White.copy(alpha = 0.9f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = DashTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.PlayCircle,
            contentDescription = null,
            tint = if (selected) accent else DashTextSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    color: Color,
    label: String,
    desc: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, color)
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (desc != null) Text(desc, color = DashTextSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DashCyan,
                uncheckedThumbColor = DashTextSecondary,
                uncheckedTrackColor = DashSurfaceRaised,
            ),
        )
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    color: Color,
    label: String,
    desc: String?,
    labelColor: Color = Color.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, color)
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = labelColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (desc != null) Text(desc, color = DashTextSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = DashTextSecondary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) DashSurfaceRaised else Color.Black.opacityCompat(0.25f))
            .border(1.dp, if (selected) DashCyan.copy(alpha = 0.65f) else DashCardBorder, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else DashTextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InfoPairRow(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = DashTextSecondary, fontSize = 13.sp)
        Text(value, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ActionPillButton(title: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StepperButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(34.dp).clip(CircleShape).background(DashSurfaceRaised).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

private fun Color.opacityCompat(alpha: Float): Color = this.copy(alpha = alpha)

@Composable
fun AutoOtaPromptOverlay(
    espFwVersion: Int,
    otaUpdateState: OtaUpdateState,
    onStartBundledBleOta: () -> Unit,
    onDismiss: () -> Unit,
) {
    val curVer = "v${espFwVersion / 10}.${espFwVersion % 10}"
    val newVer = "v${BleUuids.BUNDLED_FW_VERSION / 10}.${BleUuids.BUNDLED_FW_VERSION % 10}"
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 40.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DashCardBackground)
                .border(1.dp, DashCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Cập nhật Firmware ($curVer → $newVer)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Default.Close, contentDescription = "Đóng", tint = DashTextSecondary, modifier = Modifier.size(20.dp).clickable { onDismiss() })
            }
            when (otaUpdateState) {
                is OtaUpdateState.Uploading -> {
                    val pct = (otaUpdateState.progress * 100).toInt().coerceIn(0, 100)
                    Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(99.dp))) {
                        Box(modifier = Modifier.fillMaxWidth(otaUpdateState.progress.coerceIn(0.02f, 1f)).height(8.dp).background(DashGreen, RoundedCornerShape(99.dp)))
                    }
                    Text("Đang nạp Firmware $newVer... $pct%", color = DashGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                is OtaUpdateState.Success -> Text("Cập nhật hoàn tất. ESP32-S3 đang khởi động lại.", color = DashGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                is OtaUpdateState.Error -> {
                    Text(otaUpdateState.message, color = DashRed, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ActionPillButton("Thử lại", DashCyan, Modifier.weight(1f), onStartBundledBleOta)
                        ActionPillButton("Đóng", DashTextSecondary, Modifier.weight(1f), onDismiss)
                    }
                }
                OtaUpdateState.Idle -> {
                    Text("Phát hiện mạch đang chạy $curVer. Bấm cập nhật để nâng lên $newVer qua Bluetooth.", color = DashTextSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ActionPillButton("Cập nhật ngay", DashGreen, Modifier.weight(1f), onStartBundledBleOta)
                        ActionPillButton("Để sau", DashTextSecondary, Modifier.weight(1f), onDismiss)
                    }
                }
            }
        }
    }
}

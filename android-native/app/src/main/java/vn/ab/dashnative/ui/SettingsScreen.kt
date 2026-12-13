package vn.ab.dashnative.ui

import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Bluetooth as BluetoothIcon
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.ble.BleConnectionState
import vn.ab.dashnative.ble.BleUuids
import vn.ab.dashnative.data.AppSettings
import vn.ab.dashnative.data.BootMusicUploadState
import vn.ab.dashnative.data.OtaUpdateState
import vn.ab.dashnative.ui.components.RacingStripe
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashDivider
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.DashSurfaceRaised
import vn.ab.dashnative.ui.theme.DashTextSecondary
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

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
    liveTripStats: vn.ab.dashnative.data.LiveTripStats = vn.ab.dashnative.data.LiveTripStats(),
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
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            RacingStripe()
            ScreenHeader(title = "CÀI ĐẶT HỆ THỐNG", onBack = onBack, modifier = Modifier.weight(1f).padding(start = 12.dp))
        }

        TabRow(selected = tab, onSelect = { tab = it })

        when (tab) {
            0 -> GeneralTab(
                settings = settings,
                connectionState = connectionState,
                onSetTheme = onSetTheme,
                onSetBrandLogo = onSetBrandLogo,
                onSetUnitSpeed = onSetUnitSpeed,
                onSetUnitTemp = onSetUnitTemp,
                onSetSpeedWarnEnabled = onSetSpeedWarnEnabled,
                onSetShiftWarnEnabled = onSetShiftWarnEnabled,
                onSetRpmWarnVal = onSetRpmWarnVal,
                onSetAutoConnect = onSetAutoConnect,
                onSetWakeLock = onSetWakeLock,
                onSetFullscreen = onSetFullscreen,
                onSetDemoMode = onSetDemoMode,
                onTriggerC4Mode = onTriggerC4Mode,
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
            text = "Honda Air Blade 125 · ESP32-S3 16MB Flash / 8MB PSRAM · K-Line 10400 · v1.0 Pro",
            color = DashTextSecondary,
            fontFamily = ShareTechMono,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun TabRow(selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 20.dp)) {
        listOf("CHUNG", "ÂM THANH", "HÀNH TRÌNH", "NHẠC").forEachIndexed { index, label ->
            val active = selected == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFF111111), RoundedCornerShape(6.dp))
                    .border(1.dp, if (active) DashCyan else Color(0xFF333333), RoundedCornerShape(6.dp))
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (active) DashCyan else DashTextSecondary,
                    fontFamily = ShareTechMono,
                    fontSize = 12.sp,
                    letterSpacing = 2.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    style = if (active) TextStyle(shadow = textGlow(DashCyan, 8f)) else TextStyle.Default,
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
    onSetBrandLogo: (String) -> Unit,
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
    val (statusText, statusColor, statusIcon) = when (connectionState) {
        BleConnectionState.Connected -> Triple("Đã kết nối", DashGreen, Icons.Filled.BluetoothConnected)
        BleConnectionState.Connecting, BleConnectionState.Scanning -> Triple("Đang kết nối...", DashAmber, Icons.Filled.BluetoothSearching)
        else -> Triple("Chưa kết nối", DashTextSecondary, Icons.Filled.BluetoothIcon)
    }

    var bleNameDraft by remember(settings.bleDeviceName) { mutableStateOf(settings.bleDeviceName) }
    var bleNameSavedFlash by remember { mutableStateOf(false) }

    SectionTitle("BLUETOOTH & LOG TRỰC TIẾP")
    BluetoothHero(settings.bleDeviceName, statusText, statusColor, statusIcon, onReconnect, onDisconnect, onNavigateLogs)
    Spacer(Modifier.height(8.dp))
    GroupCard {
        ToggleRow(emoji = "🔄", color = DashCyan, label = "Tự động kết nối", desc = "Tự quét và kết nối ${settings.bleDeviceName} khi mở app", checked = settings.autoConnect, onCheckedChange = onSetAutoConnect)
        Divider()
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "✏️ ĐỔI TÊN BLUETOOTH CỦA MẠCH ESP32-S3", color = DashCyan, fontFamily = ShareTechMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (bleNameSavedFlash) {
                    Text(text = "✓ ĐÃ LƯU VÀO MẠCH!", color = DashGreen, fontFamily = ShareTechMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicTextField(
                    value = bleNameDraft,
                    onValueChange = { if (it.length <= 24) bleNameDraft = it; bleNameSavedFlash = false },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontFamily = ShareTechMono, fontSize = 14.sp),
                    cursorBrush = SolidColor(DashCyan),
                    modifier = Modifier
                        .weight(1f)
                        .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                        .border(1.dp, DashCardBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
                Box(
                    modifier = Modifier
                        .background(DashCyan.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                        .border(1.dp, DashCyan, RoundedCornerShape(8.dp))
                        .clickable {
                            val trimmed = bleNameDraft.trim()
                            if (trimmed.isNotEmpty()) {
                                onSetBleDeviceName(trimmed)
                                bleNameSavedFlash = true
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "LƯU TÊN", color = DashCyan, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = "Mạch ESP32-S3 sẽ lưu tên mới vĩnh viễn vào bộ nhớ Flash (NVS) và kêu 2 tiếng Tít-Tít xác nhận.",
                color = DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 10.sp,
            )
        }
    }

    val context = LocalContext.current
    val otaBinLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onUploadCustomOtaFirmware(uri)
    }
    val espVerText = when {
        connectionState != BleConnectionState.Connected -> "Chưa kết nối"
        espFwVersion > 0 -> "v${espFwVersion / 10}.${espFwVersion % 10} (Build $espFwVersion)"
        else -> "v1.0 (Bản cũ)"
    }
    val bundledVerText = "v${BleUuids.BUNDLED_FW_VERSION / 10}.${BleUuids.BUNDLED_FW_VERSION % 10} (Build ${BleUuids.BUNDLED_FW_VERSION})"
    val needsUpdate = connectionState == BleConnectionState.Connected && espFwVersion in 1 until BleUuids.BUNDLED_FW_VERSION

    SectionTitle("⚡ CẬP NHẬT FIRMWARE ESP32-S3 (OTA KHÔNG DÂY)")
    GroupCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Phiên bản mạch ESP32:", color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 12.sp)
                Text(
                    text = if (needsUpdate) "$espVerText (CẦN UPDATE)" else espVerText,
                    color = if (needsUpdate) DashAmber else DashGreen,
                    fontFamily = ShareTechMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Firmware có sẵn trong App:", color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 12.sp)
                Text(text = bundledVerText, color = DashCyan, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Wi-Fi Web OTA (192.168.4.1):", color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 12.sp)
                Text(
                    text = if (wifiOtaActive) "ĐANG BẬT (HONDA_AB125_OTA)" else "ĐANG TẮT",
                    color = if (wifiOtaActive) DashGreen else DashTextSecondary,
                    fontFamily = ShareTechMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            when (otaUpdateState) {
                is OtaUpdateState.Uploading -> {
                    val pct = (otaUpdateState.progress * 100).toInt().coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(99.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(otaUpdateState.progress.coerceIn(0.02f, 1f))
                                    .height(10.dp)
                                    .background(DashCyan, RoundedCornerShape(99.dp)),
                            )
                        }
                        Text(
                            text = "⏳ Đang nạp Firmware qua ${otaUpdateState.method}... $pct% (Không tắt khóa xe)",
                            color = DashCyan,
                            fontFamily = ShareTechMono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                is OtaUpdateState.Success -> {
                    Text(
                        text = "✅ CẬP NHẬT THÀNH CÔNG 100%! Mạch ESP32-S3 đang tự khởi động lại...",
                        color = DashGreen,
                        fontFamily = ShareTechMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                is OtaUpdateState.Error -> {
                    Text(
                        text = "⚠️ ${otaUpdateState.message}",
                        color = DashRed,
                        fontFamily = ShareTechMono,
                        fontSize = 11.sp,
                    )
                }
                OtaUpdateState.Idle -> {}
            }

            val isBusy = otaUpdateState is OtaUpdateState.Uploading
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (needsUpdate) DashAmber.copy(alpha = 0.22f) else DashCyan.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .border(1.dp, if (needsUpdate) DashAmber else DashCyan, RoundedCornerShape(8.dp))
                    .clickable(enabled = !isBusy) { onStartBundledBleOta() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "📲 NẠP BẢN $bundledVerText TRONG APP QUA BLUETOOTH",
                    color = if (needsUpdate) DashAmber else DashCyan,
                    fontFamily = ShareTechMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                        .border(1.dp, DashCardBorder, RoundedCornerShape(8.dp))
                        .clickable(enabled = !isBusy) { otaBinLauncher.launch("*/*") }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "📂 CHỌN FILE .BIN",
                        color = Color.White,
                        fontFamily = ShareTechMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (wifiOtaActive) DashGreen.copy(alpha = 0.18f) else DashAmber.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                        .border(1.dp, if (wifiOtaActive) DashGreen else DashAmber, RoundedCornerShape(8.dp))
                        .clickable(enabled = !isBusy) {
                            val turningOn = !wifiOtaActive
                            onToggleWifiOta(null)
                            if (turningOn) {
                                runCatching {
                                    val wifiIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        Intent(Settings.Panel.ACTION_WIFI)
                                    } else {
                                        Intent(Settings.ACTION_WIFI_SETTINGS)
                                    }
                                    context.startActivity(wifiIntent)
                                }.onFailure {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                                }
                            }
                        }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (wifiOtaActive) "🌐 TẮT WI-FI OTA" else "🌐 BẬT WI-FI OTA",
                        color = if (wifiOtaActive) DashGreen else DashAmber,
                        fontFamily = ShareTechMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DashGreen.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                    .border(1.dp, DashGreen, RoundedCornerShape(8.dp))
                    .clickable(enabled = !isBusy) { onStartBundledWifiOta() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "🚀 NẠP SIÊU TỐC 5 GIÂY QUA WI-FI (HONDA_AB125_OTA)",
                    color = DashGreen,
                    fontFamily = ShareTechMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = "• Cách 1 (Tự động): Bấm Nạp qua Bluetooth, không cần đổi Wi-Fi (~35 giây).\n• Cách 2 (Captive Portal 5s): Bấm Bật Wi-Fi OTA -> Chọn Wi-Fi 'HONDA_AB125_OTA' là điện thoại TỰ ĐỘNG BUNG TRANG WEB OTA ngay lập tức (hoặc bấm Nạp Siêu Tốc 5 Giây)!",
                color = DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 10.sp,
            )
        }
    }

    SectionTitle("GIAO DIỆN ĐỒNG HỒ (9 THEMES)")
    GroupCard {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip("📱 AB2025 DỌC", "portrait", settings.theme, onSetTheme, Modifier.weight(1f))
                ThemeChip("📲 AB2025 NGANG", "landscape", settings.theme, onSetTheme, Modifier.weight(1f))
                ThemeChip("🏎️ RACE", "sport", settings.theme, onSetTheme, Modifier.weight(0.85f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip("⚡ CYBER", "cyber", settings.theme, onSetTheme, Modifier.weight(1f))
                ThemeChip("🛵 AIRBLADE", "airblade", settings.theme, onSetTheme, Modifier.weight(1f))
                ThemeChip("🏁 SUPERBIKE", "superbike", settings.theme, onSetTheme, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip("🏙️ DAILY", "daily", settings.theme, onSetTheme, Modifier.weight(1f))
                ThemeChip("🕰️ CLASSIC", "classic", settings.theme, onSetTheme, Modifier.weight(1f))
                ThemeChip("🔥 NITRO", "crazy", settings.theme, onSetTheme, Modifier.weight(1f))
            }
        }
    }

    SectionTitle("HÃNG XE (LOGO ĐỒNG HỒ)")
    GroupCard {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrandChip("HONDA", "honda", settings.brandLogo, onSetBrandLogo, Modifier.weight(1f))
                BrandChip("BMW", "bmw", settings.brandLogo, onSetBrandLogo, Modifier.weight(1f))
                BrandChip("YAMAHA", "yamaha", settings.brandLogo, onSetBrandLogo, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrandChip("DUCATI", "ducati", settings.brandLogo, onSetBrandLogo, Modifier.weight(1f))
                BrandChip("KAWASAKI", "kawasaki", settings.brandLogo, onSetBrandLogo, Modifier.weight(1f))
                BrandChip("REDBULL", "redbull", settings.brandLogo, onSetBrandLogo, Modifier.weight(1f))
            }
        }
    }

    SectionTitle("CHẨN ĐOÁN, LOG CHI TIẾT & ĐUA XE")
    GroupCard {
        NavRow(
            emoji = "📟",
            color = DashGreen,
            label = "Nhật ký & Log chi tiết (BLE / K-Line / HEX)",
            desc = "Xem gói Raw 20-byte, trạng thái GATT, K-Line & sao chép log",
            onClick = onNavigateLogs,
        )
        Divider()
        NavRow(
            emoji = "🔧",
            color = DashCyan,
            label = "Chẩn đoán ECU K-Line (Live Data & DTC)",
            desc = "Xem ECT, IAT, O2, Phun xăng Ti, Đánh lửa IGN & Xóa lỗi Mode 04",
            onClick = onNavigateDiagnostics,
        )
        Divider()
        NavRow(
            emoji = "🏁",
            color = DashAmber,
            label = "Đo gia tốc (Drag Race Timer)",
            desc = "Bấm giờ tự động 0-40, 0-60 km/h, 100m, 200m",
            onClick = onNavigateDrag,
        )
        Divider()
        ToggleRow(
            emoji = "🎮",
            color = DashAmber,
            label = "Chế độ Demo giả lập",
            desc = "Chạy thử toàn bộ 7 giao diện không cần bật khóa xe",
            checked = settings.demoMode,
            onCheckedChange = onSetDemoMode,
        )
        if (connectionState == BleConnectionState.Connected) {
            Divider()
            NavRow(
                emoji = "💣",
                color = DashRed,
                label = "Kích hoạt còi + loa Độ Mixi (Test / Troll C4)",
                desc = "Bắn lệnh 0x43 phát nhạc chào qua loa MAX98357A & còi",
                onClick = onTriggerC4Mode,
            )
        }
    }

    SectionTitle("ĐƠN VỊ ĐO LƯỜNG")
    GroupCard {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeChip("KM/H", "kmh", settings.unitSpeed, onSetUnitSpeed, Modifier.weight(1f))
            ThemeChip("MPH", "mph", settings.unitSpeed, onSetUnitSpeed, Modifier.weight(1f))
            ThemeChip("°C", "c", settings.unitTemp, onSetUnitTemp, Modifier.weight(1f))
            ThemeChip("°F", "f", settings.unitTemp, onSetUnitTemp, Modifier.weight(1f))
        }
    }

    SectionTitle("CẢNH BÁO TỐC ĐỘ & VÒNG TUA")
    GroupCard {
        ToggleRow(emoji = "⚠️", color = DashRed, label = "Cảnh báo quá tốc GPS", desc = "So sánh tốc độ giới hạn trên đường (OSM)", checked = settings.speedWarnEnabled, onCheckedChange = onSetSpeedWarnEnabled)
        Divider()
        ToggleRow(emoji = "💨", color = DashAmber, label = "Cảnh báo Shift Light (Tua máy cao)", desc = "Chớp đỏ màn hình khi vượt ngưỡng RPM", checked = settings.shiftWarnEnabled, onCheckedChange = onSetShiftWarnEnabled)
        if (settings.shiftWarnEnabled) {
            Divider()
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                EmojiBadge("🔥", DashAmber)
                Text(text = "Ngưỡng Shift Light", color = Color.White, fontFamily = ShareTechMono, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
                StepperButton(text = "−", onClick = { onSetRpmWarnVal((settings.rpmWarnVal - 1).coerceIn(4, 16)) })
                Text(text = "${settings.rpmWarnVal}k", color = DashAmber, fontFamily = ShareTechMono, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp))
                StepperButton(text = "+", onClick = { onSetRpmWarnVal((settings.rpmWarnVal + 1).coerceIn(4, 16)) })
            }
        }
    }

    SectionTitle("MÀN HÌNH")
    GroupCard {
        ToggleRow(emoji = "🔆", color = DashCyan, label = "Giữ sáng màn hình", desc = "Không tắt màn hình khi đang chạy xe", checked = settings.wakeLock, onCheckedChange = onSetWakeLock)
        Divider()
        ToggleRow(emoji = "⛶", color = DashCyan, label = "Toàn màn hình", desc = "Ẩn thanh trạng thái & điều hướng Android", checked = settings.fullscreen, onCheckedChange = onSetFullscreen)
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
    bootMusicUploadState: BootMusicUploadState = BootMusicUploadState.Idle,
    onPickBootMusic: (Uri) -> Unit = {},
    onUseDefaultBootMusic: () -> Unit = {},
    onSelectBootTrack: (Int, String) -> Unit = { _, _ -> },
    onSelectWarnTrack: (Int, String) -> Unit = { _, _ -> },
    onSetSpeakerVolume: (Int, String) -> Unit = { _, _ -> },
) {
    val selectedBootIdx = settings.bootTrackId
    val selectedWarnIdx = settings.warnTrackId
    val selectedVolIdx = settings.speakerVolIdx

    SectionTitle("NHẠC CHÀO MỞ KHÓA 24KHZ LOSSLESS (LOA MAX98357A)")
    GroupCard {
        ToggleRow(
            emoji = "🎵",
            color = DashCyan,
            label = "Nhạc chào mở khóa xe (Loa MAX98357A)",
            desc = "Tự động phát qua loa I2S khi bật khóa điện xe",
            checked = settings.soundBootMusic,
            onCheckedChange = onSetSoundBootMusic,
        )
        Divider()
        NavRow(
            emoji = "🎌",
            color = if (settings.soundBootMusic && selectedBootIdx == 0) DashCyan else DashTextSecondary,
            label = "Bản #6: Okaerinasai — Chào Chủ Nhân (24kHz Lossless)",
            desc = "Chuông Lexus Chime + \"おかえりなさいませ、ご主人様。システム起動、発進準備完了です。\"",
            labelColor = if (settings.soundBootMusic && selectedBootIdx == 0) DashCyan else Color.White,
            chevron = if (settings.soundBootMusic && selectedBootIdx == 0) "▶ ĐANG CHỌN" else "▶ PHÁT THỬ",
            onClick = { onSelectBootTrack(0, "#6 Okaerinasai (24kHz)") },
        )
        Divider()
        NavRow(
            emoji = "🤖",
            color = if (settings.soundBootMusic && selectedBootIdx == 1) DashCyan else DashTextSecondary,
            label = "Bản #7: Gundam Cockpit — Xuất Kích (24kHz + Còi HXD)",
            desc = "Bíp buồng lái Gundam + \"システム起動。全システム、オールグリーン。発進どうぞ！\"",
            labelColor = if (settings.soundBootMusic && selectedBootIdx == 1) DashCyan else Color.White,
            chevron = if (settings.soundBootMusic && selectedBootIdx == 1) "▶ ĐANG CHỌN" else "▶ PHÁT THỬ",
            onClick = { onSelectBootTrack(1, "#7 Gundam Cockpit (24kHz)") },
        )
        Divider()
        NavRow(
            emoji = "🔥",
            color = if (settings.soundBootMusic && selectedBootIdx == 2) DashCyan else DashTextSecondary,
            label = "Bản #12: Độ Mixi — Nà Ná Na Na (16kHz Max Loudness)",
            desc = "Nhạc chào mừng thương hiệu anh Phùng Thanh Độ",
            labelColor = if (settings.soundBootMusic && selectedBootIdx == 2) DashCyan else Color.White,
            chevron = if (settings.soundBootMusic && selectedBootIdx == 2) "▶ ĐANG CHỌN" else "▶ PHÁT THỬ",
            onClick = { onSelectBootTrack(2, "#12 Độ Mixi (16kHz)") },
        )
        Divider()
        NavRow(
            emoji = "🔇",
            color = if (!settings.soundBootMusic || selectedBootIdx == 255) DashRed else DashTextSecondary,
            label = "Tắt hẳn Nhạc Khởi Động Xe (Im lặng khi bật khóa)",
            desc = "Không phát nhạc & không kêu còi chào khi bật khóa điện",
            labelColor = if (!settings.soundBootMusic || selectedBootIdx == 255) DashRed else Color.White,
            chevron = if (!settings.soundBootMusic || selectedBootIdx == 255) "✓ ĐÃ TẮT" else "TẮT NHẠC",
            onClick = { onSelectBootTrack(255, "🔇 Tắt nhạc khởi động") },
        )
        Divider()
        BootMusicPickerRow(uploadState = bootMusicUploadState, onPick = onPickBootMusic)
    }

    SectionTitle("GIỌNG CẢNH BÁO QUÊN TẮT KHÓA (CHỐNG BÁO NHẦM 5 LỚP)")
    GroupCard {
        ToggleRow(
            emoji = "🔑",
            color = DashAmber,
            label = "Bật cảnh báo quên tắt khóa thông minh (5 Lớp)",
            desc = "Chống báo nhầm đèn đỏ Idling Stop, nhận diện bóp phanh (0x42), nhích ga tắt loa (0x11) & BLE",
            checked = settings.soundIgnitionWarn,
            onCheckedChange = onSetSoundIgnitionWarn,
        )
        Divider()
        NavRow(
            emoji = "🇻🇳",
            color = if (settings.soundIgnitionWarn && selectedWarnIdx == 3) DashAmber else DashTextSecondary,
            label = "Bản #9: Cảnh báo Khẩn cấp Tiếng Việt (24kHz + Còi HXD)",
            desc = "Còi Master Caution x3 + \"Cảnh báo! Bạn quên tắt khóa xe! Vui lòng kiểm tra và tắt khóa điện ngay!\"",
            labelColor = if (settings.soundIgnitionWarn && selectedWarnIdx == 3) DashAmber else Color.White,
            chevron = if (settings.soundIgnitionWarn && selectedWarnIdx == 3) "▶ ĐANG CHỌN" else "▶ NGHE THỬ",
            onClick = { onSelectWarnTrack(3, "#9 Cảnh báo Tiếng Việt") },
        )
        Divider()
        NavRow(
            emoji = "🇯🇵",
            color = if (settings.soundIgnitionWarn && selectedWarnIdx == 4) DashAmber else DashTextSecondary,
            label = "Bản #11: Cảnh báo Khẩn cấp Tiếng Nhật (24kHz + Còi HXD)",
            desc = "Còi Master Caution x3 + \"ご注意ください！キーがオンのままです。電源を切ってください。\"",
            labelColor = if (settings.soundIgnitionWarn && selectedWarnIdx == 4) DashAmber else Color.White,
            chevron = if (settings.soundIgnitionWarn && selectedWarnIdx == 4) "▶ ĐANG CHỌN" else "▶ NGHE THỬ",
            onClick = { onSelectWarnTrack(4, "#11 Cảnh báo Tiếng Nhật") },
        )
        Divider()
        NavRow(
            emoji = "🔔",
            color = if (settings.soundIgnitionWarn && selectedWarnIdx == 5) DashCyan else DashTextSecondary,
            label = "Chế độ Lịch Sự: Chỉ Bíp Còi \"Tít-Tít\" (Như Smartkey zin)",
            desc = "Chỉ kêu 2 tiếng bíp nhẹ 45ms như khóa Smartkey Honda zin, KHÔNG phát giọng nói ra loa (Không ngại đám đông)",
            labelColor = if (settings.soundIgnitionWarn && selectedWarnIdx == 5) DashCyan else Color.White,
            chevron = if (settings.soundIgnitionWarn && selectedWarnIdx == 5) "▶ ĐANG CHỌN" else "▶ NGHE THỬ",
            onClick = { onSelectWarnTrack(5, "🔔 Chỉ Bíp Còi Smartkey") },
        )
        Divider()
        NavRow(
            emoji = "🔇",
            color = if (!settings.soundIgnitionWarn || selectedWarnIdx == 255) DashRed else DashTextSecondary,
            label = "Tắt hẳn Cảnh Báo Quên Tắt Khóa (Im lặng)",
            desc = "Không phát giọng nhắc & không hú còi HXD khi dừng xe",
            labelColor = if (!settings.soundIgnitionWarn || selectedWarnIdx == 255) DashRed else Color.White,
            chevron = if (!settings.soundIgnitionWarn || selectedWarnIdx == 255) "✓ ĐÃ TẮT" else "TẮT NHẮC",
            onClick = { onSelectWarnTrack(255, "🔇 Tắt cảnh báo quên khóa") },
        )
    }

    SectionTitle("🧪 BỘ GIẢ LẬP TRỰC TIẾP: 5 LỚP CHỐNG BÁO NHẦM QUÊN TẮT KHÓA")
    SmartIgnitionSimulatorCard(
        selectedWarnIdx = selectedWarnIdx,
        soundEnabled = settings.soundIgnitionWarn,
    )

    SectionTitle("ÂM LƯỢNG LOA MAX98357A & CẢNH BÁO CÒI HXD (2700HZ)")
    GroupCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "MỨC KHUẾCH ĐẠI LOA I2S MAX98357A (ĐÃ LƯU TRONG BỘ NHỚ APP & MẠCH)",
                color = DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
            val cur = selectedVolIdx.toString()
            val pick: (String) -> Unit = { v ->
                val idx = v.toIntOrNull() ?: 0
                onSetSpeakerVolume(idx, "VolIdx=$idx")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip(label = "🔊 135% RÕ", value = "0", current = cur, onSelect = pick, modifier = Modifier.weight(1f))
                ThemeChip(label = "🚀 200% XUYÊN CỐP", value = "1", current = cur, onSelect = pick, modifier = Modifier.weight(1f))
                ThemeChip(label = "🔉 100% VỪA", value = "2", current = cur, onSelect = pick, modifier = Modifier.weight(1f))
                ThemeChip(label = "🔈 50% NHỎ", value = "3", current = cur, onSelect = pick, modifier = Modifier.weight(1f))
            }
            ThemeChip(label = "🔇 0% TẮT HẲN LOA (IM LẶNG)", value = "4", current = cur, onSelect = pick, modifier = Modifier.fillMaxWidth())
        }
        Divider()
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(DashRed.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    .border(1.dp, DashRed, RoundedCornerShape(8.dp))
                    .clickable {
                        onSetSoundBootMusic(false)
                        onSetSoundConnection(false)
                        onSetSoundShiftWarn(false)
                        onSetSoundSpeedWarn(false)
                        onSetSoundEctWarn(false)
                        onSetSoundIgnitionWarn(false)
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "🔇 TẮT HẾT TẤT CẢ", color = DashRed, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(DashGreen.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    .border(1.dp, DashGreen, RoundedCornerShape(8.dp))
                    .clickable {
                        onSetSoundBootMusic(true)
                        onSetSoundConnection(true)
                        onSetSoundShiftWarn(true)
                        onSetSoundSpeedWarn(true)
                        onSetSoundEctWarn(true)
                        onSetSoundIgnitionWarn(true)
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "🔊 BẬT LẠI TẤT CẢ", color = DashGreen, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Divider()
        ToggleRow(
            emoji = "📱",
            color = DashGreen,
            label = "Âm báo khi kết nối Bluetooth (Tít-Tít)",
            desc = "Kêu 2 tiếng bíp còi HXD khi có điện thoại kết nối vào mạch",
            checked = settings.soundConnection,
            onCheckedChange = onSetSoundConnection,
        )
        Divider()
        ToggleRow(
            emoji = "🏎️",
            color = DashAmber,
            label = "Còi báo quá tua máy (Shift-light)",
            desc = "Bíp cảnh báo khi tua máy ≥ 11.000 RPM",
            checked = settings.soundShiftWarn,
            onCheckedChange = onSetSoundShiftWarn,
        )
        Divider()
        ToggleRow(
            emoji = "⚡",
            color = DashRed,
            label = "Còi báo quá tốc độ",
            desc = "Bíp cảnh báo khi tốc độ xe ≥ 80 km/h",
            checked = settings.soundSpeedWarn,
            onCheckedChange = onSetSoundSpeedWarn,
        )
        Divider()
        ToggleRow(
            emoji = "🌡️",
            color = DashRed,
            label = "Còi báo quá nhiệt nước làm mát",
            desc = "Bíp cảnh báo khi nhiệt độ nước ≥ 105°C",
            checked = settings.soundEctWarn,
            onCheckedChange = onSetSoundEctWarn,
        )
    }
}

@Composable
private fun TripTab(
    isTripRecording: Boolean,
    liveTripStats: vn.ab.dashnative.data.LiveTripStats,
    onStartTrip: () -> Unit,
    onStopTrip: () -> Unit,
    onCancelTrip: () -> Unit,
    confirmClear: Boolean,
    onNavigateTripHistory: () -> Unit,
    onClearAllTrips: () -> Unit,
) {
    SectionTitle("ĐIỀU KHIỂN GHI HÀNH TRÌNH TRỰC TIẾP")
    GroupCard {
        if (isTripRecording) {
            NavRow(
                emoji = "⏹",
                color = DashRed,
                label = "DỪNG & LƯU HÀNH TRÌNH ĐANG GHI",
                desc = "Đang ghi: ${"%.2f".format(liveTripStats.distanceKm)} km · Max ${liveTripStats.maxSpeedGpsKmh.toInt()} km/h — Chạm để dừng & lưu ngay",
                labelColor = DashRed,
                chevron = "⏹ DỪNG",
                onClick = onStopTrip,
            )
            Divider()
            NavRow(
                emoji = "✕",
                color = DashAmber,
                label = "Hủy hành trình hiện tại (Không lưu)",
                desc = "Dừng ghi GPS ngay lập tức mà không lưu vào lịch sử",
                chevron = "HỦY",
                onClick = onCancelTrip,
            )
        } else {
            NavRow(
                emoji = "▶",
                color = DashGreen,
                label = "Bắt đầu ghi hành trình mới",
                desc = "Ghi quãng đường GPS + tốc độ/tua máy/nhiệt độ ECU",
                labelColor = DashGreen,
                chevron = "▶ BẮT ĐẦU",
                onClick = onStartTrip,
            )
        }
    }

    SectionTitle("HÀNH TRÌNH (TRIP TRACKER)")
    GroupCard {
        NavRow(emoji = "🗺️", color = DashCyan, label = "Xem lịch sử hành trình", desc = "Danh sách các chuyến đi đã lưu kèm bản đồ GPS", onClick = onNavigateTripHistory)
        Divider()
        NavRow(
            emoji = "🗑️",
            color = DashRed,
            label = "Xóa tất cả lịch sử",
            desc = if (confirmClear) "Chạm lần nữa để xác nhận" else "Xóa mọi dữ liệu chuyến đi vĩnh viễn",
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
    SectionTitle("TRÌNH PHÁT NHẠC ĐIỆN THOẠI")
    GroupCard {
        ToggleRow(emoji = "🎵", color = DashCyan, label = "Tự động ẩn", desc = "Ẩn trình phát khi không có nhạc đang mở", checked = autoHideMusic, onCheckedChange = onSetAutoHideMusic)
        Divider()
        NavRow(
            emoji = if (notificationAccessGranted) "🔔" else "⚠️",
            color = if (notificationAccessGranted) DashGreen else DashRed,
            label = "Quyền truy cập thông báo",
            desc = if (notificationAccessGranted) "Đã cấp quyền" else "Cần cấp để hiển thị tên bài hát trên Dashboard",
            onClick = onOpenNotificationAccessSettings,
            chevron = if (notificationAccessGranted) "✓" else "CẤP QUYỀN",
        )
    }
}

@Composable
private fun BluetoothHero(
    bleName: String,
    statusText: String,
    statusColor: Color,
    icon: ImageVector,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onNavigateLogs: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DashCardBackground, RoundedCornerShape(14.dp))
            .border(1.dp, statusColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(46.dp).background(statusColor.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(text = "$bleName (ESP32-S3)", color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 11.sp)
                Text(
                    text = statusText,
                    color = statusColor,
                    fontFamily = ShareTechMono,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(shadow = textGlow(statusColor, 10f)),
                )
            }
        }
        Divider()
        Row(modifier = Modifier.fillMaxWidth()) {
            HeroAction(text = "Kết nối lại", onClick = onReconnect, modifier = Modifier.weight(1f))
            Box(modifier = Modifier.width(1.dp).height(44.dp).background(DashDivider))
            HeroAction(text = "📟 Xem Log", onClick = onNavigateLogs, modifier = Modifier.weight(1f))
            Box(modifier = Modifier.width(1.dp).height(44.dp).background(DashDivider))
            HeroAction(text = "Ngắt", onClick = onDisconnect, modifier = Modifier.weight(0.8f))
        }
    }
}

@Composable
private fun HeroAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.clickable(onClick = onClick).padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
        Text(text = text, color = DashCyan, fontFamily = ShareTechMono, fontSize = 12.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GroupCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DashCardBackground, RoundedCornerShape(14.dp))
            .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp)),
        content = content,
    )
}

@Composable
private fun Divider() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DashDivider))
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = DashTextSecondary,
        fontFamily = ShareTechMono,
        fontSize = 11.sp,
        letterSpacing = 3.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp, start = 4.dp),
    )
}

@Composable
private fun EmojiBadge(emoji: String, color: Color) {
    Box(
        modifier = Modifier.size(34.dp).background(color.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = emoji, fontSize = 15.sp)
    }
}

@Composable
private fun ToggleRow(emoji: String, color: Color, label: String, desc: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            EmojiBadge(emoji, color)
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(text = label, color = Color.White, fontFamily = ShareTechMono, fontSize = 14.sp)
                desc?.let { Text(text = it, color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp)) }
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DashCyan,
                checkedTrackColor = DashCyan.copy(alpha = 0.3f),
                checkedBorderColor = DashCyan,
                uncheckedThumbColor = DashTextSecondary,
                uncheckedTrackColor = DashSurfaceRaised,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun NavRow(
    emoji: String,
    color: Color,
    label: String,
    desc: String?,
    labelColor: Color = Color.White,
    chevron: String = "›",
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            EmojiBadge(emoji, color)
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(text = label, color = labelColor, fontFamily = ShareTechMono, fontSize = 14.sp)
                desc?.let { Text(text = it, color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp)) }
            }
        }
        Text(text = chevron, color = DashCyan, fontFamily = ShareTechMono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BootMusicPickerRow(uploadState: BootMusicUploadState, onPick: (Uri) -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let(onPick)
    }
    val busy = uploadState is BootMusicUploadState.Converting || uploadState is BootMusicUploadState.Uploading
    val statusText = when (uploadState) {
        is BootMusicUploadState.Idle -> "CHỌN FILE ›"
        is BootMusicUploadState.Converting -> "Đang nén WAV..."
        is BootMusicUploadState.Uploading -> "Đang nạp ${(uploadState.progress * 100).toInt()}%"
        is BootMusicUploadState.Success -> "✓ Đã lưu vào ESP32"
        is BootMusicUploadState.Error -> "Lỗi, thử lại"
    }
    NavRow(
        emoji = "🎼",
        color = DashCyan,
        label = "Tải nhạc mới từ điện thoại lên ESP32-S3",
        desc = (uploadState as? BootMusicUploadState.Error)?.message
            ?: "Chọn file MP3/WAV/M4A bất kỳ -> tự nén WAV 16kHz lưu vào Flash 9.9MB",
        chevron = statusText,
        onClick = { if (!busy) launcher.launch("audio/*") },
    )
}

@Composable
private fun ThemeChip(label: String, value: String, current: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val selected = current == value
    Box(
        modifier = modifier
            .let { if (selected) it.shadow(elevation = 8.dp, shape = RoundedCornerShape(8.dp), ambientColor = DashCyan, spotColor = DashCyan) else it }
            .background(if (selected) DashCyan.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.03f), RoundedCornerShape(8.dp))
            .border(1.dp, if (selected) DashCyan else DashCardBorder, RoundedCornerShape(8.dp))
            .clickable { onSelect(value) }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) DashCyan else DashTextSecondary,
            fontFamily = ShareTechMono,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = if (selected) TextStyle(shadow = textGlow(DashCyan, 8f)) else TextStyle.Default,
        )
    }
}

@Composable
private fun BrandChip(label: String, value: String, current: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val selected = current.equals(value, ignoreCase = true)
    Box(
        modifier = modifier
            .let { if (selected) it.shadow(elevation = 8.dp, shape = RoundedCornerShape(8.dp), ambientColor = DashCyan, spotColor = DashCyan) else it }
            .background(if (selected) DashCyan.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.03f), RoundedCornerShape(8.dp))
            .border(1.dp, if (selected) DashCyan else DashCardBorder, RoundedCornerShape(8.dp))
            .clickable { onSelect(value) }
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            vn.ab.dashnative.ui.components.BrandLogoImage(
                brandLogo = value,
                height = 18.dp,
                showName = false,
            )
            Text(
                text = label,
                color = if (selected) DashCyan else DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                style = if (selected) TextStyle(shadow = textGlow(DashCyan, 8f)) else TextStyle.Default,
            )
        }
    }
}

@Composable
private fun StepperButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .background(DashSurfaceRaised, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = DashCyan, fontFamily = ShareTechMono, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SmartIgnitionSimulatorCard(
    selectedWarnIdx: Int,
    soundEnabled: Boolean,
) {
    // 0 = Idle, 1 = Red Light Idling Stop, 2 = Waiting/Brake Squeeze, 3 = Walked Away Countdown/Alarm, 4 = Throttle Twist Mute
    var simScenario by remember { mutableIntStateOf(0) }
    var countdownSec by remember { mutableIntStateOf(0) }
    var simRpm by remember { mutableIntStateOf(0) }
    var simEct by remember { mutableIntStateOf(88) }
    var simTps by remember { mutableIntStateOf(0) }
    var simBatt by remember { mutableStateOf("12.60V") }
    var simBle by remember { mutableStateOf("ĐÃ KẾT NỐI") }
    var statusTitle by remember { mutableStateOf("SẴN SÀNG GIẢ LẬP 5 LỚP BẢO VỆ TRÊN MẠCH ESP32-S3") }
    var statusDetail by remember {
        mutableStateOf("Chọn 1 trong 4 kịch bản thực tế bên dưới để xem mạch xử lý chống báo nhầm và nghe thử âm báo trực tiếp trên máy:")
    }
    var statusColor by remember { mutableStateOf(DashCyan) }
    var isAlarming by remember { mutableStateOf(false) }
    var preWarnTicked by remember { mutableStateOf(false) }

    val toneGen = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 95) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { toneGen?.release() }
        }
    }

    LaunchedEffect(simScenario) {
        isAlarming = false
        preWarnTicked = false
        when (simScenario) {
            1 -> {
                // Scenario 1: Red Light Idling Stop
                simRpm = 0
                simEct = 88
                simTps = 0
                simBatt = "12.55V"
                simBle = "KHÔNG CẦN APP"
                countdownSec = 300
                statusColor = DashGreen
                statusTitle = "🚦 ĐÈN ĐỎ IDLING STOP: IM LẶNG TUYỆT ĐỐI (KHÓA 5 PHÚT)"
                statusDetail = "K-Line phát hiện xe vừa chạy nóng máy (ECT = 88°C ≥ 55°C) rồi về RPM = 0 (Idling Stop / Hạ chống). Mạch tự động tăng ngưỡng chờ lên 5 PHÚT — đứng đèn đỏ lâu cỡ nào cũng KHÔNG BAO GIỜ KÊU!"
                runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 45) }
            }
            2 -> {
                // Scenario 2: Sitting on bike waiting for someone buying goods (No App needed, Brake squeeze 0x42)
                simRpm = 0
                simEct = 62
                simTps = 0
                simBatt = "12.60V"
                simBle = "KHÔNG MỞ APP"
                statusColor = DashAmber
                statusTitle = "🛒 ĐANG NGỒI ĐỢI MUA HÀNG: BÓP PHANH / BẬT XI-NHAN (PID 0x42)"
                statusDetail = "Giả sử bạn ngồi trên xe đợi người nhà mua đồ mà không bật App: Đến 110s mạch kêu 1 tiếng 'Tít' nhỏ 28ms báo trước..."
                delay(700)
                preWarnTicked = true
                runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 35) }
                delay(900)
                simBatt = "12.32V (Δ0.28V)"
                countdownSec = 0
                statusColor = DashGreen
                statusTitle = "✅ ĐÃ BÓP PHANH (PID 0x42 SỤT ÁP 0.28V) -> RESET BỘ ĐẾM VỀ 0 GIÂY!"
                statusDetail = "Chỉ cần bóp nhẹ phanh hoặc gạt xi-nhan, ECU báo điện áp PID 0x42 lệch ≥ 0.08V -> Mạch biết có người ngồi trên xe và RESET bộ đếm về 0s, giữ im lặng hoàn toàn!"
            }
            3 -> {
                // Scenario 3: Actually walked away and forgot key ON (5s fast-forward countdown -> Pre-warn tick -> Alarm!)
                simRpm = 0
                simEct = 46
                simTps = 0
                simBatt = "12.58V (Đứng im)"
                simBle = "MẤT KẾT NỐI (>45s)"
                for (sec in 5 downTo 1) {
                    countdownSec = sec
                    if (sec == 2) {
                        preWarnTicked = true
                        statusColor = DashAmber
                        statusTitle = "🔔 TRƯỚC 10 GIÂY: KÊU 1 TIẾNG 'TÍT' NHỎ (28ms) DÒ HỎI..."
                        statusDetail = "Nếu có người ngồi trên xe, chỉ cần nhích nhẹ tay ga hoặc bóp phanh lúc này là hủy báo động ngay!"
                        runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 35) }
                    } else {
                        statusColor = DashAmber
                        statusTitle = "🚶 CHỦ XE ĐÃ RỜI ĐI (MẤT BLE + KHÔNG THAO TÁC): CÒN ${sec}s..."
                        statusDetail = "Đang đếm ngược mô phỏng rút gọn (Thực tế: 45s sau khi mất BLE hoặc 120s không chạm xe)..."
                    }
                    delay(1000)
                }
                countdownSec = 0
                isAlarming = true
                if (!soundEnabled || selectedWarnIdx == 255) {
                    statusColor = DashTextSecondary
                    statusTitle = "🔇 ĐANG TẮT CẢNH BÁO QUÊN KHÓA (CHẾ ĐỘ IM LẶNG)"
                    statusDetail = "Đã hết giờ nhưng bạn đang chọn Tắt cảnh báo nên loa & còi giữ im lặng."
                } else if (selectedWarnIdx == 5) {
                    statusColor = DashCyan
                    statusTitle = "🔔 PHÁT CẢNH BÁO LỊCH SỰ: CÒI 'TÍT - TÍT' NHƯ SMARTKEY ZIN!"
                    statusDetail = "Kêu đúng 2 tiếng 'Tít-Tít' (45ms) lịch sự như khóa Smartkey Honda zin, KHÔNG phát giọng nói ra loa (Nhắc tối đa 2 lần rồi tự ngắt bảo vệ bình)."
                    runCatching {
                        toneGen?.startTone(ToneGenerator.TONE_CDMA_PIP, 60)
                        delay(130)
                        toneGen?.startTone(ToneGenerator.TONE_CDMA_PIP, 60)
                    }
                } else {
                    statusColor = DashRed
                    val voiceName = if (selectedWarnIdx == 4) "Bản #11 Tiếng Nhật" else "Bản #9 Tiếng Việt"
                    statusTitle = "🚨 BÁO ĐỘNG QUÊN TẮT KHÓA ($voiceName + CÒI HXD x3)!"
                    statusDetail = "Kêu 3 hồi còi HXD + Phát giọng '$voiceName' nhắc tắt khóa! 👉 Bấm ngay nút '🤏 NHÍCH TAY GA' bên dưới để thử tắt loa tức thì!"
                    repeat(3) {
                        if (simScenario == 3 && isAlarming) {
                            runCatching { toneGen?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 180) }
                            delay(260)
                        }
                    }
                }
            }
            4 -> {
                // Scenario 4: Twist throttle slightly (PID 0x11 TPS >= 3%) -> Instant Mute & Snooze!
                isAlarming = false
                simRpm = 0
                simTps = 18
                simBatt = "12.58V"
                countdownSec = 0
                statusColor = DashGreen
                statusTitle = "🤫 ĐÃ NHÍCH NHẸ TAY GA (TPS 0x11 = 18%) -> CÂM LOA & SNOOZE NGAY!"
                statusDetail = "Dù loa đang kêu hay sắp kêu, chỉ cần vặn nhẹ tay ga (TPS tăng ≥ 3%), mạch lập tức NGẮT I2S DMA CÂM LOA TỨC THÌ và khóa mõm (Snooze) cho tới lần nổ máy tiếp theo!"
                runCatching {
                    toneGen?.stopTone()
                    toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 40)
                }
            }
        }
    }

    GroupCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Live Status Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(statusColor.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .border(1.dp, statusColor, RoundedCornerShape(10.dp))
                    .padding(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = statusTitle,
                        color = statusColor,
                        fontFamily = ShareTechMono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = statusDetail,
                        color = Color.White,
                        fontFamily = ShareTechMono,
                        fontSize = 11.sp,
                    )
                }
            }

            // Live K-Line + BLE Simulated Telemetry Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SimBadge(label = "ECT (0x05)", value = "${simEct}°C", accent = if (simEct >= 55) DashGreen else DashCyan, modifier = Modifier.weight(1f))
                SimBadge(label = "TPS (0x11)", value = "${simTps}%", accent = if (simTps >= 3) DashGreen else DashTextSecondary, modifier = Modifier.weight(1f))
                SimBadge(label = "BATT (0x42)", value = simBatt, accent = DashAmber, modifier = Modifier.weight(1.3f))
                SimBadge(label = "BLE APP", value = simBle, accent = if (simBle.startsWith("MẤT")) DashRed else DashCyan, modifier = Modifier.weight(1.3f))
            }

            // 4 Interactive Scenario Buttons
            Text(
                text = "BẤM CHỌN TÌNH HUỐNG ĐỂ CHẠY THỬ NGAY TRÊN GIẢ LẬP:",
                color = DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SimActionButton(
                    title = "🚦 1. Đèn Đỏ Idling Stop",
                    subtitle = "Máy nóng 88°C -> Khóa 5p",
                    active = simScenario == 1,
                    color = DashGreen,
                    onClick = { simScenario = 0; simScenario = 1 },
                    modifier = Modifier.weight(1f),
                )
                SimActionButton(
                    title = "🛒 2. Ngồi Đợi Mua Đồ",
                    subtitle = "Bóp phanh 0x42 -> Reset 0s",
                    active = simScenario == 2,
                    color = DashCyan,
                    onClick = { simScenario = 0; simScenario = 2 },
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SimActionButton(
                    title = "🚶 3. Bỏ Đi Quên Khóa",
                    subtitle = if (simScenario == 3 && countdownSec > 0) "Đếm ngược: ${countdownSec}s..." else "Chạy đếm ngược 5s & Kêu!",
                    active = simScenario == 3,
                    color = DashRed,
                    onClick = { simScenario = 0; simScenario = 3 },
                    modifier = Modifier.weight(1f),
                )
                SimActionButton(
                    title = "🤏 4. Nhích Nhẹ Tay Ga",
                    subtitle = "TPS 18% -> Tắt loa & Snooze",
                    active = simScenario == 4,
                    color = DashAmber,
                    onClick = { simScenario = 0; simScenario = 4 },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SimBadge(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(8.dp))
            .border(1.dp, DashCardBorder, RoundedCornerShape(8.dp))
            .padding(vertical = 6.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = label, color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 9.sp)
        Text(text = value, color = accent, fontFamily = ShareTechMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SimActionButton(
    title: String,
    subtitle: String,
    active: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(if (active) color.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f), RoundedCornerShape(10.dp))
            .border(1.dp, if (active) color else DashCardBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = title, color = if (active) color else Color.White, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(text = subtitle, color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 10.sp)
    }
}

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
            .padding(horizontal = 14.dp, vertical = 38.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xF510131C), RoundedCornerShape(14.dp))
                .border(1.5.dp, DashCyan, RoundedCornerShape(14.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "⚡ CẬP NHẬT MẠCH ESP32-S3 ($curVer → $newVer)",
                    color = DashCyan,
                    fontFamily = ShareTechMono,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "✕",
                    color = DashTextSecondary,
                    fontFamily = ShareTechMono,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(4.dp),
                )
            }
            when (otaUpdateState) {
                is OtaUpdateState.Uploading -> {
                    val pct = (otaUpdateState.progress * 100).toInt().coerceIn(0, 100)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(99.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(otaUpdateState.progress.coerceIn(0.02f, 1f))
                                .height(10.dp)
                                .background(DashGreen, RoundedCornerShape(99.dp)),
                        )
                    }
                    Text(
                        text = "⏳ Đang tự động nạp Firmware $newVer... $pct% (Không tắt khóa xe)",
                        color = DashGreen,
                        fontFamily = ShareTechMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                is OtaUpdateState.Success -> {
                    Text(
                        text = "🎉 CẬP NHẬT THÀNH CÔNG 100%! Mạch ESP32-S3 đang khởi động lại...",
                        color = DashGreen,
                        fontFamily = ShareTechMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                is OtaUpdateState.Error -> {
                    Text(
                        text = "⚠️ ${otaUpdateState.message}",
                        color = DashRed,
                        fontFamily = ShareTechMono,
                        fontSize = 11.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(DashCyan.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .border(1.dp, DashCyan, RoundedCornerShape(8.dp))
                                .clickable { onStartBundledBleOta() }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("THỬ LẠI", color = DashCyan, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                .clickable { onDismiss() }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("ĐÓNG", color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 12.sp)
                        }
                    }
                }
                OtaUpdateState.Idle -> {
                    Text(
                        text = "Phát hiện mạch ESP32 trên xe đang chạy bản $curVer. Trong App đã có sẵn bản $newVer mới nhất — bấm Cập Nhật Ngay để nạp tự động qua Bluetooth!",
                        color = Color.White,
                        fontFamily = ShareTechMono,
                        fontSize = 11.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1.4f)
                                .background(DashGreen.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                                .border(1.dp, DashGreen, RoundedCornerShape(8.dp))
                                .clickable { onStartBundledBleOta() }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("📲 CẬP NHẬT NGAY", color = DashGreen, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(0.8f)
                                .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                                .border(1.dp, DashCardBorder, RoundedCornerShape(8.dp))
                                .clickable { onDismiss() }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("ĐỂ SAU", color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}



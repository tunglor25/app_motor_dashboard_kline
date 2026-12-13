package vn.ab.dashnative.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

// Key names match www/settings.html's localStorage keys 1:1 for easy cross-reference.
private object Keys {
    val THEME = stringPreferencesKey("theme_v2")
    val UNIT_SPEED = stringPreferencesKey("unit_speed")
    val UNIT_TEMP = stringPreferencesKey("unit_temp")
    val SPEED_WARN_ENABLED = booleanPreferencesKey("speed_warn_enabled")
    val SHIFT_WARN_ENABLED = booleanPreferencesKey("shift_warn_enabled")
    val RPM_WARN_VAL = intPreferencesKey("rpm_warn_val")
    val AUTO_CONNECT = booleanPreferencesKey("auto_connect")
    val WAKE_LOCK = booleanPreferencesKey("wake_lock")
    val FULLSCREEN = booleanPreferencesKey("fullscreen")
    val LIGHT_MODE = booleanPreferencesKey("light_mode")
    val AUTO_HIDE_MUSIC = booleanPreferencesKey("auto_hide_music")
    val DEMO_MODE = booleanPreferencesKey("demo_mode")
    val BRAND_LOGO = stringPreferencesKey("brand_logo")
    val SOUND_BOOT_MUSIC = booleanPreferencesKey("sound_boot_music")
    val SOUND_CONNECTION = booleanPreferencesKey("sound_connection")
    val SOUND_SHIFT_WARN = booleanPreferencesKey("sound_shift_warn")
    val SOUND_SPEED_WARN = booleanPreferencesKey("sound_speed_warn")
    val SOUND_ECT_WARN = booleanPreferencesKey("sound_ect_warn")
    val SOUND_IGNITION_WARN = booleanPreferencesKey("sound_ignition_warn")
    val BOOT_TRACK_ID = intPreferencesKey("boot_track_id")
    val WARN_TRACK_ID = intPreferencesKey("warn_track_id")
    val SPEAKER_VOL_IDX = intPreferencesKey("speaker_vol_idx")
    val BLE_DEVICE_NAME = stringPreferencesKey("ble_device_name")
}

class SettingsRepository(private val context: Context) {

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            theme = prefs[Keys.THEME] ?: "portrait",
            unitSpeed = prefs[Keys.UNIT_SPEED] ?: "kmh",
            unitTemp = prefs[Keys.UNIT_TEMP] ?: "c",
            speedWarnEnabled = prefs[Keys.SPEED_WARN_ENABLED] ?: false,
            shiftWarnEnabled = prefs[Keys.SHIFT_WARN_ENABLED] ?: true,
            rpmWarnVal = prefs[Keys.RPM_WARN_VAL] ?: 11,
            autoConnect = prefs[Keys.AUTO_CONNECT] ?: true,
            wakeLock = prefs[Keys.WAKE_LOCK] ?: true,
            fullscreen = prefs[Keys.FULLSCREEN] ?: true,
            lightMode = prefs[Keys.LIGHT_MODE] ?: false,
            autoHideMusic = prefs[Keys.AUTO_HIDE_MUSIC] ?: true,
            demoMode = prefs[Keys.DEMO_MODE] ?: false,
            brandLogo = prefs[Keys.BRAND_LOGO] ?: "honda",
            soundBootMusic = prefs[Keys.SOUND_BOOT_MUSIC] ?: true,
            soundConnection = prefs[Keys.SOUND_CONNECTION] ?: true,
            soundShiftWarn = prefs[Keys.SOUND_SHIFT_WARN] ?: true,
            soundSpeedWarn = prefs[Keys.SOUND_SPEED_WARN] ?: true,
            soundEctWarn = prefs[Keys.SOUND_ECT_WARN] ?: true,
            soundIgnitionWarn = prefs[Keys.SOUND_IGNITION_WARN] ?: true,
            bootTrackId = prefs[Keys.BOOT_TRACK_ID] ?: 0,
            warnTrackId = prefs[Keys.WARN_TRACK_ID] ?: 3,
            speakerVolIdx = prefs[Keys.SPEAKER_VOL_IDX] ?: 0,
            bleDeviceName = prefs[Keys.BLE_DEVICE_NAME] ?: "HONDA AB125 Lor",
        )
    }

    suspend fun setTheme(value: String) = update(Keys.THEME, value)
    suspend fun setUnitSpeed(value: String) = update(Keys.UNIT_SPEED, value)
    suspend fun setUnitTemp(value: String) = update(Keys.UNIT_TEMP, value)
    suspend fun setSpeedWarnEnabled(value: Boolean) = update(Keys.SPEED_WARN_ENABLED, value)
    suspend fun setShiftWarnEnabled(value: Boolean) = update(Keys.SHIFT_WARN_ENABLED, value)
    suspend fun setRpmWarnVal(value: Int) = update(Keys.RPM_WARN_VAL, value)
    suspend fun setAutoConnect(value: Boolean) = update(Keys.AUTO_CONNECT, value)
    suspend fun setWakeLock(value: Boolean) = update(Keys.WAKE_LOCK, value)
    suspend fun setFullscreen(value: Boolean) = update(Keys.FULLSCREEN, value)
    suspend fun setLightMode(value: Boolean) = update(Keys.LIGHT_MODE, value)
    suspend fun setAutoHideMusic(value: Boolean) = update(Keys.AUTO_HIDE_MUSIC, value)
    suspend fun setDemoMode(value: Boolean) = update(Keys.DEMO_MODE, value)
    suspend fun setBrandLogo(value: String) = update(Keys.BRAND_LOGO, value)
    suspend fun setSoundBootMusic(value: Boolean) = update(Keys.SOUND_BOOT_MUSIC, value)
    suspend fun setSoundConnection(value: Boolean) = update(Keys.SOUND_CONNECTION, value)
    suspend fun setSoundShiftWarn(value: Boolean) = update(Keys.SOUND_SHIFT_WARN, value)
    suspend fun setSoundSpeedWarn(value: Boolean) = update(Keys.SOUND_SPEED_WARN, value)
    suspend fun setSoundEctWarn(value: Boolean) = update(Keys.SOUND_ECT_WARN, value)
    suspend fun setSoundIgnitionWarn(value: Boolean) = update(Keys.SOUND_IGNITION_WARN, value)
    suspend fun setBootTrackId(value: Int) = update(Keys.BOOT_TRACK_ID, value)
    suspend fun setWarnTrackId(value: Int) = update(Keys.WARN_TRACK_ID, value)
    suspend fun setSpeakerVolIdx(value: Int) = update(Keys.SPEAKER_VOL_IDX, value)
    suspend fun setBleDeviceName(value: String) = update(Keys.BLE_DEVICE_NAME, value)

    private suspend fun <T> update(key: Preferences.Key<T>, value: T) {
        context.settingsDataStore.edit { it[key] = value }
    }
}

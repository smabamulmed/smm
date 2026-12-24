package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.util.CameraSourceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.boothDataStore: DataStore<Preferences> by preferencesDataStore(name = "klipbooth_prefs")

data class BoothSettings(
    val timerSeconds: Int = 3,
    val mirrorFrontCamera: Boolean = true,
    val screenFlashEnabled: Boolean = true,
    val autoSaveToGallery: Boolean = true,
    val requireVoucherMode: Boolean = false,
    val activeEventTitle: String = "KLIPBOOTH STUDIO",
    val activeEventSubtitle: String = "Capture your sweetest moment",
    val activeEventDate: String = defaultTodayLabel(),
    val showDateOnStrip: Boolean = true,
    val activePackageName: String = "Plus",
    val cameraSourceMode: CameraSourceMode = CameraSourceMode.FRONT,
)

fun defaultTodayLabel(): String =
    SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date()).uppercase(Locale.ROOT)

class BoothPreferences(private val context: Context) {
    private object Keys {
        val TIMER_SECONDS = intPreferencesKey("timer_seconds")
        val MIRROR_FRONT = booleanPreferencesKey("mirror_front")
        val SCREEN_FLASH = booleanPreferencesKey("screen_flash")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val REQUIRE_VOUCHER = booleanPreferencesKey("require_voucher")
        val EVENT_TITLE = stringPreferencesKey("event_title")
        val EVENT_SUBTITLE = stringPreferencesKey("event_subtitle")
        val EVENT_DATE = stringPreferencesKey("event_date")
        val SHOW_DATE = booleanPreferencesKey("show_date")
        val ACTIVE_PACKAGE = stringPreferencesKey("active_package")
        val CAMERA_SOURCE = stringPreferencesKey("camera_source")
    }

    val settingsFlow: Flow<BoothSettings> = context.boothDataStore.data.map { prefs ->
        BoothSettings(
            timerSeconds = prefs[Keys.TIMER_SECONDS] ?: 3,
            mirrorFrontCamera = prefs[Keys.MIRROR_FRONT] ?: true,
            screenFlashEnabled = prefs[Keys.SCREEN_FLASH] ?: true,
            autoSaveToGallery = prefs[Keys.AUTO_SAVE] ?: true,
            requireVoucherMode = prefs[Keys.REQUIRE_VOUCHER] ?: false,
            activeEventTitle = prefs[Keys.EVENT_TITLE] ?: "KLIPBOOTH STUDIO",
            activeEventSubtitle = prefs[Keys.EVENT_SUBTITLE] ?: "Capture your sweetest moment",
            activeEventDate = prefs[Keys.EVENT_DATE] ?: defaultTodayLabel(),
            showDateOnStrip = prefs[Keys.SHOW_DATE] ?: true,
            activePackageName = prefs[Keys.ACTIVE_PACKAGE] ?: "Plus",
            cameraSourceMode = CameraSourceMode.fromName(prefs[Keys.CAMERA_SOURCE] ?: CameraSourceMode.FRONT.name),
        )
    }

    suspend fun setTimerSeconds(seconds: Int) {
        context.boothDataStore.edit { it[Keys.TIMER_SECONDS] = seconds }
    }

    suspend fun setMirrorFrontCamera(enabled: Boolean) {
        context.boothDataStore.edit { it[Keys.MIRROR_FRONT] = enabled }
    }

    suspend fun setScreenFlashEnabled(enabled: Boolean) {
        context.boothDataStore.edit { it[Keys.SCREEN_FLASH] = enabled }
    }

    suspend fun setAutoSaveToGallery(enabled: Boolean) {
        context.boothDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }

    suspend fun setRequireVoucherMode(enabled: Boolean) {
        context.boothDataStore.edit { it[Keys.REQUIRE_VOUCHER] = enabled }
    }

    suspend fun updateEventBranding(title: String, subtitle: String, date: String, showDate: Boolean) {
        context.boothDataStore.edit {
            it[Keys.EVENT_TITLE] = title.ifBlank { "KLIPBOOTH STUDIO" }
            it[Keys.EVENT_SUBTITLE] = subtitle
            it[Keys.EVENT_DATE] = date.ifBlank { defaultTodayLabel() }
            it[Keys.SHOW_DATE] = showDate
        }
    }

    suspend fun setActivePackage(packageName: String) {
        context.boothDataStore.edit { it[Keys.ACTIVE_PACKAGE] = packageName }
    }

    suspend fun setCameraSourceMode(mode: CameraSourceMode) {
        context.boothDataStore.edit { it[Keys.CAMERA_SOURCE] = mode.name }
    }
}

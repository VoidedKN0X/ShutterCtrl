package com.vknxworks.shutterctrl.data.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vknxworks.shutterctrl.R
import com.vknxworks.shutterctrl.camera.AutoDownload
import com.vknxworks.shutterctrl.ptp.Bracketing
import com.vknxworks.shutterctrl.ptp.FocusStack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.io.File
import java.io.IOException
import java.security.SecureRandom

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "shutterctrl")

/** How long ShutterCtrl can be in the background before the app lock asks again (-1: only after a restart). */
enum class LockTimeout(@StringRes val label: Int, val millis: Long) {
    IMMEDIATELY(R.string.lock_again_immediately, 0L),
    MINUTE_1(R.string.lock_again_1m, 60_000L),
    MINUTES_5(R.string.lock_again_5m, 5 * 60_000L),
    MINUTES_15(R.string.lock_again_15m, 15 * 60_000L),
    HOUR_1(R.string.lock_again_1h, 60 * 60_000L),
    RESTART(R.string.lock_again_restart, -1L),
}

data class AppSettings(
    /** The camera's address last used (only a private or link-local IP). */
    val lastHost: String = "",
    /** This phone's PTP/IP identity (16 random bytes, hex). The camera remembers it after pairing. */
    val guid: String = "",
    /** Self-timer in seconds (0, 2 or 10). */
    val selfTimer: Int = 0,
    val intervalShots: Int = 60,
    val intervalSec: Int = 10,
    val keepScreenOn: Boolean = true,
    val lockTimeout: LockTimeout = LockTimeout.IMMEDIATELY,
    val hideScreenshots: Boolean = false,
    val hideRecents: Boolean = false,
    /** Write the phone's position into downloaded JPEGs (off until turned on; needs the location permission). */
    val geotag: Boolean = false,
    /** Bracketing: shots and step (in thirds of a stop). */
    val bracketShots: Int = 3,
    val bracketStepThirds: Int = 3,
    /** Focus stacking: shots, step size (1 small … 3 large), steps between shots, direction. */
    val stackShots: Int = 10,
    val stackStep: Int = 1,
    val stackDrives: Int = 3,
    val stackTowardFar: Boolean = true,
    /** Download new photos by themselves while connected. */
    val autoDownload: AutoDownload = AutoDownload.OFF,
    /** Bulb timer: how long the shutter stays open, in seconds. */
    val bulbSeconds: Int = 30,
    /** Live view aids. */
    val liveHistogram: Boolean = false,
    val liveGrid: Boolean = false,
    /** The camera paired as a Bluetooth remote: its Bluetooth address and name (empty when none). */
    val bleAddress: String = "",
    val bleName: String = "",
)

class SettingsRepository(private val context: Context, scope: CoroutineScope) {
    private object K {
        val lastHost = stringPreferencesKey("last_host")
        val guid = stringPreferencesKey("guid")
        val selfTimer = intPreferencesKey("self_timer")
        val intervalShots = intPreferencesKey("interval_shots")
        val intervalSec = intPreferencesKey("interval_sec")
        val keepScreenOn = booleanPreferencesKey("keep_screen_on")
        val lockTimeout = stringPreferencesKey("lock_timeout")
        val hideScreenshots = booleanPreferencesKey("hide_screenshots")
        val hideRecents = booleanPreferencesKey("hide_recents")
        val geotag = booleanPreferencesKey("geotag")
        val bracketShots = intPreferencesKey("bracket_shots")
        val bracketStepThirds = intPreferencesKey("bracket_step_thirds")
        val stackShots = intPreferencesKey("stack_shots")
        val stackStep = intPreferencesKey("stack_step")
        val stackDrives = intPreferencesKey("stack_drives")
        val stackTowardFar = booleanPreferencesKey("stack_toward_far")
        val autoDownload = stringPreferencesKey("auto_download")
        val bulbSeconds = intPreferencesKey("bulb_seconds")
        val liveHistogram = booleanPreferencesKey("live_histogram")
        val liveGrid = booleanPreferencesKey("live_grid")
        val bleAddress = stringPreferencesKey("ble_address")
        val bleName = stringPreferencesKey("ble_name")
    }

    /** The settings file. While it can't be read, no place is logged and nothing is downloaded by itself. */
    val safe = SafePrefs(context.appDataStore, File(context.filesDir, "datastore/shutterctrl.preferences_pb")) {
        it[K.hideScreenshots] = true
        it[K.hideRecents] = true
        it[K.geotag] = false
        it[K.autoDownload] = AutoDownload.OFF.name
    }

    private val prefs: Flow<Preferences> = safe.dataOrCautious

    val settings: StateFlow<AppSettings> = prefs
        .map { it.toSettings() }
        .stateIn(scope, SharingStarted.Eagerly, safe.cautious.toSettings())

    /**
     * Geotagging as it was really saved, for deleting the location log when it's turned off. [settings] says "off" until
     * the saved ones are read, and when they can't be: every start of the app would delete the log. Null when nothing was
     * chosen, as after "Start over" with settings that can't be read: that isn't turning it off.
     */
    val geotag: Flow<Boolean?> = safe.data
        .map { it[K.geotag] }
        .distinctUntilChanged()

    /** The user's own settings, once they were read; null while they can't be. For whatever leaves the app, such as a settings file. */
    suspend fun known(): AppSettings? = prefs.first().takeIf { it !== safe.cautious }?.toSettings()

    private fun Preferences.toSettings() = AppSettings(
        lastHost = this[K.lastHost].orEmpty(),
        guid = this[K.guid]?.takeIf { it.matches(Regex("[0-9a-f]{32}")) }.orEmpty(),
        selfTimer = (this[K.selfTimer] ?: 0).takeIf { it in listOf(0, 2, 10) } ?: 0,
        intervalShots = (this[K.intervalShots] ?: 60).coerceIn(1, 9999),
        intervalSec = (this[K.intervalSec] ?: 10).coerceIn(2, 3600),
        keepScreenOn = this[K.keepScreenOn] ?: true,
        lockTimeout = enumOr(this[K.lockTimeout], LockTimeout.IMMEDIATELY),
        hideScreenshots = this[K.hideScreenshots] ?: false,
        hideRecents = this[K.hideRecents] ?: false,
        geotag = this[K.geotag] ?: false,
        bracketShots = (this[K.bracketShots] ?: 3).takeIf { it in Bracketing.SHOT_COUNTS } ?: 3,
        bracketStepThirds = (this[K.bracketStepThirds] ?: 3).takeIf { it in Bracketing.STEP_THIRDS } ?: 3,
        stackShots = (this[K.stackShots] ?: 10).takeIf { it in FocusStack.SHOT_COUNTS } ?: 10,
        stackStep = (this[K.stackStep] ?: 1).coerceIn(1, 3),
        stackDrives = (this[K.stackDrives] ?: 3).coerceIn(1, 20),
        stackTowardFar = this[K.stackTowardFar] ?: true,
        autoDownload = enumOr(this[K.autoDownload], AutoDownload.OFF),
        bulbSeconds = (this[K.bulbSeconds] ?: 30).takeIf { it in BULB_CHOICES } ?: 30,
        liveHistogram = this[K.liveHistogram] ?: false,
        liveGrid = this[K.liveGrid] ?: false,
        bleAddress = this[K.bleAddress]?.takeIf { BLE_ADDRESS.matches(it) }.orEmpty(),
        bleName = this[K.bleName].orEmpty(),
    )

    private val _notSaved = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** A change that couldn't be saved although the settings can be read: the app says so ([com.vknxworks.shutterctrl.ui.components.NotSavedNotice]). */
    val notSaved: SharedFlow<Unit> = _notSaved

    /** Saves a change. False when that isn't possible: then nothing changed. */
    suspend fun update(transform: (AppSettings) -> AppSettings): Boolean {
        try {
            safe.edit { p ->
                val s = transform(p.toSettings())
                p[K.lastHost] = s.lastHost
                if (s.guid.isNotEmpty()) p[K.guid] = s.guid else p.remove(K.guid)
                p[K.selfTimer] = s.selfTimer
                p[K.intervalShots] = s.intervalShots
                p[K.intervalSec] = s.intervalSec
                p[K.keepScreenOn] = s.keepScreenOn
                p[K.lockTimeout] = s.lockTimeout.name
                p[K.hideScreenshots] = s.hideScreenshots
                p[K.hideRecents] = s.hideRecents
                if (s.geotag || p[K.geotag] != null) p[K.geotag] = s.geotag
                p[K.bracketShots] = s.bracketShots
                p[K.bracketStepThirds] = s.bracketStepThirds
                p[K.stackShots] = s.stackShots
                p[K.stackStep] = s.stackStep
                p[K.stackDrives] = s.stackDrives
                p[K.stackTowardFar] = s.stackTowardFar
                p[K.autoDownload] = s.autoDownload.name
                p[K.bulbSeconds] = s.bulbSeconds
                p[K.liveHistogram] = s.liveHistogram
                p[K.liveGrid] = s.liveGrid
                p[K.bleAddress] = s.bleAddress
                p[K.bleName] = s.bleName
            }
            return true
        } catch (_: IOException) {
            if (!safe.unreadable.value) _notSaved.tryEmit(Unit)
            // The settings stay as they were.
            return false
        }
    }

    /**
     * This phone's PTP/IP GUID, created on first use. Throws an IOException when the settings can't be read: with another
     * GUID the camera would take this for a phone it doesn't know.
     */
    suspend fun guid(): ByteArray {
        var hex = ""
        safe.edit { p -> hex = p.toSettings().guid.ifEmpty { newGuid().also { p[K.guid] = it } } }
        return ByteArray(16) { i -> hex.substring(2 * i, 2 * i + 2).toInt(16).toByte() }
    }

    companion object {
        fun newGuid(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
    }
}

/** Bulb timer choices, in seconds. */
val BULB_CHOICES = listOf(2, 5, 10, 15, 20, 30, 45, 60, 90, 120, 180, 240, 300, 480, 600, 900, 1200, 1800)

/** A Bluetooth address as Android writes it (AA:BB:CC:DD:EE:FF). */
val BLE_ADDRESS = Regex("[0-9A-F]{2}(:[0-9A-F]{2}){5}")

private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
    name?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: default

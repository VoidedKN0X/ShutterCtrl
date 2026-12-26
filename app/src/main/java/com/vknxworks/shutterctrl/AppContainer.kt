package com.vknxworks.shutterctrl

import java.io.IOException
import android.content.Context
import com.vknxworks.shutterctrl.ble.BleRemote
import com.vknxworks.shutterctrl.camera.AutoDownload
import com.vknxworks.shutterctrl.camera.CameraSession
import com.vknxworks.shutterctrl.camera.Downloads
import com.vknxworks.shutterctrl.camera.IntervalService
import com.vknxworks.shutterctrl.data.lock.LockVault
import com.vknxworks.shutterctrl.data.settings.AppSettings
import com.vknxworks.shutterctrl.data.settings.SettingsRepository
import com.vknxworks.shutterctrl.geo.LocationLogger
import com.vknxworks.shutterctrl.net.CameraNetwork
import com.vknxworks.shutterctrl.ui.lock.AppLock
import com.vknxworks.shutterctrl.usb.UsbCameras
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Manual dependency container; one per process. */
class AppContainer(val context: Context) {
    /** Background work that outlives a screen. A failure there must never close the app. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main + CoroutineExceptionHandler { _, _ -> })

    val settings = SettingsRepository(context, appScope)

    /** The phone's Wi-Fi, so camera sockets go to the camera even on its own access point. */
    val network = CameraNetwork(context).also { it.start() }

    /** Canon cameras on a USB cable (only listed; nothing is opened until you tap one). */
    val usb = UsbCameras(context)

    /** Geotag downloads: the phone's short location log, only while the option is on. */
    val geo = LocationLogger(context)

    /** The one camera connection, over Wi-Fi or USB. */
    val session = CameraSession(context, appScope, network, usb, geotag = { uri, mime -> geo.tag(uri, mime) }).also { usb.start() }

    /** One download at a time, from the Card tab or by themselves while you shoot (auto-download). */
    val downloads = Downloads(context, session, appScope)

    /** The camera as a Bluetooth remote (only when you pair or connect it). */
    val ble = BleRemote(context, appScope)

    /** The app lock's PIN and fingerprint key (the shared Ctrl series lock). */
    val vault = LockVault(context, "shutterctrl")

    init {
        AppLock.onLocked = { onLocked() }
        appScope.launch { settings.geotag.collect { geo.setEnabled(it) } }
        // With auto-download on, new photos are picked up as quickly in the background as in front.
        session.wantsQuickEvents = { settings.settings.value.autoDownload != AutoDownload.OFF }
        // Auto-download: every new photo the camera reports that matches the choice is queued.
        appScope.launch {
            session.newObjects.collect { info -> if (settings.settings.value.autoDownload.wants(info)) downloads.enqueue(info) }
        }
    }

    suspend fun enableLock(pin: String) {
        AppLock.markUnlocked()
        withContext(Dispatchers.Default) { vault.setUp(pin) }
    }

    /** After the PIN was confirmed. Nothing is sealed with the lock here. Throws, still on, when it can't or the app locked. */
    fun disableLock() = vault.turnOff()

    /**
     * The key behind the PIN can't be used any more and the fingerprint doesn't open the lock either. Unlike "Forgot
     * PIN?" everything stays: nothing is encrypted with that key. The old lock stays until [pin] is saved, so cut off
     * before that, this can be done again.
     */
    suspend fun replaceLostLock(pin: String): Unit = withContext(Dispatchers.Default) { vault.setUp(pin) }

    /**
     * "Forgot PIN?": the PIN can't be recovered, so ShutterCtrl disconnects, resets its settings (including
     * this phone's pairing identity) and turns the lock off. Photos you downloaded are in your library and
     * aren't touched.
     * False when the logged places or the settings can't be cleared: the lock stays on then.
     */
    suspend fun forgetEverything(): Boolean = withContext(NonCancellable) {
        val done = erase()
        // The setting still counts when it couldn't be cleared.
        if (!done && settings.settings.value.geotag) geo.setEnabled(true)
        done
    }

    private suspend fun erase(): Boolean {
        IntervalService.stop(context)
        ble.disconnect()
        session.disconnect()
        // The places it logged first: whether they are really gone has to be known before the lock goes off.
        if (!withContext(Dispatchers.IO) { geo.forget() }) return false
        try {
            settings.safe.wipe()
        } catch (_: IOException) {
            return false
        }
        // The lock last; when that can't be saved it stays on.
        try {
            vault.disable()
        } catch (_: java.io.IOException) {
            return false
        }
        AppLock.markUnlocked()
        return true
    }

    fun onLocked() {
        vault.close()
    }

    fun onUnlocked() {
        AppLock.markUnlocked()
    }
}

val Context.container: AppContainer
    get() = (applicationContext as ShutterCtrlApp).container

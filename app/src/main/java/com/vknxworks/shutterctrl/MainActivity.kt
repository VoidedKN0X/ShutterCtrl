package com.vknxworks.shutterctrl

import com.vknxworks.shutterctrl.ui.components.NotSavedNotice
import com.vknxworks.shutterctrl.ui.components.SettingsNotice
import com.vknxworks.shutterctrl.ui.lock.AppLock
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.shutterctrl.ui.lock.AppLockGate
import com.vknxworks.shutterctrl.ui.lock.GuardWindow
import com.vknxworks.shutterctrl.ui.lock.lockCovering
import com.vknxworks.shutterctrl.ui.nav.AppRoot
import com.vknxworks.shutterctrl.ui.theme.ShutterCtrlTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CtrlWindow(this) {
                AppRoot()
                if (AppLock.request == null) SettingsNotice(container.settings.safe)
                NotSavedNotice(container.settings.notSaved)
            }
        }
    }

    /**
     * A camera was plugged in (USB_DEVICE_ATTACHED) or the app came back: look at UsbManager's list again.
     * The intent is only a hint; its extras are never used and nothing connects by itself.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        container.usb.refresh()
    }

    override fun onResume() {
        super.onResume()
        container.usb.refresh()
    }
}

/**
 * The Ctrl window: follows the phone's dark theme, applies "Hide in screenshots" / "Hide in recent apps",
 * and shows nothing of the app while the app lock is locked.
 */
@Composable
fun CtrlWindow(activity: ComponentActivity, content: @Composable () -> Unit) {
    val c = activity.container
    val dark = isSystemInDarkTheme()
    DisposableEffect(dark) {
        val bars = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        activity.enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        onDispose { }
    }
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    val secure = settings.hideScreenshots || lockCovering(c.vault)
    val blankRecents = settings.hideRecents || c.vault.enabled
    // No overlays over the lock and PIN screens, and their content hidden from accessibility misuse.
    GuardWindow(lockCovering(c.vault), sensitive = true)
    LaunchedEffect(secure, blankRecents) {
        if (secure) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        activity.setRecentsScreenshotEnabled(!blankRecents)
    }
    ShutterCtrlTheme(dark) {
        AppLockGate { content() }
    }
}

private val DARK_BAR = android.graphics.Color.rgb(8, 8, 10)
private val LIGHT_BAR = android.graphics.Color.rgb(245, 245, 241)

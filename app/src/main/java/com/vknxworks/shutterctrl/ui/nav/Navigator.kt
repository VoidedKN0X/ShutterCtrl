package com.vknxworks.shutterctrl.ui.nav

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController

/** One place that knows where things open. */
open class Navigator(val nav: NavHostController) {

    fun navigate(route: Any) = nav.navigate(route) { launchSingleTop = true }

    /**
     * Back from a pushed screen. Ignored while a navigation is still running (a second tap, or a quick double Back,
     * arrives while the previous screen animates out) and on the root screen: popping the root left an empty
     * NavHost (a blank screen).
     */
    open fun back() {
        if (shouldPop(nav.previousBackStackEntry != null, nav.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED)) nav.popBackStack()
    }

    companion object {
        /** Whether Back may pop: there is a screen under this one, and this one has finished arriving. */
        fun shouldPop(hasPrevious: Boolean, currentResumed: Boolean): Boolean = hasPrevious && currentResumed
    }
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No navigator") }

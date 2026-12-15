package com.vknxworks.shutterctrl.ui.nav

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regression: rapid Back (a quick double Back) popped the root screen and left a blank screen. */
class NavigatorTest {
    @Test
    fun backNeverPopsTheRootOrDuringATransition() {
        assertTrue(Navigator.shouldPop(hasPrevious = true, currentResumed = true))
        assertFalse(Navigator.shouldPop(hasPrevious = false, currentResumed = true))
        assertFalse(Navigator.shouldPop(hasPrevious = true, currentResumed = false))
        assertFalse(Navigator.shouldPop(hasPrevious = false, currentResumed = false))
    }
}

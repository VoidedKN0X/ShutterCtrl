package com.vknxworks.shutterctrl.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChosenFileTest {
    @Test fun onlyAnEmptyFileMayGo() {
        assertTrue(ChosenFile.mayDelete(0, -1))
        // An earlier export that was picked again.
        assertFalse(ChosenFile.mayDelete(5_000_000, 'P'.code))
        assertFalse(ChosenFile.mayDelete(1, 0))
        // Two answers that don't agree, or one that is missing: it stays.
        assertFalse(ChosenFile.mayDelete(0, 'P'.code))
        assertFalse(ChosenFile.mayDelete(120, -1))
        assertFalse(ChosenFile.mayDelete(null, -1))
        assertFalse(ChosenFile.mayDelete(0, null))
        assertFalse(ChosenFile.mayDelete(null, null))
    }
}

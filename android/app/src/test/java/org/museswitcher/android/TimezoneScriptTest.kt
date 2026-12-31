package org.museswitcher.android

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.museswitcher.android.webview.TimezoneScript

class TimezoneScriptTest {
    @Test fun validTimezones() {
        assertTrue(TimezoneScript.isValid("Europe/London"))
        assertTrue(TimezoneScript.isValid("Asia/Tokyo"))
        assertTrue(TimezoneScript.isValid("America/New_York"))
    }

    @Test fun invalidTimezonesRejected() {
        assertFalse(TimezoneScript.isValid(null))
        assertFalse(TimezoneScript.isValid(""))
        assertFalse(TimezoneScript.isValid("Europe/London\"; alert(1)"))
        assertNull(TimezoneScript.scriptFor(null))
        assertNull(TimezoneScript.scriptFor("x\";evil()"))
    }

    @Test fun scriptCoversClockSurface() {
        val js = TimezoneScript.scriptFor("Asia/Tokyo")
        assertNotNull(js)
        js!!
        assertTrue(js.contains("Asia/Tokyo"))
        // name + date/time consistency, not name-only
        assertTrue(js.contains("resolvedOptions"))
        assertTrue(js.contains("getTimezoneOffset"))
        assertTrue(js.contains("getHours"))
        assertTrue(js.contains("getFullYear"))
        assertTrue(js.contains("toLocaleString"))
        assertFalse(js.contains("__MUSE_TZ__"))
    }
}

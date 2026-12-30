package org.museswitcher.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.museswitcher.android.ui.AppLang
import org.museswitcher.android.ui.Persian
import org.museswitcher.android.ui.UiLocale
import java.util.Locale

class PersianTest {
    @Test
    fun resolvePersian() {
        assertEquals(UiLocale.PERSIAN, AppLang.resolve("fa-IR", Locale.US))
        assertEquals(UiLocale.PERSIAN, AppLang.resolve("system", Locale("fa", "IR")))
        assertTrue(AppLang.isRtl(UiLocale.PERSIAN))
    }

    @Test
    fun tableLoadedAndTranslates() {
        assertTrue(Persian.isReady())
        assertEquals("بازگشت", AppLang.tr(UiLocale.PERSIAN, "返回", "Back", "뒤로", "Назад"))
        assertEquals("حساب Muse 2", Persian.translate("Muse 账号 2", "Muse Account 2"))
    }
}

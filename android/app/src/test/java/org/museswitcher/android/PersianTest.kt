package org.museswitcher.android

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.museswitcher.android.ui.AppLang
import org.museswitcher.android.ui.Persian
import org.museswitcher.android.ui.ProxyPasswordVisualTransformation
import org.museswitcher.android.ui.UiLocale
import java.util.Locale

class PersianTest {
    private val cjkRegex = Regex("[\\u3400-\\u9fff]")

    @Test
    fun resolvePersian() {
        assertEquals(UiLocale.PERSIAN, AppLang.resolve("fa-IR", Locale.US))
        assertEquals(UiLocale.PERSIAN, AppLang.resolve("fa", Locale.US))
        assertEquals(UiLocale.PERSIAN, AppLang.resolve("system", Locale("fa", "IR")))
        assertTrue(AppLang.isRtl(UiLocale.PERSIAN))
        assertFalse(AppLang.isRtl(UiLocale.ENGLISH))
    }

    @Test
    fun tableLoadedAndTranslates() {
        assertTrue(Persian.isReady())
        // 185 exact + 55 regex at the time of writing; guard against a truncated table.
        assertTrue(Persian.entryCount() >= 230)
        assertEquals("بازگشت", AppLang.tr(UiLocale.PERSIAN, "返回", "Back", "뒤로", "Назад"))
        assertEquals("حساب Muse 2", Persian.translate("Muse 账号 2", "Muse Account 2"))
    }

    @Test
    fun followSystemDiffersBetweenProxyAndPickers() {
        // Proxy preset chip: no proxy = direct connection.
        assertEquals(
            "مستقیم",
            AppLang.tr(UiLocale.PERSIAN, "跟随系统", "Direct", "시스템 네트워크", "Системная сеть", fa = "مستقیم"),
        )
        // Language / theme pickers: follow the system setting.
        assertEquals(
            "سیستم",
            AppLang.tr(UiLocale.PERSIAN, "跟随系统", "System", "시스템", "Авто", fa = "سیستم"),
        )
        assertEquals(
            "سیستم",
            AppLang.tr(UiLocale.PERSIAN, "跟随系统", "System", "시스템", "Системная", fa = "سیستم"),
        )
        // The zh-keyed table itself keeps the proxy meaning.
        assertEquals("مستقیم", Persian.translateOnly("跟随系统"))
        // The fa override must not leak into other locales.
        assertEquals("Direct", AppLang.tr(UiLocale.ENGLISH, "跟随系统", "Direct", "시스템 네트워크", "Системная сеть", fa = "مستقیم"))
        assertEquals("跟随系统", AppLang.tr(UiLocale.CHINESE, "跟随系统", "System", "시스템", "Авто", fa = "سیستم"))
        assertEquals("Ikuti Sistem", AppLang.tr(UiLocale.INDONESIAN, "跟随系统", "System", "시스템", "Авто", fa = "سیستم"))
    }

    @Test
    fun switchedToBestQuotaWithAndWithoutSuffix() {
        // Empty suffix (quota unknown) must still match the regex rule.
        assertEquals(
            "به \"Main\" تغییر کرد",
            Persian.translate("已切至最充裕号「Main」", "Switched to \"Main\""),
        )
        // With the localized remaining-quota suffix appended.
        val suffix = Persian.translate("（剩余 50%）", " (50% left)")
        assertEquals(" (50% باقی مانده)", suffix)
        assertEquals(
            "به \"Main\" تغییر کرد (50% باقی مانده)",
            Persian.translate("已切至最充裕号「Main」$suffix", "Switched to \"Main\"$suffix"),
        )
    }

    @Test
    fun representativeStringsAcrossScreensAreCovered() {
        val samples = listOf(
            "返回", "设置与跨端同步", "界面语言 / Language", "主题模式", "外观、语言与浏览器内核",
            "新增 Muse 账号", "编辑账号信息", "单账号代理（选填）", "粘贴导入 Cookie（可选）",
            "快捷指令（点击填入输入框）", "发现新版本 v2.0", "正在下载并校验 SHA-256（42%）…",
            "同步加密口令（上传至少 12 位，与电脑端一致）", "备份加密口令（至少 12 位）",
            "备份加密口令（至少 4 位）", "加密口令至少需要 12 位字符", "请输入至少 4 位解密口令",
            "仅支持 HTTPS WebDAV（或本机 localhost HTTP）", "代理端口无效（需 1–65535）",
            "备份加密迭代次数超出安全允许范围（10,000 ~ 1,000,000）",
            "http://127.0.0.1:7890 或 socks5://user:pass@host:port",
            "保存失败：disk full", "当前端点：socks5://host:1080（密码已隐藏）",
        )
        for (zh in samples) {
            val fa = Persian.translateOnly(zh)
            assertNotNull("no Persian translation for: $zh", fa)
            assertFalse("CJK leaked for $zh -> $fa", cjkRegex.containsMatchIn(fa!!))
        }
    }

    @Test
    fun noLeftoverEnglishOrUnisolatedRanges() {
        assertEquals("زبان رابط کاربری", Persian.translateOnly("界面语言 / Language"))
        val placeholder = Persian.translateOnly("http://127.0.0.1:7890 或 socks5://user:pass@host:port")!!
        assertTrue(placeholder.contains("یا"))
        assertFalse(placeholder.contains(" or "))
        // Numeric ranges are wrapped in LRI/PDI isolates for RTL rendering.
        assertTrue(Persian.translateOnly("代理端口无效（需 1–65535）")!!.contains("\u20661–65535\u2069"))
        assertTrue(
            Persian.translateOnly("备份加密迭代次数超出安全允许范围（10,000 ~ 1,000,000）")!!
                .contains("\u206610,000–1,000,000\u2069"),
        )
    }

    @Test
    fun passphraseWordingMatchesCreateVsRestorePolicy() {
        // Creating (export/push) requires >= 12, restoring (import/pull) still accepts >= 4.
        assertTrue(Persian.translateOnly("备份加密口令（至少 12 位）")!!.contains("12"))
        assertTrue(Persian.translateOnly("同步加密口令（上传至少 12 位，与电脑端一致）")!!.contains("12"))
        assertTrue(Persian.translateOnly("加密口令至少需要 12 位字符")!!.contains("12"))
        assertTrue(Persian.translateOnly("备份加密口令（至少 4 位）")!!.contains("4"))
        assertTrue(Persian.translateOnly("请输入至少 4 位解密口令")!!.contains("4"))
        // The old 4-char creation strings are gone from the table.
        assertFalse(Persian.tableKeys().contains("加密口令至少需要 4 位字符"))
        assertFalse(Persian.tableKeys().contains("同步加密口令（至少 4 位，与电脑端一致）"))
    }

    @Test
    fun unusedDesktopOnlyKeysRemoved() {
        for (key in listOf("你", "指挥官拆任务中…", "群聊完成", "14 天用量", "多账号群聊", "暂无账号")) {
            assertFalse("unused key still present: $key", Persian.tableKeys().contains(key))
        }
    }

    @Test
    fun preservesSpecialRegexCharactersInInterpolatedValues() {
        val name = "A$1\\test"
        val out = Persian.translate(
            "确认删除「$name」及其独立 WebView 登录数据？此操作不可撤销。",
            "Delete $name?",
        )
        assertTrue(out.contains(name))
        assertFalse(cjkRegex.containsMatchIn(out))
    }

    @Test
    fun unmatchedStringFallsBackToEnglishNeverRawChinese() {
        assertEquals("Fallback English", Persian.translate("未收录测试短语XYZ123", "Fallback English"))
        assertNull(Persian.translateOnly("未收录测试短语XYZ123"))
    }

    @Test
    fun proxyPasswordMaskingKeepsLengthAndOffsets() {
        fun mask(raw: String) = ProxyPasswordVisualTransformation.filter(AnnotatedString(raw)).text.text
        assertEquals("socks5://user:••••••@host:1080", mask("socks5://user:secret@host:1080"))
        assertEquals("http://127.0.0.1:7890", mask("http://127.0.0.1:7890"))
        assertEquals("host:1080:user:••••", mask("host:1080:user:pass"))
        assertEquals("", mask(""))
        // Same length => identity offset mapping, editing/cursor unaffected.
        val raw = "socks5://user:secret@host:1080"
        assertEquals(raw.length, mask(raw).length)
    }
}

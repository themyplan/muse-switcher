package org.museswitcher.android.ui

import java.util.Locale

enum class UiLocale { CHINESE, TRADITIONAL_CHINESE, ENGLISH, KOREAN, RUSSIAN, INDONESIAN, PERSIAN }

/**
 * Lightweight locale selection for "system" | "zh-CN" | "zh-TW" | "en-US" | "ko-KR" | "ru-RU" | "id-ID".
 * Unknown system languages use English, as before.
 *
 * Traditional Chinese (zh-TW) is the Simplified text converted by [ZhTw], and Indonesian (id-ID)
 * uses [Indonesian] (falling back to English when unmatched), so call sites keep passing the
 * existing arguments. Chinese system locales for Taiwan, Hong Kong, Macau or the Hant script
 * resolve to Traditional; every other Chinese locale stays Simplified. Android/Java legacy "in"
 * resolves to Indonesian alongside "id".
 */
object AppLang {
    fun resolve(languagePref: String, systemLocale: Locale = Locale.getDefault()): UiLocale {
        return when (languagePref) {
            "zh-CN", "zh" -> UiLocale.CHINESE
            "zh-TW" -> UiLocale.TRADITIONAL_CHINESE
            "en-US", "en" -> UiLocale.ENGLISH
            "ko-KR", "ko" -> UiLocale.KOREAN
            "ru-RU", "ru" -> UiLocale.RUSSIAN
            "id-ID", "id", "in" -> UiLocale.INDONESIAN
            "fa-IR", "fa" -> UiLocale.PERSIAN
            else -> fromSystem(systemLocale)
        }
    }

    private fun fromSystem(locale: Locale): UiLocale = when (locale.language.lowercase(Locale.ROOT)) {
        "zh" -> if (isTraditionalChinese(locale)) UiLocale.TRADITIONAL_CHINESE else UiLocale.CHINESE
        "ko" -> UiLocale.KOREAN
        "ru" -> UiLocale.RUSSIAN
        "id", "in" -> UiLocale.INDONESIAN
        "fa" -> UiLocale.PERSIAN
        else -> UiLocale.ENGLISH
    }

    private fun isTraditionalChinese(locale: Locale): Boolean {
        val script = locale.script.lowercase(Locale.ROOT)
        if (script == "hant") return true
        if (script == "hans") return false
        return locale.country.uppercase(Locale.ROOT) in setOf("TW", "HK", "MO")
    }

    /**
     * [fa] is an explicit Persian override for the rare call site whose Simplified source string
     * is shared with a different meaning elsewhere (e.g. 跟随系统 is «مستقیم» for the proxy chip
     * but «سیستم» for the language/theme pickers), which the zh-keyed table cannot distinguish.
     * Other locales are unaffected.
     */
    fun tr(locale: UiLocale, zh: String, en: String, ko: String, ru: String, fa: String? = null): String = when (locale) {
        UiLocale.CHINESE -> zh
        UiLocale.TRADITIONAL_CHINESE -> ZhTw.convert(zh)
        UiLocale.ENGLISH -> en
        UiLocale.KOREAN -> ko
        UiLocale.RUSSIAN -> ru
        UiLocale.INDONESIAN -> Indonesian.translate(zh, en)
        UiLocale.PERSIAN -> fa ?: Persian.translate(zh, en)
    }

    /** Simplified or Traditional Chinese UI. */
    fun isChinese(locale: UiLocale): Boolean = locale == UiLocale.CHINESE || locale == UiLocale.TRADITIONAL_CHINESE

    /** Right-to-left UI (Persian). */
    fun isRtl(locale: UiLocale): Boolean = locale == UiLocale.PERSIAN
}

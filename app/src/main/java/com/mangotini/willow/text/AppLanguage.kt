package com.mangotini.willow.text

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * App language choice. The default is the phone's language ("system"). The user can also pick
 * one of the 12 translated languages in Settings without changing the phone setting.
 */
object AppLanguage {

    private const val PREFS = "willow_prefs"
    private const val KEY = "app_language"

    /** Tags in the order shown in Settings. Empty tag means "follow the phone". */
    val tags: List<String> = listOf(
        "", "es", "fr", "de", "pt-BR", "hi", "ar", "in", "zh-CN", "ja", "ru", "tr", "it"
    )

    // During Application.attachBaseContext the application context is not always set yet.
    private fun prefs(context: Context) =
        (context.applicationContext ?: context).getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun savedTag(context: Context): String = prefs(context).getString(KEY, "") ?: ""

    fun setTag(context: Context, tag: String) {
        prefs(context).edit().putString(KEY, if (tag in tags) tag else "").apply()
    }

    fun localeFor(tag: String): Locale? =
        if (tag.isBlank()) null else Locale.forLanguageTag(tag)

    /** Applies the chosen app language to the default locale, for dates and numbers. */
    fun applyDefaultLocale(tag: String) {
        val locale = localeFor(tag)
        Locale.setDefault(locale ?: defaultSystemLocale())
    }

    /**
     * The base system locale. On Android this is the phone language; Locale.getDefault() may
     * already have been changed by us, so callers capture the phone locale where needed.
     */
    private fun defaultSystemLocale(): Locale {
        val config = android.content.res.Resources.getSystem().configuration
        return config.locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.getDefault()
    }

    /** Returns a context whose resources use the chosen language, or [base] for "system". */
    fun localized(base: Context): Context {
        val tag = savedTag(base)
        if (tag.isBlank()) return base
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    /** Wraps a base context at app start so every screen, notification and receiver uses the chosen language. */
    fun wrap(base: Context): Context {
        val tag = savedTag(base)
        if (tag.isBlank()) return base
        return localized(base)
    }
}

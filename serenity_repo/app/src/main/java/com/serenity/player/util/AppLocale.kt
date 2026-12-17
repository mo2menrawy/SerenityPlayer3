package com.serenity.player.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

fun Context.withAppLocale(): Context {
    val language = getSharedPreferences("serenity_settings", Context.MODE_PRIVATE)
        .getString("language", "en")
        ?: "en"
    val configuration = Configuration(resources.configuration)
    configuration.setLocale(Locale.forLanguageTag(language))
    return createConfigurationContext(configuration)
}

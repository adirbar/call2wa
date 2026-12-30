package com.wareject.app

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.text.TextUtils
import android.view.View
import java.util.Locale

object LocaleHelper {

    fun resolveLocale(context: Context): Locale {
        return when (Prefs.getAppLanguage(context)) {
            Prefs.LANG_HEBREW -> Locale("iw", "IL")
            Prefs.LANG_ENGLISH -> Locale.ENGLISH
            else -> {
                val sysLocales = Resources.getSystem().configuration.locales
                if (!sysLocales.isEmpty) sysLocales[0] else Locale.getDefault()
            }
        }
    }

    fun wrap(base: Context): Context {
        val targetLocale = resolveLocale(base)
        Locale.setDefault(targetLocale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        config.setLayoutDirection(targetLocale)
        return base.createConfigurationContext(config)
    }

    fun isRtl(context: Context): Boolean {
        val locale = resolveLocale(context)
        val lang = locale.language.lowercase(Locale.ROOT)
        if (lang == "iw" || lang == "he" || lang == "ar" || lang == "fa") return true
        return TextUtils.getLayoutDirectionFromLocale(locale) == View.LAYOUT_DIRECTION_RTL
    }

    fun applyLayoutDirection(activity: Activity) {
        val dir = if (isRtl(activity)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        activity.window.decorView.layoutDirection = dir
    }
}

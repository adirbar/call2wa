package com.wareject.app

import android.content.Context
import org.json.JSONArray

object Prefs {
    private const val PREFS_NAME = "call2wa_prefs"

    private const val KEY_ENABLED = "enabled"
    private const val KEY_FLOATING_ENABLED = "floating_enabled"
    private const val KEY_FLOATING_STYLE = "floating_style"
    private const val KEY_FLOATING_SIZE = "floating_size"
    private const val KEY_FLOATING_SIDE = "floating_side"
    private const val KEY_FLOATING_Y_FRACTION = "floating_y_fraction"
    private const val KEY_POST_REJECT_ENABLED = "post_reject_enabled"
    private const val KEY_CONTACTS_ONLY = "contacts_only"
    private const val KEY_WA_FLAVOR = "wa_flavor"
    private const val KEY_COUNTRY_CODE = "country_code"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_TEMPLATES_JSON = "templates_json"

    const val STYLE_CIRCLE = "circle"
    const val STYLE_PILL = "pill"

    const val SIZE_SMALL = "small"
    const val SIZE_MEDIUM = "medium"
    const val SIZE_LARGE = "large"

    const val SIDE_RIGHT = "right"
    const val SIDE_LEFT = "left"

    const val WA_AUTO = "auto"
    const val WA_REGULAR = "regular"
    const val WA_BUSINESS = "business"

    const val LANG_SYSTEM = "system"
    const val LANG_HEBREW = "iw"
    const val LANG_ENGLISH = "en"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, value).apply()
    }

    fun isFloatingEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FLOATING_ENABLED, true)

    fun setFloatingEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_FLOATING_ENABLED, value).apply()
    }

    fun getFloatingStyle(context: Context): String =
        prefs(context).getString(KEY_FLOATING_STYLE, STYLE_CIRCLE) ?: STYLE_CIRCLE

    fun setFloatingStyle(context: Context, style: String) {
        prefs(context).edit().putString(KEY_FLOATING_STYLE, style).apply()
    }

    fun getFloatingSize(context: Context): String =
        prefs(context).getString(KEY_FLOATING_SIZE, SIZE_MEDIUM) ?: SIZE_MEDIUM

    fun setFloatingSize(context: Context, size: String) {
        prefs(context).edit().putString(KEY_FLOATING_SIZE, size).apply()
    }

    fun getFloatingSide(context: Context): String =
        prefs(context).getString(KEY_FLOATING_SIDE, SIDE_RIGHT) ?: SIDE_RIGHT

    fun setFloatingSide(context: Context, side: String) {
        prefs(context).edit().putString(KEY_FLOATING_SIDE, side).apply()
    }

    fun getFloatingYFraction(context: Context): Float =
        prefs(context).getFloat(KEY_FLOATING_Y_FRACTION, 0.45f).coerceIn(0.08f, 0.85f)

    fun setFloatingYFraction(context: Context, fraction: Float) {
        prefs(context).edit().putFloat(KEY_FLOATING_Y_FRACTION, fraction.coerceIn(0.08f, 0.85f)).apply()
    }

    fun isPostRejectEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_POST_REJECT_ENABLED, false)

    fun setPostRejectEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_POST_REJECT_ENABLED, value).apply()
    }

    fun isContactsOnly(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CONTACTS_ONLY, false)

    fun setContactsOnly(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_CONTACTS_ONLY, value).apply()
    }

    fun getWhatsAppFlavor(context: Context): String =
        prefs(context).getString(KEY_WA_FLAVOR, WA_AUTO) ?: WA_AUTO

    fun setWhatsAppFlavor(context: Context, flavor: String) {
        prefs(context).edit().putString(KEY_WA_FLAVOR, flavor).apply()
    }

    fun getCountryCode(context: Context): String =
        prefs(context).getString(KEY_COUNTRY_CODE, "972") ?: "972"

    fun setCountryCode(context: Context, code: String) {
        val clean = code.filter { it.isDigit() }.ifEmpty { "972" }
        prefs(context).edit().putString(KEY_COUNTRY_CODE, clean).apply()
    }

    fun getAppLanguage(context: Context): String =
        prefs(context).getString(KEY_APP_LANGUAGE, LANG_SYSTEM) ?: LANG_SYSTEM

    fun setAppLanguage(context: Context, lang: String) {
        prefs(context).edit().putString(KEY_APP_LANGUAGE, lang).apply()
    }

    fun getDefaultTemplates(context: Context): List<String> = listOf(
        context.getString(R.string.default_tpl_1),
        context.getString(R.string.default_tpl_2),
        context.getString(R.string.default_tpl_3),
        context.getString(R.string.default_tpl_4)
    )

    fun getTemplates(context: Context): MutableList<String> {
        val raw = prefs(context).getString(KEY_TEMPLATES_JSON, null)
            ?: return getDefaultTemplates(context).toMutableList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) list.add(item)
            }
            if (list.isEmpty()) getDefaultTemplates(context).toMutableList() else list
        } catch (_: Exception) {
            getDefaultTemplates(context).toMutableList()
        }
    }

    fun saveTemplates(context: Context, templates: List<String>) {
        val arr = JSONArray()
        templates.map { it.trim() }.filter { it.isNotEmpty() }.forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_TEMPLATES_JSON, arr.toString()).apply()
    }

    fun resetTemplates(context: Context) {
        prefs(context).edit().remove(KEY_TEMPLATES_JSON).apply()
    }
}

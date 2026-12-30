package com.wareject.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.net.URLEncoder

object Prefs {
    private const val FILE_NAME = "wa_reject_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_FLOATING_ENABLED = "floating_enabled"
    private const val KEY_POST_REJECT_ENABLED = "post_reject_enabled"
    private const val KEY_REJECTED_ONLY = "rejected_only"
    private const val KEY_CONTACTS_ONLY = "contacts_only"
    private const val KEY_WA_MODE = "wa_mode" // "auto", "whatsapp", "business"
    private const val KEY_COUNTRY_CODE = "country_code"
    private const val KEY_TEMPLATES = "templates"
    private const val KEY_LAST_STATE = "last_state"
    private const val KEY_LAST_CALL_DATE = "last_call_date"
    private const val KEY_LAST_FLOATING_REJECT = "last_floating_reject"
    private const val KEY_FLOATING_Y = "floating_y"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isFloatingButtonEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FLOATING_ENABLED, true)

    fun setFloatingButtonEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FLOATING_ENABLED, enabled).apply()
    }

    fun isPostRejectPopupEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_POST_REJECT_ENABLED, true)

    fun setPostRejectPopupEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_POST_REJECT_ENABLED, enabled).apply()
    }

    fun isRejectedOnly(context: Context): Boolean =
        prefs(context).getBoolean(KEY_REJECTED_ONLY, true)

    fun setRejectedOnly(context: Context, rejectedOnly: Boolean) {
        prefs(context).edit().putBoolean(KEY_REJECTED_ONLY, rejectedOnly).apply()
    }

    fun isContactsOnly(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CONTACTS_ONLY, false)

    fun setContactsOnly(context: Context, contactsOnly: Boolean) {
        prefs(context).edit().putBoolean(KEY_CONTACTS_ONLY, contactsOnly).apply()
    }

    fun getWaMode(context: Context): String =
        prefs(context).getString(KEY_WA_MODE, "auto") ?: "auto"

    fun setWaMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_WA_MODE, mode).apply()
    }

    fun getDefaultCountryCode(context: Context): String =
        prefs(context).getString(KEY_COUNTRY_CODE, "972") ?: "972"

    fun setDefaultCountryCode(context: Context, code: String) {
        val cleaned = code.replace(Regex("[^\\d]"), "")
        prefs(context).edit().putString(KEY_COUNTRY_CODE, cleaned).apply()
    }

    fun getTemplates(context: Context): List<String> {
        val defaults = context.resources.getStringArray(R.array.default_templates).toList()
        val raw = prefs(context).getString(KEY_TEMPLATES, null) ?: return defaults
        return raw.lines().map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { defaults }
    }

    fun setTemplates(context: Context, lines: List<String>) {
        val cleaned = lines.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) {
            prefs(context).edit().remove(KEY_TEMPLATES).apply()
        } else {
            prefs(context).edit().putString(KEY_TEMPLATES, cleaned.joinToString("\n")).apply()
        }
    }

    fun getLastPhoneState(context: Context): String =
        prefs(context).getString(KEY_LAST_STATE, "") ?: ""

    fun setLastPhoneState(context: Context, state: String) {
        prefs(context).edit().putString(KEY_LAST_STATE, state).apply()
    }

    fun getLastHandledCallDate(context: Context): Long =
        prefs(context).getLong(KEY_LAST_CALL_DATE, 0L)

    fun setLastHandledCallDate(context: Context, date: Long) {
        prefs(context).edit().putLong(KEY_LAST_CALL_DATE, date).apply()
    }

    fun getLastFloatingRejectTime(context: Context): Long =
        prefs(context).getLong(KEY_LAST_FLOATING_REJECT, 0L)

    fun setLastFloatingRejectTime(context: Context, timeMs: Long) {
        prefs(context).edit().putLong(KEY_LAST_FLOATING_REJECT, timeMs).apply()
    }

    fun getFloatingY(context: Context, defaultY: Int): Int =
        prefs(context).getInt(KEY_FLOATING_Y, defaultY)

    fun setFloatingY(context: Context, y: Int) {
        prefs(context).edit().putInt(KEY_FLOATING_Y, y).apply()
    }

    fun isSavedContact(context: Context, number: String, cachedLookupUri: String? = null): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number)
            )
            return try {
                context.contentResolver.query(
                    lookupUri,
                    arrayOf(ContactsContract.PhoneLookup._ID),
                    null,
                    null,
                    null
                )?.use { c -> c.moveToFirst() } ?: false
            } catch (_: Exception) {
                false
            }
        }
        return !cachedLookupUri.isNullOrBlank()
    }

    fun lookupContactName(context: Context, number: String): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(number)
        )
        return try {
            context.contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun normalizePhone(context: Context, rawPhone: String): String {
        var digits = rawPhone.replace(Regex("[^\\d]"), "")
        val countryCode = getDefaultCountryCode(context).replace(Regex("[^\\d]"), "")
        if (digits.startsWith("00")) {
            digits = digits.removePrefix("00")
        } else if (digits.startsWith("0") && countryCode.isNotEmpty() && digits.length in 9..11) {
            digits = countryCode + digits.substring(1)
        }
        return digits
    }

    fun openWhatsApp(context: Context, rawPhone: String, message: String) {
        val phone = normalizePhone(context, rawPhone)
        if (phone.isEmpty()) {
            Toast.makeText(context, context.getString(R.string.toast_invalid_phone), Toast.LENGTH_SHORT).show()
            return
        }

        val url = if (message.isNotBlank()) {
            val encoded = URLEncoder.encode(message, "UTF-8")
            "https://api.whatsapp.com/send?phone=$phone&text=$encoded"
        } else {
            "https://api.whatsapp.com/send?phone=$phone"
        }

        val targetPackage = resolveWhatsAppPackage(context)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (targetPackage != null) {
                setPackage(targetPackage)
            }
        }

        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(fallback)
            } catch (_: Exception) {
                Toast.makeText(context, context.getString(R.string.toast_whatsapp_not_found), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun resolveWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        val mode = getWaMode(context)
        return when (mode) {
            "whatsapp" -> if (isInstalled(pm, "com.whatsapp")) "com.whatsapp" else null
            "business" -> if (isInstalled(pm, "com.whatsapp.w4b")) "com.whatsapp.w4b" else null
            else -> when {
                isInstalled(pm, "com.whatsapp") -> "com.whatsapp"
                isInstalled(pm, "com.whatsapp.w4b") -> "com.whatsapp.w4b"
                else -> null
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun isInstalled(pm: PackageManager, pkg: String): Boolean {
        return try {
            pm.getPackageInfo(pkg, 0)
            true
        } catch (_: Exception) {
            false
        }
    }
}

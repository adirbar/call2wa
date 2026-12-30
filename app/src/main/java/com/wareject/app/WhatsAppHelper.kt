package com.wareject.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.core.content.ContextCompat

object WhatsAppHelper {

    private const val PKG_WA_REGULAR = "com.whatsapp"
    private const val PKG_WA_BUSINESS = "com.whatsapp.w4b"

    fun normalizeNumber(raw: String, countryCode: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val hasPlus = trimmed.startsWith("+")
        var digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return ""

        val cleanCode = countryCode.filter { it.isDigit() }.ifEmpty { "972" }

        if (!hasPlus) {
            when {
                digits.startsWith("00") -> digits = digits.drop(2)
                digits.startsWith("0") -> digits = cleanCode + digits.drop(1)
            }
        }
        return digits
    }

    fun lookupContactName(context: Context, phone: String): String? {
        if (phone.isBlank()) return null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phone)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun isSavedContact(context: Context, phone: String): Boolean =
        lookupContactName(context, phone) != null

    private fun isInstalled(context: Context, pkg: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun resolvePackage(context: Context): String? {
        val flavor = Prefs.getWhatsAppFlavor(context)
        val hasRegular = isInstalled(context, PKG_WA_REGULAR)
        val hasBusiness = isInstalled(context, PKG_WA_BUSINESS)
        return when (flavor) {
            Prefs.WA_REGULAR -> if (hasRegular) PKG_WA_REGULAR else if (hasBusiness) PKG_WA_BUSINESS else null
            Prefs.WA_BUSINESS -> if (hasBusiness) PKG_WA_BUSINESS else if (hasRegular) PKG_WA_REGULAR else null
            else -> if (hasRegular) PKG_WA_REGULAR else if (hasBusiness) PKG_WA_BUSINESS else null
        }
    }

    fun openChat(context: Context, rawPhone: String, message: String?): Boolean {
        val normalized = normalizeNumber(rawPhone, Prefs.getCountryCode(context))
        if (normalized.isEmpty()) {
            Toast.makeText(context, R.string.toast_invalid_number, Toast.LENGTH_SHORT).show()
            return false
        }

        val uriBuilder = Uri.parse("https://api.whatsapp.com/send").buildUpon()
            .appendQueryParameter("phone", normalized)
        if (!message.isNullOrBlank()) {
            uriBuilder.appendQueryParameter("text", message)
        }
        val uri = uriBuilder.build()

        val pkg = resolvePackage(context)
        if (pkg == null) {
            Toast.makeText(context, R.string.toast_wa_not_found, Toast.LENGTH_LONG).show()
            return false
        }

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            Toast.makeText(context, R.string.toast_wa_not_found, Toast.LENGTH_LONG).show()
            false
        }
    }
}

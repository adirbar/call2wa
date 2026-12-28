package com.wareject.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CallLog
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class CallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        if (!Prefs.isEnabled(context)) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val prevState = Prefs.getLastPhoneState(context)
        Prefs.setLastPhoneState(context, state)

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                @Suppress("DEPRECATION")
                val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                if (!incomingNumber.isNullOrBlank() &&
                    incomingNumber.any { it.isDigit() } &&
                    Prefs.isFloatingButtonEnabled(context) &&
                    Settings.canDrawOverlays(context)
                ) {
                    val serviceIntent = Intent(context, FloatingCallService::class.java).apply {
                        putExtra(FloatingCallService.EXTRA_PHONE, incomingNumber)
                    }
                    try {
                        ContextCompat.startForegroundService(context, serviceIntent)
                    } catch (_: Exception) {
                    }
                }
            }

            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                context.stopService(Intent(context, FloatingCallService::class.java))
            }

            TelephonyManager.EXTRA_STATE_IDLE -> {
                context.stopService(Intent(context, FloatingCallService::class.java))

                // אם השיחה נדחתה כרגע דרך הכפתור הצף — אל תקפיץ תפריט כפול
                val recentlyHandledByFloating =
                    System.currentTimeMillis() - Prefs.getLastFloatingRejectTime(context) < 10_000L

                if (prevState == TelephonyManager.EXTRA_STATE_RINGING &&
                    Prefs.isPostRejectPopupEnabled(context) &&
                    !recentlyHandledByFloating
                ) {
                    val pendingResult = goAsync()
                    val appCtx = context.applicationContext

                    Executors.newSingleThreadExecutor().execute {
                        try {
                            Thread.sleep(900)
                            checkCallLogAndLaunch(appCtx)
                        } catch (_: Exception) {
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    private fun checkCallLogAndLaunch(context: Context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val projection = arrayOf(
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.CACHED_LOOKUP_URI
        )

        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return

            val number = cursor.getString(0) ?: ""
            val cachedName = cursor.getString(1) ?: ""
            val type = cursor.getInt(2)
            val callDate = cursor.getLong(3)
            val cachedLookupUri = cursor.getString(4)

            val now = System.currentTimeMillis()
            if (callDate == Prefs.getLastHandledCallDate(context)) return
            if (now - callDate > 90_000L) return

            val rejectedOnly = Prefs.isRejectedOnly(context)
            val isTargetType = if (rejectedOnly) {
                type == CallLog.Calls.REJECTED_TYPE
            } else {
                type == CallLog.Calls.REJECTED_TYPE || type == CallLog.Calls.MISSED_TYPE
            }

            if (!isTargetType || !number.any { it.isDigit() }) return

            if (Prefs.isContactsOnly(context) && !Prefs.isSavedContact(context, number, cachedLookupUri)) {
                return
            }

            Prefs.setLastHandledCallDate(context, callDate)

            val popupIntent = Intent(context, QuickReplyActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(QuickReplyActivity.EXTRA_PHONE, number)
                putExtra(QuickReplyActivity.EXTRA_NAME, cachedName)
            }
            context.startActivity(popupIntent)
        }
    }
}

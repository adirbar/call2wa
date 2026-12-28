package com.wareject.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CallLog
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

        // מזהה מעבר ישיר מצלצול לניתוק (בלי שהשיחה נענתה דרך OFFHOOK)
        if (prevState == TelephonyManager.EXTRA_STATE_RINGING &&
            state == TelephonyManager.EXTRA_STATE_IDLE
        ) {
            val pendingResult = goAsync()
            val appCtx = context.applicationContext

            Executors.newSingleThreadExecutor().execute {
                try {
                    // המתנה קצרה כדי שאנדרואיד יספיק לכתוב את הרשומה ליומן השיחות
                    Thread.sleep(900)
                    checkCallLogAndLaunch(appCtx)
                } catch (_: Exception) {
                } finally {
                    pendingResult.finish()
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
            CallLog.Calls.DATE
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

            // מניעת פתיחה כפולה לאותה שיחה או לשיחה ישנה
            val now = System.currentTimeMillis()
            if (callDate == Prefs.getLastHandledCallDate(context)) return
            if (now - callDate > 90_000L) return

            val rejectedOnly = Prefs.isRejectedOnly(context)
            val isTargetType = if (rejectedOnly) {
                type == CallLog.Calls.REJECTED_TYPE
            } else {
                type == CallLog.Calls.REJECTED_TYPE || type == CallLog.Calls.MISSED_TYPE
            }

            // מדלג על מספרים חסויים (ללא ספרות)
            if (!isTargetType || !number.any { it.isDigit() }) return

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

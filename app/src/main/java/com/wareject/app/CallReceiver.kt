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

    companion object {
        @Volatile private var wasRinging = false
        @Volatile private var wasAnswered = false
        @Volatile private var lastIncomingNumber: String? = null
        @Volatile private var lastTriggerTimeMs: Long = 0L

        private val executor = Executors.newSingleThreadExecutor()
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        if (!Prefs.isEnabled(context)) {
            FloatingCallService.stop(context)
            return
        }

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        @Suppress("DEPRECATION")
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                wasRinging = true
                wasAnswered = false
                if (!incomingNumber.isNullOrBlank()) {
                    lastIncomingNumber = incomingNumber
                }

                val number = lastIncomingNumber
                if (!number.isNullOrBlank() && Prefs.isFloatingEnabled(context)) {
                    val contactName = WhatsAppHelper.lookupContactName(context, number)
                    if (!Prefs.isContactsOnly(context) || contactName != null) {
                        FloatingCallService.startForCall(context, number, contactName)
                    }
                }
            }

            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                wasAnswered = true
                FloatingCallService.stop(context)
            }

            TelephonyManager.EXTRA_STATE_IDLE -> {
                FloatingCallService.stop(context)
                val shouldCheckPostReject = wasRinging && !wasAnswered && Prefs.isPostRejectEnabled(context)
                val candidateNumber = lastIncomingNumber
                wasRinging = false
                wasAnswered = false
                lastIncomingNumber = null

                if (shouldCheckPostReject) {
                    val pendingResult = goAsync()
                    val appCtx = context.applicationContext
                    executor.execute {
                        try {
                            Thread.sleep(750L)
                            handlePostRejectCheck(appCtx, candidateNumber)
                        } catch (_: Exception) {
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    private fun handlePostRejectCheck(context: Context, fallbackNumber: String?) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val now = System.currentTimeMillis()
        if (now - lastTriggerTimeMs < 3_000L) return

        val projection = arrayOf(
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.CACHED_NAME
        )

        val cursor = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        ) ?: return

        cursor.use { c ->
            if (!c.moveToFirst()) return
            val type = c.getInt(1)
            val date = c.getLong(2)
            val logNumber = c.getString(0)?.takeIf { it.isNotBlank() } ?: fallbackNumber ?: return
            val cachedName = c.getString(3)?.takeIf { it.isNotBlank() }

            // Strictly trigger ONLY on active REJECTED_TYPE within the last 12 seconds (ignore MISSED_TYPE)
            if (type != CallLog.Calls.REJECTED_TYPE) return
            if (now - date > 12_000L) return

            val contactName = WhatsAppHelper.lookupContactName(context, logNumber) ?: cachedName
            if (Prefs.isContactsOnly(context) && WhatsAppHelper.lookupContactName(context, logNumber) == null) {
                return
            }

            lastTriggerTimeMs = now
            val qrIntent = Intent(context, QuickReplyActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(QuickReplyActivity.EXTRA_PHONE, logNumber)
                putExtra(QuickReplyActivity.EXTRA_NAME, contactName)
                putExtra(QuickReplyActivity.EXTRA_FROM_CALL, true)
            }
            context.startActivity(qrIntent)
        }
    }
}

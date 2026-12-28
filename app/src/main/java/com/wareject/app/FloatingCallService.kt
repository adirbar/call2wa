package com.wareject.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors
import kotlin.math.abs

class FloatingCallService : Service() {

    companion object {
        const val EXTRA_PHONE = "extra_phone"
        const val EXTRA_IS_TEST = "extra_is_test"
        private const val CHANNEL_ID = "wa_floating_call"
        private const val NOTIF_ID = 2042
        private const val SAFETY_TIMEOUT_MS = 65_000L
    }

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private val safetyStopRunnable = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // חובה לקרוא מיד ל-startForeground כדי למנוע קריסה באנדרואיד 8+
        startForegroundCompat()

        val phone = intent?.getStringExtra(EXTRA_PHONE).orEmpty()
        val isTest = intent?.getBooleanExtra(EXTRA_IS_TEST, false) ?: false

        if (phone.isBlank() || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        mainHandler.removeCallbacks(safetyStopRunnable)
        mainHandler.postDelayed(safetyStopRunnable, SAFETY_TIMEOUT_MS)

        executor.execute {
            if (!isTest && Prefs.isContactsOnly(this) && !Prefs.isSavedContact(this, phone)) {
                mainHandler.post { stopSelf() }
                return@execute
            }

            val callerName = if (isTest) {
                "שיחת בדיקה"
            } else {
                Prefs.lookupContactName(this, phone).orEmpty()
            }

            mainHandler.post { showFloatingPill(phone, callerName, isTest) }
        }

        return START_NOT_STICKY
    }

    private fun startForegroundCompat() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "כפתור דחייה צף בזמן שיחה",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            setShowBadge(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(channel)

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setContentTitle("דחייה מהירה בווטסאפ זמינה")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setSilent(true)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun showFloatingPill(phone: String, callerName: String, isTest: Boolean) {
        removeOverlay()

        @Suppress("DEPRECATION")
        val layoutFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON

        val defaultY = (resources.displayMetrics.heightPixels * 0.28f).toInt()
        val savedY = Prefs.getFloatingY(this, defaultY)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            layoutFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.RIGHT
            x = dp(12)
            y = savedY
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            elevation = dp(8).toFloat()
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#128C7E"))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), Color.parseColor("#25D366"))
            }
            setPadding(dp(14), dp(10), dp(10), dp(10))
        }

        val actionLabel = TextView(this).apply {
            text = "💬 דחה ב-WA"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(6), dp(2), dp(6), dp(2))
        }

        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#CCFFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(dp(8), dp(2), dp(4), dp(2))
            setOnClickListener { stopSelf() }
        }

        container.addView(actionLabel)
        container.addView(closeBtn)

        // תמיכה בגרירה אנכית (למקרה שהכפתור מפריע לחייגן) ובלחיצה קצרה לדחייה
        var initialY = 0
        var initialTouchY = 0f
        var initialTouchX = 0f
        var isDragging = false

        actionLabel.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialY = params.y
                    initialTouchY = event.rawY
                    initialTouchX = event.rawX
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dy = (event.rawY - initialTouchY).toInt()
                    val dx = (event.rawX - initialTouchX).toInt()
                    if (abs(dy) > dp(8) || abs(dx) > dp(8)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val maxY = (resources.displayMetrics.heightPixels - dp(120)).coerceAtLeast(dp(60))
                        params.y = (initialY + dy).coerceIn(dp(40), maxY)
                        try {
                            windowManager.updateViewLayout(container, params)
                        } catch (_: Exception) {
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (isDragging) {
                        Prefs.setFloatingY(this, params.y)
                    } else {
                        rejectCallAndOpenMenu(phone, callerName, isTest)
                    }
                    true
                }

                else -> false
            }
        }

        overlayView = container
        try {
            windowManager.addView(container, params)
        } catch (_: Exception) {
            overlayView = null
            stopSelf()
        }
    }

    private fun rejectCallAndOpenMenu(phone: String, callerName: String, isTest: Boolean) {
        removeOverlay()
        mainHandler.removeCallbacks(safetyStopRunnable)

        if (!isTest) {
            // מונע מ-CallReceiver להקפיץ את התפריט פעם שנייה אחרי הניתוק
            Prefs.setLastFloatingRejectTime(this, System.currentTimeMillis())
            endIncomingCall()
        }

        // השהיה קצרה (350ms) כדי שמסך החייגן ייסגר לפני פתיחת התפריט מעל המסך הנעול
        val delayMs = if (isTest) 0L else 350L
        mainHandler.postDelayed({
            val popupIntent = Intent(applicationContext, QuickReplyActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(QuickReplyActivity.EXTRA_PHONE, phone)
                putExtra(QuickReplyActivity.EXTRA_NAME, callerName)
            }
            try {
                applicationContext.startActivity(popupIntent)
            } catch (_: Exception) {
            }
            stopSelf()
        }, delayMs)
    }

    @Suppress("DEPRECATION")
    private fun endIncomingCall() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ANSWER_PHONE_CALLS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(this, "נדרשת הרשאת דחיית שיחות באפליקציה", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val tm = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            tm.endCall()
        } catch (_: Exception) {
        }
    }

    private fun removeOverlay() {
        overlayView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }
        overlayView = null
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(safetyStopRunnable)
        removeOverlay()
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
}

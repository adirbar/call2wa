package com.wareject.app

import android.Manifest
import android.animation.ValueAnimator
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
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kotlin.math.abs

class FloatingCallService : Service() {

    companion object {
        const val EXTRA_PHONE = "extra_phone"
        const val EXTRA_NAME = "extra_name"
        const val EXTRA_IS_TEST = "extra_is_test"

        private const val CHANNEL_ID = "call2wa_floating_channel"
        private const val NOTIF_ID = 2042
        private const val TEST_TIMEOUT_MS = 45_000L

        @Volatile
        var isTestActive: Boolean = false
            private set

        fun startForCall(context: Context, phone: String, name: String?) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingCallService::class.java).apply {
                putExtra(EXTRA_PHONE, phone)
                putExtra(EXTRA_NAME, name)
                putExtra(EXTRA_IS_TEST, false)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun startTest(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingCallService::class.java).apply {
                putExtra(EXTRA_PHONE, "0500000000")
                putExtra(EXTRA_NAME, context.getString(R.string.test_caller_name))
                putExtra(EXTRA_IS_TEST, true)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            isTestActive = false
            context.stopService(Intent(context, FloatingCallService::class.java))
        }

        fun stopIfTest(context: Context) {
            if (isTestActive) {
                isTestActive = false
                context.stopService(Intent(context, FloatingCallService::class.java))
            }
        }
    }

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable { stopSelf() }

    private var currentPhone: String = ""
    private var currentName: String? = null
    private var isTestMode: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val localizedCtx = LocaleHelper.wrap(this)
        startForegroundSafe(localizedCtx)

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        currentPhone = intent?.getStringExtra(EXTRA_PHONE).orEmpty()
        currentName = intent?.getStringExtra(EXTRA_NAME)
        isTestMode = intent?.getBooleanExtra(EXTRA_IS_TEST, false) ?: false
        isTestActive = isTestMode

        mainHandler.removeCallbacks(autoStopRunnable)
        if (isTestMode) {
            mainHandler.postDelayed(autoStopRunnable, TEST_TIMEOUT_MS)
        }

        showOverlay(localizedCtx)
        return START_NOT_STICKY
    }

    private fun startForegroundSafe(ctx: Context) {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                ctx.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }

        val notifBuilder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(ctx, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(ctx)
        }

        val notification = notifBuilder
            .setContentTitle(ctx.getString(R.string.notif_title))
            .setContentText(ctx.getString(R.string.notif_text))
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun showOverlay(ctx: Context) {
        removeOverlay()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val style = Prefs.getFloatingStyle(ctx)
        val view = if (style == Prefs.STYLE_PILL) {
            buildPillView(ctx)
        } else {
            buildCircleView(ctx)
        }

        val dm = resources.displayMetrics
        val screenW = dm.widthPixels
        val screenH = dm.heightPixels
        val edgeMargin = UiKit.dp(ctx, 12)

        view.measure(
            View.MeasureSpec.makeMeasureSpec(screenW, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(screenH, View.MeasureSpec.AT_MOST)
        )
        val viewW = view.measuredWidth.coerceAtLeast(UiKit.dp(ctx, 64))
        val viewH = view.measuredHeight.coerceAtLeast(UiKit.dp(ctx, 64))

        val savedSide = Prefs.getFloatingSide(ctx)
        val initialX = if (savedSide == Prefs.SIDE_LEFT) {
            edgeMargin
        } else {
            (screenW - viewW - edgeMargin).coerceAtLeast(edgeMargin)
        }
        val initialY = (Prefs.getFloatingYFraction(ctx) * screenH).toInt()
            .coerceIn(UiKit.dp(ctx, 48), (screenH - viewH - UiKit.dp(ctx, 48)).coerceAtLeast(UiKit.dp(ctx, 48)))

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        @Suppress("RtlHardcoded")
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            // Explicit LEFT gravity guarantees rawX coordinates work identically in RTL & LTR
            gravity = Gravity.TOP or Gravity.LEFT
            x = initialX
            y = initialY
        }

        layoutParams = params
        overlayView = view

        try {
            windowManager.addView(view, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun buildCircleView(ctx: Context): View {
        val wrapperSize = UiKit.dp(ctx, 70)
        val circleSize = UiKit.dp(ctx, 58)
        val closeSize = UiKit.dp(ctx, 22)

        val wrapper = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(wrapperSize, wrapperSize)
        }

        val mainCircle = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            elevation = UiKit.dp(ctx, 8).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#128C7E"))
                setStroke(UiKit.dp(ctx, 2), Color.parseColor("#25D366"))
            }
            layoutParams = FrameLayout.LayoutParams(circleSize, circleSize).apply {
                gravity = Gravity.BOTTOM or Gravity.START
            }
        }

        val iconView = TextView(ctx).apply {
            text = "💬"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
        }
        val waLabel = TextView(ctx).apply {
            text = "WA"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        mainCircle.addView(iconView)
        mainCircle.addView(waLabel)

        val closeBadge = TextView(ctx).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(null, Typeface.BOLD)
            elevation = UiKit.dp(ctx, 10).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E6263238"))
                setStroke(UiKit.dp(ctx, 1), Color.WHITE)
            }
            layoutParams = FrameLayout.LayoutParams(closeSize, closeSize).apply {
                gravity = Gravity.TOP or Gravity.END
            }
            setOnClickListener { stopSelf() }
        }

        attachDragAndTap(ctx, mainCircle) { onRejectTapped() }

        wrapper.addView(mainCircle)
        wrapper.addView(closeBadge)
        return wrapper
    }

    private fun buildPillView(ctx: Context): View {
        val pill = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            elevation = UiKit.dp(ctx, 8).toFloat()
            layoutDirection = if (LocaleHelper.isRtl(ctx)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = UiKit.dp(ctx, 28).toFloat()
                setColor(Color.parseColor("#128C7E"))
                setStroke(UiKit.dp(ctx, 2), Color.parseColor("#25D366"))
            }
        }

        val actionArea = TextView(ctx).apply {
            text = "💬  ${ctx.getString(R.string.floating_pill_label)}"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
            setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 11), UiKit.dp(ctx, 10), UiKit.dp(ctx, 11))
        }

        val divider = View(ctx).apply {
            setBackgroundColor(Color.parseColor("#55FFFFFF"))
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(ctx, 1), UiKit.dp(ctx, 20))
        }

        val closeArea = TextView(ctx).apply {
            text = "✕"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 11), UiKit.dp(ctx, 14), UiKit.dp(ctx, 11))
            setOnClickListener { stopSelf() }
        }

        attachDragAndTap(ctx, actionArea) { onRejectTapped() }

        pill.addView(actionArea)
        pill.addView(divider)
        pill.addView(closeArea)
        return pill
    }

    private fun attachDragAndTap(ctx: Context, target: View, onTap: () -> Unit) {
        val touchSlop = UiKit.dp(ctx, 8)
        val edgeMargin = UiKit.dp(ctx, 12)

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var dragging = false

        target.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            val root = overlayView ?: return@setOnTouchListener false
            val dm = resources.displayMetrics
            val screenW = dm.widthPixels
            val screenH = dm.heightPixels
            val viewW = root.width.coerceAtLeast(UiKit.dp(ctx, 60))
            val viewH = root.height.coerceAtLeast(UiKit.dp(ctx, 60))

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = lp.x
                    startY = lp.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        lp.x = (startX + dx).coerceIn(0, (screenW - viewW).coerceAtLeast(0))
                        lp.y = (startY + dy).coerceIn(
                            UiKit.dp(ctx, 24),
                            (screenH - viewH - UiKit.dp(ctx, 24)).coerceAtLeast(UiKit.dp(ctx, 24))
                        )
                        try {
                            windowManager.updateViewLayout(root, lp)
                        } catch (_: Exception) {
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        val centerX = lp.x + viewW / 2
                        val snapLeft = centerX < screenW / 2
                        val targetX = if (snapLeft) {
                            edgeMargin
                        } else {
                            (screenW - viewW - edgeMargin).coerceAtLeast(edgeMargin)
                        }

                        Prefs.setFloatingSide(ctx, if (snapLeft) Prefs.SIDE_LEFT else Prefs.SIDE_RIGHT)
                        Prefs.setFloatingYFraction(ctx, lp.y.toFloat() / screenH.toFloat())

                        ValueAnimator.ofInt(lp.x, targetX).apply {
                            duration = 180
                            interpolator = DecelerateInterpolator()
                            addUpdateListener { anim ->
                                val currentRoot = overlayView ?: return@addUpdateListener
                                lp.x = anim.animatedValue as Int
                                try {
                                    windowManager.updateViewLayout(currentRoot, lp)
                                } catch (_: Exception) {
                                }
                            }
                            start()
                        }
                    } else {
                        onTap()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun onRejectTapped() {
        if (!isTestMode) {
            endIncomingCall()
        }
        val phone = currentPhone
        val name = currentName
        val fromCall = !isTestMode

        stopSelf()

        val qrIntent = Intent(this, QuickReplyActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(QuickReplyActivity.EXTRA_PHONE, phone)
            putExtra(QuickReplyActivity.EXTRA_NAME, name)
            putExtra(QuickReplyActivity.EXTRA_FROM_CALL, fromCall)
        }
        startActivity(qrIntent)
    }

    private fun endIncomingCall() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ANSWER_PHONE_CALLS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        try {
            val tm = getSystemService(TELECOM_SERVICE) as? TelecomManager
            @Suppress("DEPRECATION")
            tm?.endCall()
        } catch (_: Exception) {
        }
    }

    private fun removeOverlay() {
        overlayView?.let { v ->
            try {
                windowManager.removeView(v)
            } catch (_: Exception) {
            }
        }
        overlayView = null
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(autoStopRunnable)
        isTestActive = false
        removeOverlay()
        super.onDestroy()
    }
}

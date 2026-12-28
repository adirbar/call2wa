package com.wareject.app

import android.app.KeyguardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class QuickReplyActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PHONE = "extra_phone"
        const val EXTRA_NAME = "extra_name"
        private const val AUTO_CLOSE_MS = 15_000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private val autoCloseRunnable = Runnable { finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableShowOverLockScreen()

        val phone = intent.getStringExtra(EXTRA_PHONE)
        val callerName = intent.getStringExtra(EXTRA_NAME).orEmpty()

        if (phone.isNullOrBlank()) {
            finish()
            return
        }

        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        setContentView(buildPopupView(phone, callerName))

        // סגירה אוטומטית כדי לא להשאיר את המסך דולק במקרה של התעלמות
        handler.postDelayed(autoCloseRunnable, AUTO_CLOSE_MS)
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoCloseRunnable)
        super.onDestroy()
    }

    private fun enableShowOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun buildPopupView(phone: String, callerName: String): View {
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setOnClickListener { finish() }
        }

        val card = MaterialCardView(this).apply {
            radius = dp(20).toFloat()
            cardElevation = dp(10).toFloat()
            isClickable = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(16))
        }

        val title = TextView(this).apply {
            text = "דחייה עם הודעה בווטסאפ"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#128C7E"))
        }
        content.addView(title)

        val subtitleText = if (callerName.isNotBlank()) "$callerName • $phone" else phone
        val subtitle = TextView(this).apply {
            text = subtitleText
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            alpha = 0.75f
            setPadding(0, dp(4), 0, dp(16))
        }
        content.addView(subtitle)

        val templatesScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val buttonsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        for (template in Prefs.getTemplates(this)) {
            val btn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = template
                isAllCaps = false
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                cornerRadius = dp(12)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
                setOnClickListener { onMessageSelected(phone, template) }
            }
            buttonsContainer.addView(btn)
        }

        templatesScroll.addView(buttonsContainer)
        content.addView(templatesScroll)

        // שורת פעולות תחתונה: צ'אט ריק + סגור
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(8), 0, 0)
        }

        val blankChatBtn = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = "צ'אט ריק"
            isAllCaps = false
            setOnClickListener { onMessageSelected(phone, "") }
        }
        footer.addView(blankChatBtn)

        val cancelBtn = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = "סגור"
            isAllCaps = false
            setTextColor(Color.parseColor("#D32F2F"))
            setOnClickListener { finish() }
        }
        footer.addView(cancelBtn)

        content.addView(footer)
        card.addView(content)
        root.addView(card)
        return root
    }

    private fun onMessageSelected(phone: String, message: String) {
        // מבטל את הסגירה האוטומטית בזמן שהמשתמש משחרר את הנעילה
        handler.removeCallbacks(autoCloseRunnable)

        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    Prefs.openWhatsApp(applicationContext, phone, message)
                    finish()
                }

                override fun onDismissCancelled() {
                    finish()
                }

                override fun onDismissError() {
                    Prefs.openWhatsApp(applicationContext, phone, message)
                    finish()
                }
            })
        } else {
            Prefs.openWhatsApp(applicationContext, phone, message)
            finish()
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
}

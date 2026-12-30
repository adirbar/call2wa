package com.wareject.app

import android.app.KeyguardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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

class QuickReplyActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PHONE = "extra_phone"
        const val EXTRA_NAME = "extra_name"
        const val EXTRA_FROM_CALL = "extra_from_call"
        private const val AUTO_CLOSE_SECONDS = 15
    }

    private val handler = Handler(Looper.getMainLooper())
    private var secondsLeft = AUTO_CLOSE_SECONDS
    private var countdownView: TextView? = null
    private var fromCall = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            secondsLeft--
            if (secondsLeft <= 0) {
                finish()
            } else {
                countdownView?.text = getString(R.string.qr_auto_close, secondsLeft)
                handler.postDelayed(this, 1000L)
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.applyLayoutDirection(this)
        enableLockScreenDisplay()

        val phone = intent.getStringExtra(EXTRA_PHONE).orEmpty()
        val name = intent.getStringExtra(EXTRA_NAME)
        fromCall = intent.getBooleanExtra(EXTRA_FROM_CALL, false)

        val p = UiKit.palette(this)

        // Clickable dimmed backdrop filling screen
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#8A000000"))
            setOnClickListener { finish() }
        }

        // Bottom Sheet container anchored in Thumb Zone
        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            setPadding(UiKit.dp(this@QuickReplyActivity, 18), UiKit.dp(this@QuickReplyActivity, 12), UiKit.dp(this@QuickReplyActivity, 18), UiKit.dp(this@QuickReplyActivity, 24))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                val r = UiKit.dp(this@QuickReplyActivity, 24).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
                setColor(p.sheetBg)
            }
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }

        // Drag handle indicator
        val handle = View(this).apply {
            background = UiKit.roundedBg(p.handleColor, 4, null, 0, this@QuickReplyActivity)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@QuickReplyActivity, 40), UiKit.dp(this@QuickReplyActivity, 4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = UiKit.dp(this@QuickReplyActivity, 14)
            }
        }
        sheet.addView(handle)

        // Caller header row
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiKit.dp(this@QuickReplyActivity, 12)
            }
        }

        val callerCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val displayTitle = when {
            !name.isNullOrBlank() -> name
            phone.isNotBlank() -> phone
            else -> getString(R.string.qr_unknown_caller)
        }

        callerCol.addView(TextView(this).apply {
            text = displayTitle
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })

        val subLine = if (!name.isNullOrBlank() && phone.isNotBlank()) {
            "$phone • ${getString(R.string.qr_subtitle)}"
        } else {
            getString(R.string.qr_subtitle)
        }
        callerCol.addView(TextView(this).apply {
            text = subLine
            setTextColor(p.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })

        headerRow.addView(callerCol)

        // Close button
        val closeBtn = TextView(this).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(p.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(null, Typeface.BOLD)
            background = UiKit.roundedBg(p.mutedTintBg, 20, null, 0, this@QuickReplyActivity)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@QuickReplyActivity, 36), UiKit.dp(this@QuickReplyActivity, 36))
            setOnClickListener { finish() }
        }
        headerRow.addView(closeBtn)
        sheet.addView(headerRow)

        if (fromCall) {
            val tvCount = TextView(this).apply {
                text = getString(R.string.qr_auto_close, secondsLeft)
                setTextColor(p.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = UiKit.dp(this@QuickReplyActivity, 10)
                }
            }
            countdownView = tvCount
            sheet.addView(tvCount)
            handler.postDelayed(tickRunnable, 1000L)
        }

        // Scrollable list of templates (52dp+ thumb-friendly targets)
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiKit.dp(this@QuickReplyActivity, 8)
            }
        }
        val listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val templates = Prefs.getTemplates(this)
        templates.forEach { tpl ->
            val btn = TextView(this).apply {
                text = "💬  $tpl"
                setTextColor(p.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER_VERTICAL
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                minHeight = UiKit.dp(this@QuickReplyActivity, 52)
                setPadding(UiKit.dp(this@QuickReplyActivity, 16), UiKit.dp(this@QuickReplyActivity, 12), UiKit.dp(this@QuickReplyActivity, 16), UiKit.dp(this@QuickReplyActivity, 12))
                background = UiKit.roundedBg(p.activeTintBg, 14, p.activeTintBorder, 1, this@QuickReplyActivity)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = UiKit.dp(this@QuickReplyActivity, 8)
                }
                setOnClickListener {
                    launchWithUnlock(phone, tpl)
                }
            }
            listLayout.addView(btn)
        }

        scroll.addView(listLayout)
        sheet.addView(scroll)

        // Open empty WhatsApp chat button
        val emptyChatBtn = UiKit.createPillButton(
            context = this,
            label = getString(R.string.qr_open_empty_chat),
            bgColor = p.primary,
            textColor = Color.WHITE
        ) {
            launchWithUnlock(phone, null)
        }.apply {
            minHeight = UiKit.dp(this@QuickReplyActivity, 48)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiKit.dp(this@QuickReplyActivity, 4)
            }
        }
        sheet.addView(emptyChatBtn)

        root.addView(sheet)
        setContentView(root)
    }

    private fun enableLockScreenDisplay() {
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

    private fun launchWithUnlock(phone: String, message: String?) {
        handler.removeCallbacks(tickRunnable)
        val km = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km != null && km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    WhatsAppHelper.openChat(this@QuickReplyActivity, phone, message)
                    finish()
                }

                override fun onDismissCancelled() {
                    finish()
                }
            })
        } else {
            WhatsAppHelper.openChat(this, phone, message)
            finish()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        super.onDestroy()
    }
}

package com.wareject.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AboutActivity : AppCompatActivity() {

    companion object {
        private const val REPO_URL = "https://github.com/adirbar/call2wa"
        private const val RELEASES_URL = "https://github.com/adirbar/call2wa/releases/latest"
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.applyLayoutDirection(this)

        val p = UiKit.palette(this)

        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.1.0"
        } catch (_: Exception) {
            "1.1.0"
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.bg)
        }

        // Top Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(p.primaryDark)
            setPadding(UiKit.dp(this@AboutActivity, 12), UiKit.dp(this@AboutActivity, 14), UiKit.dp(this@AboutActivity, 12), UiKit.dp(this@AboutActivity, 14))
        }

        val backBtn = TextView(this).apply {
            text = if (LocaleHelper.isRtl(this@AboutActivity)) "→" else "←"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTypeface(null, Typeface.BOLD)
            setPadding(UiKit.dp(this@AboutActivity, 8), UiKit.dp(this@AboutActivity, 4), UiKit.dp(this@AboutActivity, 12), UiKit.dp(this@AboutActivity, 4))
            setOnClickListener { finish() }
        }
        topBar.addView(backBtn)

        topBar.addView(TextView(this).apply {
            text = getString(R.string.about_title)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        root.addView(topBar)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@AboutActivity, 16), UiKit.dp(this@AboutActivity, 16), UiKit.dp(this@AboutActivity, 16), UiKit.dp(this@AboutActivity, 28))
        }

        // Card 1: App Identity & Updates
        val updatesCard = UiKit.createCard(this, p, p.activeTintBg, p.activeTintBorder)
        updatesCard.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        updatesCard.addView(TextView(this).apply {
            text = "${getString(R.string.about_version, versionName)}  •  ${getString(R.string.app_tagline)}"
            setTextColor(p.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiKit.dp(this@AboutActivity, 4)
                bottomMargin = UiKit.dp(this@AboutActivity, 12)
            }
        })
        updatesCard.addView(TextView(this).apply {
            text = getString(R.string.about_updates_desc)
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            setLineSpacing(UiKit.dp(this@AboutActivity, 3).toFloat(), 1f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiKit.dp(this@AboutActivity, 12)
            }
        })

        val openReleasesBtn = UiKit.createPillButton(
            context = this,
            label = getString(R.string.btn_open_releases),
            bgColor = p.primary,
            textColor = Color.WHITE
        ) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL)))
            } catch (_: Exception) {
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiKit.dp(this@AboutActivity, 8)
            }
        }
        updatesCard.addView(openReleasesBtn)

        val copyRepoBtn = UiKit.createPillButton(
            context = this,
            label = getString(R.string.btn_copy_repo),
            bgColor = p.cardBg,
            textColor = p.primary,
            borderColor = p.activeTintBorder
        ) {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Call2WA Repository", REPO_URL))
            Toast.makeText(this, R.string.toast_repo_copied, Toast.LENGTH_SHORT).show()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        updatesCard.addView(copyRepoBtn)
        content.addView(updatesCard)

        // Info Cards
        addInfoCard(content, p, getString(R.string.about_privacy_title), getString(R.string.about_privacy_body))
        addInfoCard(content, p, getString(R.string.about_perms_title), getString(R.string.about_perms_body))
        addInfoCard(content, p, getString(R.string.about_options_title), getString(R.string.about_options_body))
        addInfoCard(content, p, getString(R.string.about_legal_title), getString(R.string.about_legal_body))

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun addInfoCard(parent: LinearLayout, p: UiKit.Palette, title: String, body: String) {
        val card = UiKit.createCard(this, p)
        card.addView(UiKit.createSectionTitle(this, title, p))
        card.addView(TextView(this).apply {
            text = body
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            setLineSpacing(UiKit.dp(this@AboutActivity, 4).toFloat(), 1f)
        })
        parent.addView(card)
    }
}

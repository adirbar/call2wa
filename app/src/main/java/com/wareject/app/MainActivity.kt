package com.wareject.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.CallLog
import android.provider.Settings
import android.text.InputType
import android.text.format.DateUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    companion object {
        private const val REQ_CORE_PERMS = 1001
        private const val STATE_ACTIVE_TAB = "state_active_tab"
        private const val TAB_CALLS = 0
        private const val TAB_SETTINGS = 1

        private val callLogExecutor = Executors.newSingleThreadExecutor()
    }

    private data class CallItem(
        val number: String,
        val displayName: String?,
        val type: Int,
        val date: Long,
        val isSavedContact: Boolean
    )

    private var activeTab = TAB_SETTINGS
    private var permissionsExpandedManually = false
    private var filterContactsOnly = false
    private var allMissedItems: List<CallItem> = emptyList()

    // Header & Bottom Nav views
    private lateinit var refreshCallsBtn: TextView
    private lateinit var callsTabView: View
    private lateinit var settingsTabView: View
    private lateinit var navCallsItem: LinearLayout
    private lateinit var navCallsPill: TextView
    private lateinit var navCallsLabel: TextView
    private lateinit var navSettingsItem: LinearLayout
    private lateinit var navSettingsPill: TextView
    private lateinit var navSettingsLabel: TextView

    // Calls tab views
    private lateinit var pausedBannerContainer: LinearLayout
    private lateinit var callsListContainer: LinearLayout

    // Settings tab views
    private lateinit var permissionsCardContainer: LinearLayout
    private lateinit var settingsCard: LinearLayout
    private lateinit var floatingOptionsBlock: LinearLayout
    private lateinit var templatesListLayout: LinearLayout
    private lateinit var masterCard: LinearLayout
    private lateinit var masterTitleView: TextView
    private lateinit var masterSwitch: MaterialSwitch

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.applyLayoutDirection(this)

        filterContactsOnly = Prefs.isContactsOnly(this)
        activeTab = savedInstanceState?.getInt(STATE_ACTIVE_TAB)
            ?: if (hasCorePermissions() && hasOverlayPermission()) TAB_CALLS else TAB_SETTINGS

        buildUi()
        switchTab(activeTab, animateScrollReset = false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_ACTIVE_TAB, activeTab)
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionsCard()
        refreshPausedBanner()
        loadMissedCalls()
    }

    override fun onStop() {
        super.onStop()
        // Strictly ensure test floating button NEVER lingers when minimizing or switching apps
        FloatingCallService.stopIfTest(this)
    }

    override fun onDestroy() {
        FloatingCallService.stopIfTest(this)
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshPermissionsCard()
        loadMissedCalls()
    }

    private fun buildUi() {
        val p = UiKit.palette(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.bg)
        }

        // Top App Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(p.primaryDark)
            setPadding(
                UiKit.dp(this@MainActivity, 16),
                UiKit.dp(this@MainActivity, 14),
                UiKit.dp(this@MainActivity, 12),
                UiKit.dp(this@MainActivity, 14)
            )
        }

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        titleCol.addView(TextView(this).apply {
            text = getString(R.string.app_tagline)
            setTextColor(Color.parseColor("#D5ECE7"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        topBar.addView(titleCol)

        refreshCallsBtn = TextView(this).apply {
            text = "↻"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            background = UiKit.roundedBg(Color.parseColor("#26FFFFFF"), 18, null, 0, this@MainActivity)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@MainActivity, 36), UiKit.dp(this@MainActivity, 36)).apply {
                marginEnd = UiKit.dp(this@MainActivity, 8)
            }
            setOnClickListener { loadMissedCalls() }
        }
        topBar.addView(refreshCallsBtn)

        val aboutBtn = TextView(this).apply {
            text = "ⓘ"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            background = UiKit.roundedBg(Color.parseColor("#26FFFFFF"), 18, null, 0, this@MainActivity)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@MainActivity, 36), UiKit.dp(this@MainActivity, 36))
            setOnClickListener {
                startActivity(Intent(this@MainActivity, AboutActivity::class.java))
            }
        }
        topBar.addView(aboutBtn)
        root.addView(topBar)

        // Content Host (2 Tabs)
        val tabHost = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        callsTabView = buildCallsTab(p)
        settingsTabView = buildSettingsTab(p)

        tabHost.addView(callsTabView)
        tabHost.addView(settingsTabView)
        root.addView(tabHost)

        // Bottom Navigation Bar (Material 3 style, Thumb-Zone friendly)
        root.addView(View(this).apply {
            setBackgroundColor(p.cardBorder)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(this@MainActivity, 1))
        })

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(p.cardBg)
            setPadding(
                UiKit.dp(this@MainActivity, 12),
                UiKit.dp(this@MainActivity, 8),
                UiKit.dp(this@MainActivity, 12),
                UiKit.dp(this@MainActivity, 10)
            )
        }

        val callsNav = buildBottomNavItem("📞", getString(R.string.tab_calls)) {
            switchTab(TAB_CALLS)
        }
        navCallsItem = callsNav.first
        navCallsPill = callsNav.second
        navCallsLabel = callsNav.third

        val settingsNav = buildBottomNavItem("⚙️", getString(R.string.tab_settings)) {
            switchTab(TAB_SETTINGS)
        }
        navSettingsItem = settingsNav.first
        navSettingsPill = settingsNav.second
        navSettingsLabel = settingsNav.third

        bottomBar.addView(navCallsItem)
        bottomBar.addView(navSettingsItem)
        root.addView(bottomBar)

        setContentView(root)

        updateMasterVisuals(p, Prefs.isEnabled(this))
        refreshPermissionsCard()
        refreshTemplatesList()
        refreshPausedBanner()
        loadMissedCalls()
    }

    private fun buildBottomNavItem(
        icon: String,
        label: String,
        onClick: () -> Unit
    ): Triple<LinearLayout, TextView, TextView> {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { onClick() }
        }
        val pill = TextView(this).apply {
            text = icon
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@MainActivity, 64), UiKit.dp(this@MainActivity, 32)).apply {
                bottomMargin = UiKit.dp(this@MainActivity, 4)
            }
        }
        val tv = TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        }
        item.addView(pill)
        item.addView(tv)
        return Triple(item, pill, tv)
    }

    private fun switchTab(tab: Int, animateScrollReset: Boolean = true) {
        activeTab = tab
        val p = UiKit.palette(this)

        val isCalls = (tab == TAB_CALLS)
        callsTabView.visibility = if (isCalls) View.VISIBLE else View.GONE
        settingsTabView.visibility = if (isCalls) View.GONE else View.VISIBLE
        refreshCallsBtn.visibility = if (isCalls) View.VISIBLE else View.GONE

        if (isCalls) {
            // Hide test button when leaving Settings tab
            FloatingCallService.stopIfTest(this)
            refreshPausedBanner()
            if (animateScrollReset) loadMissedCalls()
        }

        // Update Bottom Nav active indicator
        if (isCalls) {
            navCallsPill.background = UiKit.roundedBg(p.activeTintBg, 16, p.activeTintBorder, 1, this)
            navCallsLabel.setTextColor(p.primary)
            navCallsLabel.setTypeface(null, Typeface.BOLD)

            navSettingsPill.background = null
            navSettingsLabel.setTextColor(p.textSecondary)
            navSettingsLabel.setTypeface(null, Typeface.NORMAL)
        } else {
            navSettingsPill.background = UiKit.roundedBg(p.activeTintBg, 16, p.activeTintBorder, 1, this)
            navSettingsLabel.setTextColor(p.primary)
            navSettingsLabel.setTypeface(null, Typeface.BOLD)

            navCallsPill.background = null
            navCallsLabel.setTextColor(p.textSecondary)
            navCallsLabel.setTypeface(null, Typeface.NORMAL)
        }
    }

    // -------------------------------------------------------------------------
    // TAB 1: MISSED & REJECTED CALLS
    // -------------------------------------------------------------------------

    private fun buildCallsTab(p: UiKit.Palette): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        pausedBannerContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                UiKit.dp(this@MainActivity, 16),
                UiKit.dp(this@MainActivity, 10),
                UiKit.dp(this@MainActivity, 16),
                0
            )
        }
        container.addView(pausedBannerContainer)

        val filterWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                UiKit.dp(this@MainActivity, 16),
                UiKit.dp(this@MainActivity, 10),
                UiKit.dp(this@MainActivity, 16),
                UiKit.dp(this@MainActivity, 4)
            )
        }
        filterWrap.addView(
            UiKit.createSegmentedControl(
                context = this,
                p = p,
                options = listOf(
                    "all" to getString(R.string.missed_filter_all),
                    "contacts" to getString(R.string.missed_filter_contacts)
                ),
                selectedKey = if (filterContactsOnly) "contacts" else "all"
            ) { key ->
                filterContactsOnly = (key == "contacts")
                renderMissedCalls()
            }
        )
        container.addView(filterWrap)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        callsListContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                UiKit.dp(this@MainActivity, 16),
                UiKit.dp(this@MainActivity, 10),
                UiKit.dp(this@MainActivity, 16),
                UiKit.dp(this@MainActivity, 20)
            )
        }
        scroll.addView(callsListContainer)
        container.addView(scroll)
        return container
    }

    private fun refreshPausedBanner() {
        val p = UiKit.palette(this)
        pausedBannerContainer.removeAllViews()
        if (Prefs.isEnabled(this)) {
            pausedBannerContainer.visibility = View.GONE
            return
        }
        pausedBannerContainer.visibility = View.VISIBLE

        val banner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.roundedBg(p.warnBg, 14, p.warnText, 1, this@MainActivity)
            setPadding(
                UiKit.dp(this@MainActivity, 14),
                UiKit.dp(this@MainActivity, 10),
                UiKit.dp(this@MainActivity, 10),
                UiKit.dp(this@MainActivity, 10)
            )
        }
        banner.addView(TextView(this).apply {
            text = "⏸  ${getString(R.string.banner_paused_text)}"
            setTextColor(p.warnText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        banner.addView(
            UiKit.createPillButton(
                context = this,
                label = getString(R.string.btn_enable_now),
                bgColor = p.primary,
                textColor = Color.WHITE
            ) {
                Prefs.setEnabled(this, true)
                masterSwitch.isChecked = true
                updateMasterVisuals(p, true)
                refreshPausedBanner()
            }.apply {
                minHeight = UiKit.dp(this@MainActivity, 34)
                setPadding(
                    UiKit.dp(this@MainActivity, 14),
                    UiKit.dp(this@MainActivity, 6),
                    UiKit.dp(this@MainActivity, 14),
                    UiKit.dp(this@MainActivity, 6)
                )
            }
        )
        pausedBannerContainer.addView(banner)
    }

    private fun loadMissedCalls() {
        val p = UiKit.palette(this)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            callsListContainer.removeAllViews()
            val card = UiKit.createCard(this, p)
            card.addView(TextView(this).apply {
                text = getString(R.string.missed_no_permission)
                setTextColor(p.dangerText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = UiKit.dp(this@MainActivity, 12)
                }
            })
            card.addView(
                UiKit.createPillButton(
                    context = this,
                    label = getString(R.string.btn_go_to_settings),
                    bgColor = p.primary,
                    textColor = Color.WHITE
                ) {
                    switchTab(TAB_SETTINGS)
                }
            )
            callsListContainer.addView(card)
            return
        }

        val appCtx = applicationContext
        callLogExecutor.execute {
            val items = mutableListOf<CallItem>()
            val selection = "${CallLog.Calls.TYPE} IN (${CallLog.Calls.MISSED_TYPE}, ${CallLog.Calls.REJECTED_TYPE})"
            val projection = arrayOf(
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE
            )
            try {
                appCtx.contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    projection,
                    selection,
                    null,
                    "${CallLog.Calls.DATE} DESC"
                )?.use { c ->
                    while (c.moveToNext() && items.size < 25) {
                        val number = c.getString(0)?.trim().orEmpty()
                        val cachedName = c.getString(1)?.takeIf { it.isNotBlank() }
                        val type = c.getInt(2)
                        val date = c.getLong(3)
                        val lookedUp = if (number.isNotBlank()) WhatsAppHelper.lookupContactName(appCtx, number) else null
                        items.add(
                            CallItem(
                                number = number,
                                displayName = lookedUp ?: cachedName,
                                type = type,
                                date = date,
                                isSavedContact = lookedUp != null
                            )
                        )
                    }
                }
            } catch (_: Exception) {
            }

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                allMissedItems = items
                renderMissedCalls()
            }
        }
    }

    private fun renderMissedCalls() {
        val p = UiKit.palette(this)
        callsListContainer.removeAllViews()

        val filtered = if (filterContactsOnly) {
            allMissedItems.filter { it.isSavedContact }
        } else {
            allMissedItems
        }

        if (filtered.isEmpty()) {
            val emptyCard = UiKit.createCard(this, p)
            emptyCard.addView(TextView(this).apply {
                text = getString(R.string.missed_empty)
                setTextColor(p.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                setPadding(0, UiKit.dp(this@MainActivity, 16), 0, UiKit.dp(this@MainActivity, 16))
            })
            callsListContainer.addView(emptyCard)
            return
        }

        val now = System.currentTimeMillis()

        filtered.forEach { item ->
            val card = UiKit.createCard(this, p)

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val titleText = when {
                !item.displayName.isNullOrBlank() -> item.displayName
                item.number.isNotBlank() -> item.number
                else -> getString(R.string.missed_private_number)
            }

            topRow.addView(TextView(this).apply {
                text = titleText
                setTextColor(p.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setTypeface(null, Typeface.BOLD)
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })

            val isRejected = item.type == CallLog.Calls.REJECTED_TYPE
            val badge = TextView(this).apply {
                text = getString(if (isRejected) R.string.badge_rejected else R.string.badge_missed)
                setTextColor(if (isRejected) p.warnText else p.dangerText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTypeface(null, Typeface.BOLD)
                setPadding(
                    UiKit.dp(this@MainActivity, 10),
                    UiKit.dp(this@MainActivity, 4),
                    UiKit.dp(this@MainActivity, 10),
                    UiKit.dp(this@MainActivity, 4)
                )
                background = UiKit.roundedBg(
                    if (isRejected) p.warnBg else p.dangerBg,
                    12,
                    null,
                    0,
                    this@MainActivity
                )
            }
            topRow.addView(badge)
            card.addView(topRow)

            val relTime = DateUtils.getRelativeTimeSpanString(
                item.date,
                now,
                DateUtils.MINUTE_IN_MILLIS
            ).toString()

            val meta = if (!item.displayName.isNullOrBlank() && item.number.isNotBlank()) {
                "${item.number}  •  $relTime"
            } else {
                relTime
            }

            card.addView(TextView(this).apply {
                text = meta
                setTextColor(p.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = UiKit.dp(this@MainActivity, 4)
                    bottomMargin = UiKit.dp(this@MainActivity, 12)
                }
            })

            if (item.number.isNotBlank()) {
                val actionsRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                }

                val tplBtn = UiKit.createPillButton(
                    context = this,
                    label = "💬  ${getString(R.string.btn_templates)}",
                    bgColor = p.activeTintBg,
                    textColor = p.primary,
                    borderColor = p.activeTintBorder
                ) {
                    val intent = Intent(this, QuickReplyActivity::class.java).apply {
                        putExtra(QuickReplyActivity.EXTRA_PHONE, item.number)
                        putExtra(QuickReplyActivity.EXTRA_NAME, item.displayName)
                        putExtra(QuickReplyActivity.EXTRA_FROM_CALL, false)
                    }
                    startActivity(intent)
                }.apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = UiKit.dp(this@MainActivity, 8)
                    }
                }

                val chatBtn = UiKit.createPillButton(
                    context = this,
                    label = getString(R.string.btn_direct_chat),
                    bgColor = p.primary,
                    textColor = Color.WHITE
                ) {
                    WhatsAppHelper.openChat(this, item.number, null)
                }.apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                actionsRow.addView(tplBtn)
                actionsRow.addView(chatBtn)
                card.addView(actionsRow)
            }

            callsListContainer.addView(card)
        }
    }

    // -------------------------------------------------------------------------
    // TAB 2: SETTINGS & TEMPLATES
    // -------------------------------------------------------------------------

    private fun buildSettingsTab(p: UiKit.Palette): View {
        val scroll = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                UiKit.dp(this@MainActivity, 16),
                UiKit.dp(this@MainActivity, 14),
                UiKit.dp(this@MainActivity, 16),
                UiKit.dp(this@MainActivity, 24)
            )
        }

        // 1. Master Switch Banner Card
        val enabledNow = Prefs.isEnabled(this)
        masterCard = UiKit.createCard(
            this,
            p,
            fillColor = if (enabledNow) p.activeTintBg else p.mutedTintBg,
            borderColor = if (enabledNow) p.activeTintBorder else p.cardBorder
        )

        val masterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val masterTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = UiKit.dp(this@MainActivity, 12)
            }
        }
        masterTitleView = TextView(this).apply {
            text = getString(if (enabledNow) R.string.master_title_on else R.string.master_title_off)
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        }
        masterTextCol.addView(masterTitleView)
        masterTextCol.addView(TextView(this).apply {
            text = getString(R.string.master_subtitle)
            setTextColor(p.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        masterRow.addView(masterTextCol)

        masterSwitch = MaterialSwitch(this).apply {
            isChecked = enabledNow
            setOnCheckedChangeListener { _, checked ->
                Prefs.setEnabled(this@MainActivity, checked)
                if (!checked) FloatingCallService.stop(this@MainActivity)
                updateMasterVisuals(p, checked)
                refreshPausedBanner()
            }
        }
        masterRow.addView(masterSwitch)
        masterCard.addView(masterRow)
        content.addView(masterCard)

        // 2. Collapsible Permissions Card
        permissionsCardContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(permissionsCardContainer)

        // 3. Behavior & Preferences Card
        settingsCard = UiKit.createCard(this, p)
        settingsCard.addView(UiKit.createSectionTitle(this, getString(R.string.section_settings), p))

        // Floating button toggle
        settingsCard.addView(
            createSettingToggleRow(
                p = p,
                title = getString(R.string.setting_floating_title),
                subtitle = getString(R.string.setting_floating_desc),
                checked = Prefs.isFloatingEnabled(this)
            ) { isChecked ->
                Prefs.setFloatingEnabled(this, isChecked)
                floatingOptionsBlock.visibility = if (isChecked) View.VISIBLE else View.GONE
                if (!isChecked) FloatingCallService.stopIfTest(this)
            }
        )

        // Floating button style + 3-size selector (both live-update during test!)
        floatingOptionsBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (Prefs.isFloatingEnabled(this@MainActivity)) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiKit.dp(this@MainActivity, 10)
            }
        }

        floatingOptionsBlock.addView(TextView(this).apply {
            text = getString(R.string.setting_floating_style_title)
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        floatingOptionsBlock.addView(
            UiKit.createSegmentedControl(
                context = this,
                p = p,
                options = listOf(
                    Prefs.STYLE_CIRCLE to getString(R.string.style_circle),
                    Prefs.STYLE_PILL to getString(R.string.style_pill)
                ),
                selectedKey = Prefs.getFloatingStyle(this)
            ) { selected ->
                Prefs.setFloatingStyle(this, selected)
                FloatingCallService.refreshTestIfActive(this)
            }
        )

        floatingOptionsBlock.addView(TextView(this).apply {
            text = getString(R.string.setting_floating_size_title)
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiKit.dp(this@MainActivity, 12)
            }
        })
        floatingOptionsBlock.addView(
            UiKit.createSegmentedControl(
                context = this,
                p = p,
                options = listOf(
                    Prefs.SIZE_SMALL to getString(R.string.size_small),
                    Prefs.SIZE_MEDIUM to getString(R.string.size_medium),
                    Prefs.SIZE_LARGE to getString(R.string.size_large)
                ),
                selectedKey = Prefs.getFloatingSize(this)
            ) { selected ->
                Prefs.setFloatingSize(this, selected)
                FloatingCallService.refreshTestIfActive(this)
            }
        )
        settingsCard.addView(floatingOptionsBlock)

        settingsCard.addView(UiKit.createDivider(this, p))

        // Post-reject popup toggle (OFF by default)
        settingsCard.addView(
            createSettingToggleRow(
                p = p,
                title = getString(R.string.setting_post_reject_title),
                subtitle = getString(R.string.setting_post_reject_desc),
                checked = Prefs.isPostRejectEnabled(this)
            ) { isChecked ->
                Prefs.setPostRejectEnabled(this, isChecked)
            }
        )

        settingsCard.addView(UiKit.createDivider(this, p))

        // Saved contacts only toggle
        settingsCard.addView(
            createSettingToggleRow(
                p = p,
                title = getString(R.string.setting_contacts_only_title),
                subtitle = getString(R.string.setting_contacts_only_desc),
                checked = Prefs.isContactsOnly(this)
            ) { isChecked ->
                Prefs.setContactsOnly(this, isChecked)
            }
        )

        settingsCard.addView(UiKit.createDivider(this, p))

        // WhatsApp flavor
        settingsCard.addView(TextView(this).apply {
            text = getString(R.string.setting_wa_app_title)
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        settingsCard.addView(
            UiKit.createSegmentedControl(
                context = this,
                p = p,
                options = listOf(
                    Prefs.WA_AUTO to getString(R.string.wa_auto),
                    Prefs.WA_REGULAR to getString(R.string.wa_regular),
                    Prefs.WA_BUSINESS to getString(R.string.wa_business)
                ),
                selectedKey = Prefs.getWhatsAppFlavor(this)
            ) { selected ->
                Prefs.setWhatsAppFlavor(this, selected)
            }
        )

        settingsCard.addView(UiKit.createDivider(this, p))

        // Default country code
        settingsCard.addView(TextView(this).apply {
            text = getString(R.string.setting_country_code_title)
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        settingsCard.addView(TextView(this).apply {
            text = getString(R.string.setting_country_code_desc)
            setTextColor(p.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        val ccRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiKit.dp(this@MainActivity, 8)
            }
        }
        val ccInput = EditText(this).apply {
            setText(Prefs.getCountryCode(this@MainActivity))
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            background = UiKit.roundedBg(p.segmentBg, 10, p.cardBorder, 1, this@MainActivity)
            setPadding(
                UiKit.dp(this@MainActivity, 12),
                UiKit.dp(this@MainActivity, 10),
                UiKit.dp(this@MainActivity, 12),
                UiKit.dp(this@MainActivity, 10)
            )
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = UiKit.dp(this@MainActivity, 10)
            }
        }
        val ccSaveBtn = UiKit.createPillButton(
            context = this,
            label = getString(R.string.btn_save),
            bgColor = p.primary,
            textColor = Color.WHITE
        ) {
            val clean = ccInput.text.toString().filter { it.isDigit() }.ifEmpty { "972" }
            Prefs.setCountryCode(this, clean)
            ccInput.setText(clean)
            Toast.makeText(this, getString(R.string.toast_country_saved, clean), Toast.LENGTH_SHORT).show()
        }
        ccRow.addView(ccInput)
        ccRow.addView(ccSaveBtn)
        settingsCard.addView(ccRow)

        settingsCard.addView(UiKit.createDivider(this, p))

        // App Language
        settingsCard.addView(TextView(this).apply {
            text = getString(R.string.setting_language_title)
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        settingsCard.addView(
            UiKit.createSegmentedControl(
                context = this,
                p = p,
                options = listOf(
                    Prefs.LANG_SYSTEM to getString(R.string.lang_system),
                    Prefs.LANG_HEBREW to getString(R.string.lang_hebrew),
                    Prefs.LANG_ENGLISH to getString(R.string.lang_english)
                ),
                selectedKey = Prefs.getAppLanguage(this)
            ) { selected ->
                if (selected != Prefs.getAppLanguage(this)) {
                    Prefs.setAppLanguage(this, selected)
                    recreate()
                }
            }
        )

        content.addView(settingsCard)

        // 4. Templates Card
        val templatesCard = UiKit.createCard(this, p)
        templatesCard.addView(UiKit.createSectionTitle(this, getString(R.string.section_templates), p))

        templatesListLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        templatesCard.addView(templatesListLayout)

        val tplActionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiKit.dp(this@MainActivity, 8)
            }
        }
        tplActionsRow.addView(
            UiKit.createPillButton(
                context = this,
                label = getString(R.string.btn_add_template),
                bgColor = p.primary,
                textColor = Color.WHITE
            ) {
                showTemplateDialog(null, null)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = UiKit.dp(this@MainActivity, 8)
                }
            }
        )
        tplActionsRow.addView(
            UiKit.createPillButton(
                context = this,
                label = getString(R.string.btn_reset_templates),
                bgColor = p.mutedTintBg,
                textColor = p.textPrimary,
                borderColor = p.cardBorder
            ) {
                AlertDialog.Builder(this)
                    .setMessage(R.string.dialog_reset_confirm)
                    .setPositiveButton(R.string.btn_reset) { _, _ ->
                        Prefs.resetTemplates(this)
                        refreshTemplatesList()
                    }
                    .setNegativeButton(R.string.btn_cancel, null)
                    .show()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
        )
        templatesCard.addView(tplActionsRow)
        content.addView(templatesCard)

        // 5. Quick Test & Positioning Card
        val testCard = UiKit.createCard(this, p)
        testCard.addView(UiKit.createSectionTitle(this, getString(R.string.section_test), p))
        testCard.addView(TextView(this).apply {
            text = getString(R.string.test_desc)
            setTextColor(p.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiKit.dp(this@MainActivity, 12)
            }
        })

        val testRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        testRow.addView(
            UiKit.createPillButton(
                context = this,
                label = getString(R.string.btn_test_floating),
                bgColor = p.activeTintBg,
                textColor = p.primary,
                borderColor = p.activeTintBorder
            ) {
                if (!Settings.canDrawOverlays(this)) {
                    Toast.makeText(this, R.string.toast_need_overlay, Toast.LENGTH_LONG).show()
                } else {
                    FloatingCallService.startTest(this)
                }
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = UiKit.dp(this@MainActivity, 8)
                }
            }
        )
        testRow.addView(
            UiKit.createPillButton(
                context = this,
                label = getString(R.string.btn_test_menu),
                bgColor = p.mutedTintBg,
                textColor = p.textPrimary,
                borderColor = p.cardBorder
            ) {
                val intent = Intent(this, QuickReplyActivity::class.java).apply {
                    putExtra(QuickReplyActivity.EXTRA_PHONE, "0500000000")
                    putExtra(QuickReplyActivity.EXTRA_NAME, getString(R.string.test_caller_name))
                    putExtra(QuickReplyActivity.EXTRA_FROM_CALL, false)
                }
                startActivity(intent)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
        )
        testCard.addView(testRow)
        content.addView(testCard)

        scroll.addView(content)
        return scroll
    }

    private fun updateMasterVisuals(p: UiKit.Palette, enabled: Boolean) {
        masterTitleView.text = getString(if (enabled) R.string.master_title_on else R.string.master_title_off)
        masterCard.background = UiKit.roundedBg(
            if (enabled) p.activeTintBg else p.mutedTintBg,
            16,
            if (enabled) p.activeTintBorder else p.cardBorder,
            1,
            this
        )
        settingsCard.alpha = if (enabled) 1f else 0.5f
    }

    private fun createSettingToggleRow(
        p: UiKit.Palette,
        title: String,
        subtitle: String,
        checked: Boolean,
        onToggle: (Boolean) -> Unit
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = UiKit.dp(this@MainActivity, 12)
            }
        }
        textCol.addView(TextView(this).apply {
            text = title
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        textCol.addView(TextView(this).apply {
            text = subtitle
            setTextColor(p.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        row.addView(textCol)
        row.addView(MaterialSwitch(this).apply {
            isChecked = checked
            setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        })
        return row
    }

    private fun hasCorePermissions(): Boolean {
        val perms = mutableListOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            perms.add(Manifest.permission.ANSWER_PHONE_CALLS)
        }
        return perms.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(this)

    private fun hasBatteryOptimizationIgnored(): Boolean {
        val pm = getSystemService(POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun refreshPermissionsCard() {
        val p = UiKit.palette(this)
        permissionsCardContainer.removeAllViews()

        val coreOk = hasCorePermissions()
        val overlayOk = hasOverlayPermission()
        val batteryOk = hasBatteryOptimizationIgnored()
        val allOk = coreOk && overlayOk && batteryOk

        if (allOk && !permissionsExpandedManually) {
            val compact = UiKit.createCard(this, p, p.okBg, p.activeTintBorder).apply {
                setOnClickListener {
                    permissionsExpandedManually = true
                    refreshPermissionsCard()
                }
            }
            compact.addView(TextView(this).apply {
                text = getString(R.string.perm_all_granted_banner)
                setTextColor(p.okText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTypeface(null, Typeface.BOLD)
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            })
            permissionsCardContainer.addView(compact)
            return
        }

        val card = UiKit.createCard(this, p)
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        headerRow.addView(UiKit.createSectionTitle(this, getString(R.string.section_permissions), p).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (allOk) {
            headerRow.addView(TextView(this).apply {
                text = "▲"
                setTextColor(p.textSecondary)
                setPadding(UiKit.dp(this@MainActivity, 8), 0, UiKit.dp(this@MainActivity, 4), UiKit.dp(this@MainActivity, 8))
                setOnClickListener {
                    permissionsExpandedManually = false
                    refreshPermissionsCard()
                }
            })
        }
        card.addView(headerRow)

        card.addView(createPermissionRow(p, getString(R.string.perm_phone_title), coreOk) {
            val req = mutableListOf(
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.READ_CONTACTS
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                req.add(Manifest.permission.ANSWER_PHONE_CALLS)
            }
            ActivityCompat.requestPermissions(this, req.toTypedArray(), REQ_CORE_PERMS)
        })

        card.addView(createPermissionRow(p, getString(R.string.perm_overlay_title), overlayOk) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        })

        card.addView(createPermissionRow(p, getString(R.string.perm_battery_title), batteryOk) {
            try {
                val intent = Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        })

        if (!allOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            card.addView(TextView(this).apply {
                text = getString(R.string.perm_restricted_hint)
                setTextColor(p.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = UiKit.dp(this@MainActivity, 6)
                }
            })
        }

        permissionsCardContainer.addView(card)
    }

    private fun createPermissionRow(
        p: UiKit.Palette,
        label: String,
        granted: Boolean,
        onClick: () -> Unit
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                UiKit.dp(this@MainActivity, 12),
                UiKit.dp(this@MainActivity, 11),
                UiKit.dp(this@MainActivity, 12),
                UiKit.dp(this@MainActivity, 11)
            )
            background = UiKit.roundedBg(
                if (granted) p.okBg else p.dangerBg,
                12,
                null,
                0,
                this@MainActivity
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiKit.dp(this@MainActivity, 8)
            }
            setOnClickListener { onClick() }
        }

        row.addView(TextView(this).apply {
            text = label
            setTextColor(if (granted) p.okText else p.dangerText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })

        row.addView(TextView(this).apply {
            text = getString(if (granted) R.string.perm_status_ok else R.string.perm_status_missing)
            setTextColor(if (granted) p.okText else p.dangerText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        })
        return row
    }

    private fun refreshTemplatesList() {
        val p = UiKit.palette(this)
        templatesListLayout.removeAllViews()
        val templates = Prefs.getTemplates(this)

        templates.forEachIndexed { index, text ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(
                    UiKit.dp(this@MainActivity, 12),
                    UiKit.dp(this@MainActivity, 10),
                    UiKit.dp(this@MainActivity, 8),
                    UiKit.dp(this@MainActivity, 10)
                )
                background = UiKit.roundedBg(p.segmentBg, 12, p.cardBorder, 1, this@MainActivity)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = UiKit.dp(this@MainActivity, 8)
                }
                setOnClickListener { showTemplateDialog(index, text) }
            }

            row.addView(TextView(this).apply {
                this.text = text
                setTextColor(p.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })

            row.addView(TextView(this).apply {
                this.text = "✎"
                setTextColor(p.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setPadding(
                    UiKit.dp(this@MainActivity, 8),
                    UiKit.dp(this@MainActivity, 4),
                    UiKit.dp(this@MainActivity, 8),
                    UiKit.dp(this@MainActivity, 4)
                )
                setOnClickListener { showTemplateDialog(index, text) }
            })

            if (templates.size > 1) {
                row.addView(TextView(this).apply {
                    this.text = "✕"
                    setTextColor(p.dangerText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    setTypeface(null, Typeface.BOLD)
                    setPadding(
                        UiKit.dp(this@MainActivity, 8),
                        UiKit.dp(this@MainActivity, 4),
                        UiKit.dp(this@MainActivity, 8),
                        UiKit.dp(this@MainActivity, 4)
                    )
                    setOnClickListener {
                        val updated = Prefs.getTemplates(this@MainActivity)
                        if (index in updated.indices) {
                            updated.removeAt(index)
                            Prefs.saveTemplates(this@MainActivity, updated)
                            refreshTemplatesList()
                        }
                    }
                })
            }

            templatesListLayout.addView(row)
        }
    }

    private fun showTemplateDialog(editIndex: Int?, initialText: String?) {
        val input = EditText(this).apply {
            hint = getString(R.string.dialog_template_hint)
            setText(initialText.orEmpty())
            minLines = 2
            setPadding(
                UiKit.dp(this@MainActivity, 20),
                UiKit.dp(this@MainActivity, 16),
                UiKit.dp(this@MainActivity, 20),
                UiKit.dp(this@MainActivity, 16)
            )
        }

        AlertDialog.Builder(this)
            .setTitle(if (editIndex == null) R.string.dialog_add_template_title else R.string.dialog_edit_template_title)
            .setView(input)
            .setPositiveButton(R.string.btn_save) { _, _ ->
                val value = input.text.toString().trim()
                if (value.isNotEmpty()) {
                    val list = Prefs.getTemplates(this)
                    if (editIndex == null) {
                        list.add(value)
                    } else if (editIndex in list.indices) {
                        list[editIndex] = value
                    }
                    Prefs.saveTemplates(this, list)
                    refreshTemplatesList()
                }
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }
}

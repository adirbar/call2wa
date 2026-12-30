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
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : AppCompatActivity() {

    companion object {
        private const val REQ_CORE_PERMS = 1001
    }

    private var permissionsExpandedManually = false

    private lateinit var permissionsCardContainer: LinearLayout
    private lateinit var settingsCard: LinearLayout
    private lateinit var floatingStyleBlock: LinearLayout
    private lateinit var templatesListLayout: LinearLayout
    private lateinit var masterCard: LinearLayout
    private lateinit var masterTitleView: TextView

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.applyLayoutDirection(this)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionsCard()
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
            setPadding(UiKit.dp(this@MainActivity, 16), UiKit.dp(this@MainActivity, 14), UiKit.dp(this@MainActivity, 12), UiKit.dp(this@MainActivity, 14))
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

        val missedBtn = TextView(this).apply {
            text = getString(R.string.btn_missed_calls)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(null, Typeface.BOLD)
            setPadding(UiKit.dp(this@MainActivity, 10), UiKit.dp(this@MainActivity, 7), UiKit.dp(this@MainActivity, 10), UiKit.dp(this@MainActivity, 7))
            background = UiKit.roundedBg(Color.parseColor("#26FFFFFF"), 10, null, 0, this@MainActivity)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = UiKit.dp(this@MainActivity, 8)
            }
            setOnClickListener {
                startActivity(Intent(this@MainActivity, MissedCallsActivity::class.java))
            }
        }
        topBar.addView(missedBtn)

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

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@MainActivity, 16), UiKit.dp(this@MainActivity, 14), UiKit.dp(this@MainActivity, 16), UiKit.dp(this@MainActivity, 28))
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

        val masterSwitch = MaterialSwitch(this).apply {
            isChecked = enabledNow
            setOnCheckedChangeListener { _, checked ->
                Prefs.setEnabled(this@MainActivity, checked)
                if (!checked) FloatingCallService.stop(this@MainActivity)
                updateMasterVisuals(p, checked)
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
                floatingStyleBlock.visibility = if (isChecked) View.VISIBLE else View.GONE
            }
        )

        // Floating button style (Circle vs Pill)
        floatingStyleBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (Prefs.isFloatingEnabled(this@MainActivity)) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiKit.dp(this@MainActivity, 10)
            }
        }
        floatingStyleBlock.addView(TextView(this).apply {
            text = getString(R.string.setting_floating_style_title)
            setTextColor(p.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        })
        floatingStyleBlock.addView(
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
            }
        )
        settingsCard.addView(floatingStyleBlock)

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

        // WhatsApp flavor (Segmented Control - RTL clean)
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
            setPadding(UiKit.dp(this@MainActivity, 12), UiKit.dp(this@MainActivity, 10), UiKit.dp(this@MainActivity, 12), UiKit.dp(this@MainActivity, 10))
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

        // App Language (Segmented Control - RTL clean)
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
        root.addView(scroll)
        setContentView(root)

        updateMasterVisuals(p, enabledNow)
        refreshPermissionsCard()
        refreshTemplatesList()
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

        // Progressive disclosure: collapse into one compact green bar when all permissions are granted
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
            setPadding(UiKit.dp(this@MainActivity, 12), UiKit.dp(this@MainActivity, 11), UiKit.dp(this@MainActivity, 12), UiKit.dp(this@MainActivity, 11))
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
                setPadding(UiKit.dp(this@MainActivity, 12), UiKit.dp(this@MainActivity, 10), UiKit.dp(this@MainActivity, 8), UiKit.dp(this@MainActivity, 10))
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
                setPadding(UiKit.dp(this@MainActivity, 8), UiKit.dp(this@MainActivity, 4), UiKit.dp(this@MainActivity, 8), UiKit.dp(this@MainActivity, 4))
                setOnClickListener { showTemplateDialog(index, text) }
            })

            if (templates.size > 1) {
                row.addView(TextView(this).apply {
                    this.text = "✕"
                    setTextColor(p.dangerText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    setTypeface(null, Typeface.BOLD)
                    setPadding(UiKit.dp(this@MainActivity, 8), UiKit.dp(this@MainActivity, 4), UiKit.dp(this@MainActivity, 8), UiKit.dp(this@MainActivity, 4))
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
            setPadding(UiKit.dp(this@MainActivity, 20), UiKit.dp(this@MainActivity, 16), UiKit.dp(this@MainActivity, 20), UiKit.dp(this@MainActivity, 16))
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

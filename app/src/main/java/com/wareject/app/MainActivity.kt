package com.wareject.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : AppCompatActivity() {

    private lateinit var phonePermBtn: MaterialButton
    private lateinit var overlayPermBtn: MaterialButton
    private lateinit var batteryPermBtn: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildMainView())
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionButtons()
    }

    private fun buildMainView(): View {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(32))
        }

        root.addView(TextView(this).apply {
            text = getString(R.string.main_title)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#128C7E"))
        })
        root.addView(TextView(this).apply {
            text = getString(R.string.main_subtitle)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            alpha = 0.75f
            setPadding(0, dp(4), 0, dp(16))
        })

        // כרטיס 1: הרשאות
        val permContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        permContent.addView(sectionTitle(getString(R.string.section_permissions)))

        phonePermBtn = MaterialButton(this).apply {
            isAllCaps = false
            setOnClickListener {
                ActivityCompat.requestPermissions(
                    this@MainActivity,
                    arrayOf(
                        Manifest.permission.READ_PHONE_STATE,
                        Manifest.permission.READ_CALL_LOG,
                        Manifest.permission.READ_CONTACTS,
                        Manifest.permission.ANSWER_PHONE_CALLS
                    ),
                    101
                )
            }
        }
        permContent.addView(phonePermBtn)

        overlayPermBtn = MaterialButton(this).apply {
            isAllCaps = false
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }
        permContent.addView(overlayPermBtn)

        batteryPermBtn = MaterialButton(this).apply {
            isAllCaps = false
            setOnClickListener { requestBatteryExemption() }
        }
        permContent.addView(batteryPermBtn)

        root.addView(wrapInCard(permContent))

        // כרטיס 2: הגדרות
        val settingsContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        settingsContent.addView(sectionTitle(getString(R.string.section_settings)))

        settingsContent.addView(MaterialSwitch(this).apply {
            text = getString(R.string.switch_enable)
            isChecked = Prefs.isEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> Prefs.setEnabled(this@MainActivity, checked) }
        })

        settingsContent.addView(MaterialSwitch(this).apply {
            text = getString(R.string.switch_floating)
            isChecked = Prefs.isFloatingButtonEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setFloatingButtonEnabled(this@MainActivity, checked)
            }
        })

        settingsContent.addView(MaterialSwitch(this).apply {
            text = getString(R.string.switch_post_reject)
            isChecked = Prefs.isPostRejectPopupEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setPostRejectPopupEnabled(this@MainActivity, checked)
            }
        })

        settingsContent.addView(MaterialSwitch(this).apply {
            text = getString(R.string.switch_rejected_only)
            isChecked = Prefs.isRejectedOnly(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> Prefs.setRejectedOnly(this@MainActivity, checked) }
        })

        settingsContent.addView(MaterialSwitch(this).apply {
            text = getString(R.string.switch_contacts_only)
            isChecked = Prefs.isContactsOnly(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> Prefs.setContactsOnly(this@MainActivity, checked) }
        })

        // יעד ווטסאפ
        settingsContent.addView(TextView(this).apply {
            text = getString(R.string.label_wa_target)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(4))
        })

        val waGroup = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val rbAuto = RadioButton(this).apply { id = View.generateViewId(); text = getString(R.string.wa_auto) }
        val rbRegular = RadioButton(this).apply { id = View.generateViewId(); text = getString(R.string.wa_regular) }
        val rbBusiness = RadioButton(this).apply { id = View.generateViewId(); text = getString(R.string.wa_business) }
        waGroup.addView(rbAuto)
        waGroup.addView(rbRegular)
        waGroup.addView(rbBusiness)

        when (Prefs.getWaMode(this)) {
            "whatsapp" -> rbRegular.isChecked = true
            "business" -> rbBusiness.isChecked = true
            else -> rbAuto.isChecked = true
        }
        waGroup.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                rbRegular.id -> "whatsapp"
                rbBusiness.id -> "business"
                else -> "auto"
            }
            Prefs.setWaMode(this@MainActivity, mode)
        }
        settingsContent.addView(waGroup)

        // בורר שפה פנימי
        settingsContent.addView(TextView(this).apply {
            text = getString(R.string.label_language)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(4))
        })

        val langGroup = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val rbSystem = RadioButton(this).apply { id = View.generateViewId(); text = getString(R.string.lang_system) }
        val rbHebrew = RadioButton(this).apply { id = View.generateViewId(); text = getString(R.string.lang_hebrew) }
        val rbEnglish = RadioButton(this).apply { id = View.generateViewId(); text = getString(R.string.lang_english) }
        langGroup.addView(rbSystem)
        langGroup.addView(rbHebrew)
        langGroup.addView(rbEnglish)

        val currentLocales = AppCompatDelegate.getApplicationLocales()
        val currentTag = if (currentLocales.isEmpty) "" else currentLocales.toLanguageTags()
        when {
            currentTag.startsWith("he") || currentTag.startsWith("iw") -> rbHebrew.isChecked = true
            currentTag.startsWith("en") -> rbEnglish.isChecked = true
            else -> rbSystem.isChecked = true
        }
        langGroup.setOnCheckedChangeListener { _, checkedId ->
            val newLocales = when (checkedId) {
                rbHebrew.id -> LocaleListCompat.forLanguageTags("he")
                rbEnglish.id -> LocaleListCompat.forLanguageTags("en")
                else -> LocaleListCompat.getEmptyLocaleList()
            }
            if (newLocales != AppCompatDelegate.getApplicationLocales()) {
                AppCompatDelegate.setApplicationLocales(newLocales)
            }
        }
        settingsContent.addView(langGroup)

        // קידומת מדינה ברירת מחדל
        settingsContent.addView(TextView(this).apply {
            text = getString(R.string.label_country_code)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(4))
        })

        val countryCodeInput = EditText(this).apply {
            hint = getString(R.string.hint_country_code)
            setText(Prefs.getDefaultCountryCode(this@MainActivity))
            inputType = InputType.TYPE_CLASS_NUMBER
            doAfterTextChanged { text ->
                Prefs.setDefaultCountryCode(this@MainActivity, text?.toString().orEmpty())
            }
        }
        settingsContent.addView(countryCodeInput)

        root.addView(wrapInCard(settingsContent))

        // כרטיס 3: עריכת תבניות
        val templatesContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        templatesContent.addView(sectionTitle(getString(R.string.section_templates)))

        val templatesInput = EditText(this).apply {
            setText(Prefs.getTemplates(this@MainActivity).joinToString("\n"))
            minLines = 4
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        templatesContent.addView(templatesInput)

        templatesContent.addView(MaterialButton(this).apply {
            text = getString(R.string.btn_save_templates)
            isAllCaps = false
            setOnClickListener {
                Prefs.setTemplates(this@MainActivity, templatesInput.text.toString().lines())
                Toast.makeText(this@MainActivity, getString(R.string.toast_templates_saved), Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(wrapInCard(templatesContent))

        // כרטיס 4: בדיקה מהירה
        val testContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        testContent.addView(sectionTitle(getString(R.string.section_test)))

        val testPhoneInput = EditText(this).apply {
            hint = getString(R.string.hint_test_phone)
            setText("050-0000000")
            inputType = InputType.TYPE_CLASS_PHONE
        }
        testContent.addView(testPhoneInput)

        testContent.addView(
            MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = getString(R.string.btn_test_floating)
                isAllCaps = false
                setOnClickListener {
                    if (!Settings.canDrawOverlays(this@MainActivity)) {
                        Toast.makeText(this@MainActivity, getString(R.string.toast_need_overlay), Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    val intent = Intent(this@MainActivity, FloatingCallService::class.java).apply {
                        putExtra(FloatingCallService.EXTRA_PHONE, testPhoneInput.text.toString())
                        putExtra(FloatingCallService.EXTRA_IS_TEST, true)
                    }
                    ContextCompat.startForegroundService(this@MainActivity, intent)
                }
            }
        )

        testContent.addView(
            MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = getString(R.string.btn_test_popup)
                isAllCaps = false
                setOnClickListener {
                    val intent = Intent(this@MainActivity, QuickReplyActivity::class.java).apply {
                        putExtra(QuickReplyActivity.EXTRA_PHONE, testPhoneInput.text.toString())
                        putExtra(QuickReplyActivity.EXTRA_NAME, getString(R.string.test_caller_name))
                    }
                    startActivity(intent)
                }
            }
        )
        root.addView(wrapInCard(testContent))

        scroll.addView(root)
        return scroll
    }

    private fun refreshPermissionButtons() {
        val hasPhone = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ANSWER_PHONE_CALLS) ==
            PackageManager.PERMISSION_GRANTED

        val hasOverlay = Settings.canDrawOverlays(this)

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val hasBattery = pm.isIgnoringBatteryOptimizations(packageName)

        stylePermButton(phonePermBtn, hasPhone, getString(R.string.perm_phone_label))
        stylePermButton(overlayPermBtn, hasOverlay, getString(R.string.perm_overlay_label))
        stylePermButton(batteryPermBtn, hasBattery, getString(R.string.perm_battery_label))
    }

    private fun stylePermButton(btn: MaterialButton, granted: Boolean, label: String) {
        btn.text = if (granted) {
            getString(R.string.perm_granted_fmt, label)
        } else {
            getString(R.string.perm_grant_fmt, label)
        }
        btn.setBackgroundColor(
            Color.parseColor(if (granted) "#2E7D32" else "#C62828")
        )
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryExemption() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun sectionTitle(text: String) = TextView(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        setTypeface(null, Typeface.BOLD)
        setPadding(0, 0, 0, dp(8))
    }

    private fun wrapInCard(child: View): MaterialCardView {
        return MaterialCardView(this).apply {
            radius = dp(16).toFloat()
            cardElevation = dp(2).toFloat()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
            setContentPadding(dp(16), dp(14), dp(16), dp(14))
            addView(child)
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
}

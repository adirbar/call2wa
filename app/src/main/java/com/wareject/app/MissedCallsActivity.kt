package com.wareject.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.CallLog
import android.text.format.DateUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class MissedCallsActivity : AppCompatActivity() {

    private data class CallItem(
        val number: String,
        val displayName: String?,
        val type: Int,
        val date: Long,
        val isSavedContact: Boolean
    )

    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var listContainer: LinearLayout
    private var filterContactsOnly = false
    private var allItems: List<CallItem> = emptyList()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.applyLayoutDirection(this)

        val p = UiKit.palette(this)
        filterContactsOnly = Prefs.isContactsOnly(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.bg)
        }

        // Top Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(p.primaryDark)
            setPadding(UiKit.dp(this@MissedCallsActivity, 12), UiKit.dp(this@MissedCallsActivity, 14), UiKit.dp(this@MissedCallsActivity, 12), UiKit.dp(this@MissedCallsActivity, 14))
        }

        val backBtn = TextView(this).apply {
            text = if (LocaleHelper.isRtl(this@MissedCallsActivity)) "→" else "←"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTypeface(null, Typeface.BOLD)
            setPadding(UiKit.dp(this@MissedCallsActivity, 8), UiKit.dp(this@MissedCallsActivity, 4), UiKit.dp(this@MissedCallsActivity, 12), UiKit.dp(this@MissedCallsActivity, 4))
            setOnClickListener { finish() }
        }
        topBar.addView(backBtn)

        topBar.addView(TextView(this).apply {
            text = getString(R.string.missed_title)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })

        val refreshBtn = TextView(this).apply {
            text = "↻"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setPadding(UiKit.dp(this@MissedCallsActivity, 10), UiKit.dp(this@MissedCallsActivity, 4), UiKit.dp(this@MissedCallsActivity, 8), UiKit.dp(this@MissedCallsActivity, 4))
            setOnClickListener { loadCalls() }
        }
        topBar.addView(refreshBtn)
        root.addView(topBar)

        // Filter Bar
        val filterWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@MissedCallsActivity, 16), UiKit.dp(this@MissedCallsActivity, 12), UiKit.dp(this@MissedCallsActivity, 16), UiKit.dp(this@MissedCallsActivity, 4))
        }
        val segmented = UiKit.createSegmentedControl(
            context = this,
            p = p,
            options = listOf(
                "all" to getString(R.string.missed_filter_all),
                "contacts" to getString(R.string.missed_filter_contacts)
            ),
            selectedKey = if (filterContactsOnly) "contacts" else "all"
        ) { key ->
            filterContactsOnly = (key == "contacts")
            renderList()
        }
        filterWrap.addView(segmented)
        root.addView(filterWrap)

        // Scrollable List
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@MissedCallsActivity, 16), UiKit.dp(this@MissedCallsActivity, 10), UiKit.dp(this@MissedCallsActivity, 16), UiKit.dp(this@MissedCallsActivity, 24))
        }
        scroll.addView(listContainer)
        root.addView(scroll)

        setContentView(root)
        loadCalls()
    }

    private fun loadCalls() {
        val p = UiKit.palette(this)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            listContainer.removeAllViews()
            val card = UiKit.createCard(this, p)
            card.addView(TextView(this).apply {
                text = getString(R.string.missed_no_permission)
                setTextColor(p.dangerText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            })
            listContainer.addView(card)
            return
        }

        executor.execute {
            val items = mutableListOf<CallItem>()
            val selection = "${CallLog.Calls.TYPE} IN (${CallLog.Calls.MISSED_TYPE}, ${CallLog.Calls.REJECTED_TYPE})"
            val projection = arrayOf(
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE
            )
            try {
                contentResolver.query(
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
                        val lookedUp = if (number.isNotBlank()) WhatsAppHelper.lookupContactName(this, number) else null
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
                allItems = items
                renderList()
            }
        }
    }

    private fun renderList() {
        val p = UiKit.palette(this)
        listContainer.removeAllViews()

        val filtered = if (filterContactsOnly) {
            allItems.filter { it.isSavedContact }
        } else {
            allItems
        }

        if (filtered.isEmpty()) {
            val emptyCard = UiKit.createCard(this, p)
            emptyCard.addView(TextView(this).apply {
                text = getString(R.string.missed_empty)
                setTextColor(p.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                setPadding(0, UiKit.dp(this@MissedCallsActivity, 16), 0, UiKit.dp(this@MissedCallsActivity, 16))
            })
            listContainer.addView(emptyCard)
            return
        }

        val now = System.currentTimeMillis()

        filtered.forEach { item ->
            val card = UiKit.createCard(this, p)

            // Header row: Name + Status badge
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
                setPadding(UiKit.dp(this@MissedCallsActivity, 10), UiKit.dp(this@MissedCallsActivity, 4), UiKit.dp(this@MissedCallsActivity, 10), UiKit.dp(this@MissedCallsActivity, 4))
                background = UiKit.roundedBg(
                    if (isRejected) p.warnBg else p.dangerBg,
                    12,
                    null,
                    0,
                    this@MissedCallsActivity
                )
            }
            topRow.addView(badge)
            card.addView(topRow)

            // Subtitle: phone + relative time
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
                    topMargin = UiKit.dp(this@MissedCallsActivity, 4)
                    bottomMargin = UiKit.dp(this@MissedCallsActivity, 12)
                }
            })

            // Action Buttons (only if caller number is available)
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
                        marginEnd = UiKit.dp(this@MissedCallsActivity, 8)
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

            listContainer.addView(card)
        }
    }
}

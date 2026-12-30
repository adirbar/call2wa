package com.wareject.app

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

object UiKit {

    data class Palette(
        val bg: Int,
        val cardBg: Int,
        val cardBorder: Int,
        val primary: Int,
        val primaryDark: Int,
        val accent: Int,
        val activeTintBg: Int,
        val activeTintBorder: Int,
        val mutedTintBg: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val okBg: Int,
        val okText: Int,
        val warnBg: Int,
        val warnText: Int,
        val dangerBg: Int,
        val dangerText: Int,
        val sheetBg: Int,
        val handleColor: Int,
        val segmentBg: Int,
        val segmentActiveBg: Int,
        val segmentActiveText: Int
    )

    fun palette(context: Context): Palette {
        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        return if (night) {
            Palette(
                bg = Color.parseColor("#111417"),
                cardBg = Color.parseColor("#1B2024"),
                cardBorder = Color.parseColor("#2B3238"),
                primary = Color.parseColor("#25D366"),
                primaryDark = Color.parseColor("#128C7E"),
                accent = Color.parseColor("#128C7E"),
                activeTintBg = Color.parseColor("#132D27"),
                activeTintBorder = Color.parseColor("#1E6B58"),
                mutedTintBg = Color.parseColor("#22262A"),
                textPrimary = Color.parseColor("#F1F4F6"),
                textSecondary = Color.parseColor("#A5B0B8"),
                okBg = Color.parseColor("#133325"),
                okText = Color.parseColor("#6EE7B7"),
                warnBg = Color.parseColor("#3B2611"),
                warnText = Color.parseColor("#FDBA74"),
                dangerBg = Color.parseColor("#3B1619"),
                dangerText = Color.parseColor("#FCA5A5"),
                sheetBg = Color.parseColor("#1B2024"),
                handleColor = Color.parseColor("#4B5563"),
                segmentBg = Color.parseColor("#14181B"),
                segmentActiveBg = Color.parseColor("#128C7E"),
                segmentActiveText = Color.WHITE
            )
        } else {
            Palette(
                bg = Color.parseColor("#F4F6F8"),
                cardBg = Color.WHITE,
                cardBorder = Color.parseColor("#E3E8EC"),
                primary = Color.parseColor("#128C7E"),
                primaryDark = Color.parseColor("#075E54"),
                accent = Color.parseColor("#25D366"),
                activeTintBg = Color.parseColor("#E6F6F2"),
                activeTintBorder = Color.parseColor("#9AD7C8"),
                mutedTintBg = Color.parseColor("#ECEFF2"),
                textPrimary = Color.parseColor("#161C20"),
                textSecondary = Color.parseColor("#5C6770"),
                okBg = Color.parseColor("#E6F6EC"),
                okText = Color.parseColor("#146C3B"),
                warnBg = Color.parseColor("#FFF4E5"),
                warnText = Color.parseColor("#9A4B00"),
                dangerBg = Color.parseColor("#FDECEC"),
                dangerText = Color.parseColor("#B42318"),
                sheetBg = Color.WHITE,
                handleColor = Color.parseColor("#CBD5E1"),
                segmentBg = Color.parseColor("#EEF2F5"),
                segmentActiveBg = Color.parseColor("#128C7E"),
                segmentActiveText = Color.WHITE
            )
        }
    }

    fun dp(context: Context, value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()

    fun roundedBg(fillColor: Int, radiusDp: Int, strokeColor: Int? = null, strokeWidthDp: Int = 1, context: Context): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(context, radiusDp).toFloat()
            setColor(fillColor)
            if (strokeColor != null) {
                setStroke(dp(context, strokeWidthDp), strokeColor)
            }
        }
    }

    fun createCard(context: Context, p: Palette, fillColor: Int = p.cardBg, borderColor: Int = p.cardBorder): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(fillColor, 16, borderColor, 1, context)
            val pad = dp(context, 16)
            setPadding(pad, pad, pad, pad)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 12)
            }
        }
    }

    fun createSectionTitle(context: Context, text: String, p: Palette): TextView {
        return TextView(context).apply {
            this.text = text
            setTextColor(p.primary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 10)
            }
        }
    }

    fun createDivider(context: Context, p: Palette): View {
        return View(context).apply {
            setBackgroundColor(p.cardBorder)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 1)
            ).apply {
                topMargin = dp(context, 10)
                bottomMargin = dp(context, 10)
            }
        }
    }

    /**
     * Full-width Material 3-inspired segmented control with automatic RTL support.
     */
    fun createSegmentedControl(
        context: Context,
        p: Palette,
        options: List<Pair<String, String>>,
        selectedKey: String,
        onSelect: (String) -> Unit
    ): LinearLayout {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            background = roundedBg(p.segmentBg, 12, p.cardBorder, 1, context)
            val pad = dp(context, 4)
            setPadding(pad, pad, pad, pad)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(context, 6)
            }
        }

        val buttons = mutableListOf<Pair<String, TextView>>()

        fun updateVisuals(activeKey: String) {
            buttons.forEach { (key, tv) ->
                val isSelected = key == activeKey
                if (isSelected) {
                    tv.background = roundedBg(p.segmentActiveBg, 9, null, 0, context)
                    tv.setTextColor(p.segmentActiveText)
                    tv.setTypeface(null, Typeface.BOLD)
                } else {
                    tv.background = null
                    tv.setTextColor(p.textSecondary)
                    tv.setTypeface(null, Typeface.NORMAL)
                }
            }
        }

        options.forEach { (key, label) ->
            val tv = TextView(context).apply {
                text = label
                gravity = Gravity.CENTER
                minHeight = dp(context, 40)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(dp(context, 6), dp(context, 8), dp(context, 6), dp(context, 8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    updateVisuals(key)
                    onSelect(key)
                }
            }
            buttons.add(key to tv)
            container.addView(tv)
        }

        updateVisuals(selectedKey)
        return container
    }

    fun createPillButton(
        context: Context,
        label: String,
        bgColor: Int,
        textColor: Int,
        borderColor: Int? = null,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            minHeight = dp(context, 42)
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(context, 14), dp(context, 8), dp(context, 14), dp(context, 8))
            background = roundedBg(bgColor, 12, borderColor, 1, context)
            setOnClickListener { onClick() }
        }
    }
}

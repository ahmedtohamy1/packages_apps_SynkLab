/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.widget

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import com.android.settings.R
import kotlin.math.max

/**
 * A connected button group: the choices of a setting side by side, the current one as a filled
 * pill. A pressed button takes some width from the others.
 */
class ExpressiveButtonGroup @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    private class Choice(context: Context, val baseWeight: Float, first: Boolean, last: Boolean) :
        TextView(context, null, 0, R.style.ExpressiveGroupButton) {

        private val width = SpringValue(1f) {
            (layoutParams as? LayoutParams)?.let { params ->
                params.weight = baseWeight * it
                requestLayout()
            }
        }

        init {
            background = ExpressiveContainerDrawable.groupButton(context, first, last)
        }

        override fun setPressed(pressed: Boolean) {
            super.setPressed(pressed)
            width.animateTo(if (pressed) PRESSED_WIDTH else 1f)
        }

        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.className = RadioButton::class.java.name
            info.isCheckable = true
            info.isChecked = isSelected
        }
    }

    private var labels: List<String> = emptyList()

    init {
        orientation = HORIZONTAL
    }

    /** Shows [choices] with the one at [selected] marked. A tap on another one runs [onPick]. */
    fun bind(choices: List<String>, selected: Int, onPick: (Int) -> Unit) {
        if (choices != labels) {
            labels = choices
            removeAllViews()
            val gap = resources.getDimensionPixelSize(R.dimen.synk_group_gap)
            val height = resources.getDimensionPixelSize(R.dimen.synk_group_height)
            val widths = labelWidths(context, choices)
            choices.forEachIndexed { i, label ->
                val button = Choice(context, widths[i], i == 0, i == choices.lastIndex)
                button.text = label
                button.gravity = Gravity.CENTER
                val params = LayoutParams(0, height, widths[i])
                if (i > 0) params.marginStart = gap
                addView(button, params)
            }
        }
        for (i in 0 until childCount) {
            val button = getChildAt(i)
            button.isSelected = i == selected
            button.isEnabled = isEnabled
            button.setOnClickListener {
                if (!it.isSelected) {
                    it.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    onPick(i)
                }
            }
        }
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        for (i in 0 until childCount) getChildAt(i).isEnabled = enabled
    }

    companion object {
        private const val PRESSED_WIDTH = 1.15f
        private const val MAX_CHOICES = 4

        private fun labelWidths(context: Context, labels: List<String>): List<Float> {
            val paint = TextView(context, null, 0, R.style.ExpressiveGroupButton).paint
            val padding = 2 * context.resources.getDimension(R.dimen.synk_group_padding)
            val least = context.resources.getDimension(R.dimen.synk_group_min_width)
            return labels.map { max(paint.measureText(it) + padding, least) }
        }

        /** Whether [labels] fit next to each other in a row of the current screen. */
        @JvmStatic
        fun fits(context: Context, labels: Array<CharSequence>?): Boolean {
            if (labels == null || labels.size !in 2..MAX_CHOICES) return false
            val res = context.resources
            val available = res.configuration.screenWidthDp * res.displayMetrics.density -
                res.getDimension(R.dimen.synk_group_row_inset) -
                (labels.size - 1) * res.getDimension(R.dimen.synk_group_gap)
            return labelWidths(context, labels.map { it.toString() }).sum() <= available
        }
    }
}

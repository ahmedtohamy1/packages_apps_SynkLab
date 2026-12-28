/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.widget

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView

/** One choice of a picker grid. `isActivated` marks the current one. */
class SelectableTile @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    private val pressScale = SpringValue(1f) { scaleX = it; scaleY = it }

    init {
        background = ExpressiveContainerDrawable.tile(context)
        isClickable = true
        isFocusable = true
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        pressScale.animateTo(if (pressed) PRESSED_SCALE else 1f)
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = RadioButton::class.java.name
        info.isCheckable = true
        info.isChecked = isActivated
    }

    private companion object {
        const val PRESSED_SCALE = .96f
    }
}

/** A filter chip. `isSelected` marks the current one. */
class ExpressiveChip @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : TextView(context, attrs) {
    init {
        background = ExpressiveContainerDrawable.chip(context)
    }
}

/** A tonal icon button whose corners tighten while it is pressed. */
class ExpressiveIconButton @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {
    init {
        background = ExpressiveContainerDrawable.button(context)
    }
}

/** Marks a style thumbnail and the title below it as the current one, or not. */
object StyleThumbs {
    private const val RESTING_SCALE = .92f

    @JvmStatic
    fun setSelected(thumb: View, selected: Boolean) {
        thumb.isSelected = selected
        (thumb.parent as? LinearLayout)?.let { item ->
            for (i in 0 until item.childCount) {
                (item.getChildAt(i) as? TextView)?.isSelected = selected
            }
        }
        val scale = if (selected) 1f else RESTING_SCALE
        if (!thumb.isLaidOut) {
            thumb.scaleX = scale
            thumb.scaleY = scale
            return
        }
        if (thumb.scaleX == scale) return
        SpringValue(thumb.scaleX) { thumb.scaleX = it; thumb.scaleY = it }.animateTo(scale)
    }
}

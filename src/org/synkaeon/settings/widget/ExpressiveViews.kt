/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.widget

import android.content.Context
import android.util.AttributeSet
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton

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

/** A tonal icon button whose corners tighten while it is pressed. */
class ExpressiveIconButton @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {
    init {
        background = ExpressiveContainerDrawable.button(context)
    }
}

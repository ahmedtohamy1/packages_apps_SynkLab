/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.widget

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout

/**
 * A feature as a tile: its icon, its name, what it does and its switch. `isSelected` gives it the
 * colour of something that is on.
 */
class FeatureTileView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    private val pressScale = SpringValue(1f) { scaleX = it; scaleY = it }

    init {
        background = ExpressiveContainerDrawable.feature(context)
    }

    // The preference list gives each row a background and side padding. A tile brings its own.
    override fun setBackgroundResource(resId: Int) = Unit

    override fun setPaddingRelative(start: Int, top: Int, end: Int, bottom: Int) = Unit

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        pressScale.animateTo(if (pressed) PRESSED_SCALE else 1f)
    }

    // The switch has its own touch target and does not press with the tile.
    override fun dispatchSetPressed(pressed: Boolean) = Unit

    private companion object {
        const val PRESSED_SCALE = .97f
    }
}

/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.widget

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout

/** A tonal icon button whose corners tighten while it is pressed. */
class ExpressiveIconButton @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {
    init {
        background = ExpressiveContainerDrawable.button(context)
    }
}

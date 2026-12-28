/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.preferences

import android.content.Context
import android.util.AttributeSet
import android.widget.ImageView
import androidx.annotation.LayoutRes
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.android.settingslib.widget.GroupSectionDividerMixin
import org.synkaeon.settings.widget.CategoryCardView
import org.synkaeon.settings.widget.MorphShapeDrawable

/** Draws the colour, shape and icon of a Synk Lab category. The icon is `android:icon`. */
abstract class CategoryAccentPreference(
    context: Context, attrs: AttributeSet?, @LayoutRes layout: Int,
) : Preference(context, attrs), GroupSectionDividerMixin {

    private val accent: Int
    private val onAccent: Int
    private val shape: Int

    init {
        layoutResource = layout
        val a = context.obtainStyledAttributes(attrs, R.styleable.CategoryAccentPreference)
        accent = a.getColor(R.styleable.CategoryAccentPreference_accentColor, 0)
        onAccent = a.getColor(R.styleable.CategoryAccentPreference_onAccentColor, 0)
        shape = a.getInt(R.styleable.CategoryAccentPreference_morphShape, 0)
        a.recycle()
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        (holder.itemView as CategoryCardView).setAccent(accent, shape)
        val badge = holder.findViewById(R.id.category_badge) as ImageView
        // On a light theme the card is nearly as light as the accent, so the badge swaps them.
        val night = context.resources.configuration.isNightModeActive
        badge.background = MorphShapeDrawable(if (night) accent else onAccent, shape)
        badge.setImageDrawable(
            icon?.mutate()?.apply { setTint(if (night) onAccent else accent) })
    }
}

/** A category on the main page of Synk Lab, as a large card. */
class CategoryCardPreference(context: Context, attrs: AttributeSet?) :
    CategoryAccentPreference(context, attrs, R.layout.category_card), GridTile {

    /** Takes the full width instead of one of the two columns. */
    override val isWide: Boolean

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.CategoryAccentPreference)
        isWide = a.getBoolean(R.styleable.CategoryAccentPreference_wide, false)
        a.recycle()
    }

    // Set in XML.
    override fun setWide(wide: Boolean) = Unit
}

/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

@file:JvmName("ListPreferenceChoices")

package org.synkaeon.settings.preferences

import android.widget.TextView
import androidx.preference.ListPreference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import org.synkaeon.settings.utils.SynkLabStyle
import org.synkaeon.settings.widget.ExpressiveButtonGroup

private const val INLINE_LAYOUT_TAG = "synk_inline_choices"

/**
 * Picks the layout of [pref] after its entries were set: buttons in the row when all of them fit,
 * else [dialogLayout], where a tap opens the picker.
 */
fun chooseListLayout(pref: ListPreference, dialogLayout: Int) {
    pref.layoutResource =
        if (SynkLabStyle.isExpressive(pref.context) &&
            ExpressiveButtonGroup.fits(pref.context, pref.entries) &&
            pref.entryValues?.size == pref.entries.size
        ) R.layout.expressive_preference_choices else dialogLayout
}

/** Whether [pref] shows its entries as buttons, so a tap on the row has nothing to open. */
fun showsInlineChoices(pref: ListPreference) =
    pref.layoutResource == R.layout.expressive_preference_choices

/** Binds the buttons, or marks the current value of a row that opens the picker. */
fun bindListRow(pref: ListPreference, holder: PreferenceViewHolder) {
    if (!SynkLabStyle.isExpressive(pref.context)) return
    val summary = holder.findViewById(android.R.id.summary) as? TextView
    val entry = pref.entry
    val showsValue = entry != null && summary?.text?.toString() == entry.toString()
    if (!showsInlineChoices(pref)) {
        summary?.setTextColor(pref.context.getColorStateList(
            if (showsValue) R.color.list_value_text else R.color.list_summary_text))
        return
    }
    // The buttons show the value already.
    if (showsValue) summary?.visibility = android.view.View.GONE
    holder.itemView.isClickable = false
    holder.itemView.isFocusable = false
    val group = holder.findViewById(R.id.choices) as ExpressiveButtonGroup
    group.isEnabled = pref.isEnabled
    group.bind(pref.entries.map { it.toString() }, pref.findIndexOfValue(pref.value)) { index ->
        val value = pref.entryValues[index].toString()
        if (pref.callChangeListener(value)) pref.value = value
    }
}

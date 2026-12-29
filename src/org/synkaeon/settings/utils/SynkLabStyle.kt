/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.utils

import android.content.Context
import android.os.UserHandle
import android.provider.Settings

/** Whether the pages show cards and tiles, or the plain rows of the rest of Settings. */
object SynkLabStyle {
    const val KEY_ALL = "synk_lab_expressive"
    private const val KEY_MAIN = "synk_lab_expressive_main"

    /** For the pages inside of the categories. */
    @JvmStatic
    fun isExpressive(context: Context) = isOn(context, KEY_ALL)

    @JvmStatic
    fun isMainPageExpressive(context: Context) = isExpressive(context) || isOn(context, KEY_MAIN)

    private fun isOn(context: Context, key: String) = Settings.System.getIntForUser(
        context.contentResolver, key, 0, UserHandle.USER_CURRENT) != 0
}

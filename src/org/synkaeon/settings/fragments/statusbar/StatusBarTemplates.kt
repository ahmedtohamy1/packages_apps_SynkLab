/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.fragments.statusbar

import android.content.Context
import android.content.om.OverlayManager
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.util.AttributeSet
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.android.internal.logging.nano.MetricsProto.MetricsEvent
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.android.settingslib.widget.LayoutPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lineageos.providers.LineageSettings
import org.json.JSONObject
import org.synkaeon.settings.utils.SystemUtils

@SearchIndexable
class StatusBarTemplates : SettingsPreferenceFragment() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        addPreferencesFromResource(R.xml.status_bar_templates)
    }

    override fun getMetricsCategory() = MetricsEvent.AEONLAB

    companion object {
        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER = BaseSearchIndexProvider(R.xml.status_bar_templates)

        /** The overlays are not part of every build. */
        @JvmStatic
        fun isAvailable(context: Context) = Template.entries.any { it.isInstalled(context) }
    }
}

class StatusBarTemplatePreference(context: Context, attrs: AttributeSet?) :
    LayoutPreference(
        context,
        ComposeView(context).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { SettingsTheme { TemplatePicker() } }
        },
    ) {
    init {
        key = "status_bar_templates_picker"
        isSelectable = false
    }
}

private const val TAG = "StatusBarTemplates"
private const val CURRENT = "status_bar_template"
private const val BACKUP = "status_bar_template_backup"
private const val PREFIX = "org.synkaeon.statusbar."
private const val SIGNAL = "android.theme.customization.signal_icon"
private const val WIFI = "android.theme.customization.wifi_icon"
private const val BATTERY = "android.theme.customization.battery_style"
private const val SYSTEMUI = "com.android.systemui"

/** BatteryRepository.ICON_STYLE_THEMED */
private const val BATTERY_STYLE_THEMED = 4

private enum class Template(val id: String, @StringRes val title: Int) {
    XIAOMI("xiaomi", R.string.status_bar_template_xiaomi),
    SAMSUNG("samsung", R.string.status_bar_template_samsung);

    fun overlay(part: String) = "$PREFIX$id.$part"

    fun isInstalled(context: Context) = context.hasPackage(overlay("signal"))
}

private fun Context.hasPackage(name: String) =
    try {
        packageManager.getApplicationInfo(name, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

private fun Context.getSecure(key: String): String? =
    Settings.Secure.getStringForUser(contentResolver, key, UserHandle.USER_CURRENT)

private fun Context.putSecure(key: String, value: String?) {
    Settings.Secure.putStringForUser(contentResolver, key, value, UserHandle.USER_CURRENT)
}

private fun Context.themeJson() =
    runCatching {
            JSONObject(getSecure(Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES).orEmpty())
        }
        .getOrDefault(JSONObject())

/** Null goes back to what was there before the first template. */
private fun Context.applyTemplate(template: Template?) {
    val overlays = getSystemService(OverlayManager::class.java)!!
    val user = UserHandle.of(userId)
    val theme = themeJson()
    val themed =
        overlays.getOverlayInfosForTarget(SYSTEMUI, user).firstOrNull {
            it.category == BATTERY && it.isEnabled
        }
    if (template != null && getSecure(CURRENT).isNullOrEmpty()) {
        val backup =
            JSONObject()
                .put(SIGNAL, theme.optString(SIGNAL))
                .put(WIFI, theme.optString(WIFI))
                .put(BATTERY, themed?.packageName.orEmpty())
                .put("style", batteryStyle())
        putSecure(BACKUP, backup.toString())
    }
    val backup = runCatching { JSONObject(getSecure(BACKUP).orEmpty()) }.getOrDefault(JSONObject())

    fun switch(name: String, on: Boolean) {
        if (!hasPackage(name)) return
        runCatching { overlays.setEnabled(name, on, user) }
            .onFailure { Log.e(TAG, "Can't switch $name", it) }
    }
    for (other in Template.entries) {
        if (other == template) continue
        for (part in listOf("order", "icons", "battery")) switch(other.overlay(part), false)
    }

    // The theme engine of SystemUI switches these two
    for ((category, part) in listOf(SIGNAL to "signal", WIFI to "wifi")) {
        val name = template?.overlay(part) ?: backup.optString(category)
        if (name.isNotEmpty() && hasPackage(name)) theme.put(category, name)
        else theme.remove(category)
    }
    theme.put("_applied_timestamp", System.currentTimeMillis())
    putSecure(Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, theme.toString())

    val battery = template?.overlay("battery") ?: backup.optString(BATTERY)
    if (themed != null && themed.packageName != battery) switch(themed.packageName, false)
    if (battery.isNotEmpty()) switch(battery, true)
    if (template != null) {
        for (part in listOf("order", "icons")) switch(template.overlay(part), true)
        setBatteryStyle(BATTERY_STYLE_THEMED)
    } else if (backup.has("style")) {
        setBatteryStyle(backup.getInt("style"))
    }

    putSecure(CURRENT, template?.id)
    if (template == null) putSecure(BACKUP, null)
}

private fun Context.batteryStyle() =
    LineageSettings.System.getIntForUser(
        contentResolver,
        LineageSettings.System.STATUS_BAR_BATTERY_STYLE,
        0,
        UserHandle.USER_CURRENT,
    )

private fun Context.setBatteryStyle(style: Int) {
    LineageSettings.System.putIntForUser(
        contentResolver,
        LineageSettings.System.STATUS_BAR_BATTERY_STYLE,
        style,
        UserHandle.USER_CURRENT,
    )
}

@Composable
private fun TemplatePicker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf(context.getSecure(CURRENT).orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    val templates = remember { Template.entries.filter { it.isInstalled(context) } }

    fun pick(template: Template?) {
        val id = template?.id.orEmpty()
        if (busy || id == current) return
        busy = true
        scope.launch {
            val done =
                withContext(Dispatchers.IO) {
                    runCatching { context.applyTemplate(template) }
                        .onFailure { Log.e(TAG, "Can't apply $id", it) }
                        .isSuccess
                }
            busy = false
            if (done) {
                current = id
                // The order of the icons is only read when SystemUI starts
                SystemUtils.showSystemUiRestartDialog(context)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TemplateCard(null, R.string.status_bar_template_default, current.isEmpty()) { pick(null) }
        templates.forEach { TemplateCard(it, it.title, current == it.id) { pick(it) } }
    }
}

@Composable
private fun TemplateCard(
    template: Template?,
    @StringRes title: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier =
            Modifier.fillMaxWidth()
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceBright,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                RadioButton(selected = selected, onClick = null)
            }
            if (template != null) TemplatePreview(template)
            else
                Text(
                    stringResource(R.string.status_bar_template_default_summary),
                    style = MaterialTheme.typography.bodyMedium,
                )
        }
    }
}

/** Icons in the order of the template, straight from its overlays. */
@Composable
private fun TemplatePreview(template: Template) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val icons = remember(template) { context.previewIcons(template) }
    Surface(shape = CircleShape, color = colors.surface, contentColor = colors.onSurface) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("12:30", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            icons.forEach {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.onSurface),
                    modifier = Modifier.height(16.dp),
                )
            }
        }
    }
}

private fun Context.previewIcons(template: Template): List<ImageBitmap> =
    listOf(
            "icons" to "stat_sys_ringer_vibrate",
            "icons" to "stat_sys_alarm",
            "icons" to "stat_sys_data_bluetooth_connected",
            "signal" to "ic_signal_cellular_3_4_bar",
            "wifi" to "ic_wifi_signal_4",
            "battery" to "ic_template_battery",
        )
        .mapNotNull { (part, name) ->
            runCatching {
                    val overlay = template.overlay(part)
                    val source = createPackageContext(overlay, 0)
                    val id = source.resources.getIdentifier(name, "drawable", overlay)
                    val icon = checkNotNull(source.getDrawable(id))
                    val width = PREVIEW_HEIGHT * icon.intrinsicWidth / icon.intrinsicHeight
                    val bitmap =
                        Bitmap.createBitmap(width, PREVIEW_HEIGHT, Bitmap.Config.ARGB_8888)
                    icon.setBounds(0, 0, width, PREVIEW_HEIGHT)
                    icon.draw(Canvas(bitmap))
                    bitmap.asImageBitmap()
                }
                .onFailure { Log.w(TAG, "No preview of $name", it) }
                .getOrNull()
        }

private const val PREVIEW_HEIGHT = 72

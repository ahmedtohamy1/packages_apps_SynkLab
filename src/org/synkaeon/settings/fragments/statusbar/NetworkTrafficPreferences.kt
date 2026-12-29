/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.fragments.statusbar

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.util.AttributeSet
import android.view.View
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.settings.R
import com.android.settingslib.net.NetworkTrafficRenderer
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.android.settingslib.widget.LayoutPreference
import kotlinx.coroutines.delay

/** The status bar as it looks with the current settings, with made-up speeds. */
class NetworkTrafficPreviewPreference(context: Context, attrs: AttributeSet?) :
    LayoutPreference(context, composeView(context) { StatusBarPreview() }) {
    init {
        key = "network_traffic_preview"
        isSelectable = false
    }
}

/** A tile for each style, drawn by the code that draws the status bar. */
class NetworkTrafficStylePreference(context: Context, attrs: AttributeSet?) :
    LayoutPreference(context, composeView(context) { StylePicker() }) {
    init {
        key = Settings.System.NETWORK_TRAFFIC_STYLE
        isSelectable = false
    }
}

private fun composeView(context: Context, content: @Composable () -> Unit): View =
    ComposeView(context).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent { SettingsTheme { content() } }
    }

private data class TrafficSettings(
    val enabled: Boolean,
    val style: Int,
    val padding: Int,
    val mode: Int,
    val bits: Boolean,
    val hideArrows: Boolean,
)

private fun Context.readTrafficSettings(): TrafficSettings {
    fun get(key: String, default: Int) =
        Settings.System.getIntForUser(contentResolver, key, default, UserHandle.USER_CURRENT)
    return TrafficSettings(
        enabled = get(Settings.System.NETWORK_TRAFFIC_ENABLED, 0) != 0,
        style = get(Settings.System.NETWORK_TRAFFIC_STYLE, NetworkTrafficRenderer.STYLE_DEFAULT),
        padding =
            get(Settings.System.NETWORK_TRAFFIC_PADDING, 0)
                .coerceIn(0, NetworkTrafficRenderer.MAX_PADDING_DP),
        mode = get(Settings.System.NETWORK_TRAFFIC_MODE, NetworkTrafficRenderer.MODE_BOTH),
        bits = get(Settings.System.NETWORK_TRAFFIC_UNITS, 1) == 0,
        hideArrows = get(Settings.System.NETWORK_TRAFFIC_HIDEARROW, 0) != 0,
    )
}

@Composable
private fun rememberTrafficSettings(): TrafficSettings {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(context.readTrafficSettings()) }
    DisposableEffect(context) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    settings = context.readTrafficSettings()
                }
            }
        for (key in
            listOf(
                Settings.System.NETWORK_TRAFFIC_ENABLED,
                Settings.System.NETWORK_TRAFFIC_STYLE,
                Settings.System.NETWORK_TRAFFIC_PADDING,
                Settings.System.NETWORK_TRAFFIC_MODE,
                Settings.System.NETWORK_TRAFFIC_UNITS,
                Settings.System.NETWORK_TRAFFIC_HIDEARROW,
            )) {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(key), false, observer, UserHandle.USER_CURRENT)
        }
        settings = context.readTrafficSettings()
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return settings
}

@Composable
private fun rememberRenderer(): NetworkTrafficRenderer {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    return remember(context, density) {
        NetworkTrafficRenderer(density) { bits, prefix ->
                context.getString(
                    when (prefix) {
                        0 ->
                            if (bits) R.string.network_traffic_unit_kilobits
                            else R.string.network_traffic_unit_kilobytes
                        1 ->
                            if (bits) R.string.network_traffic_unit_megabits
                            else R.string.network_traffic_unit_megabytes
                        else ->
                            if (bits) R.string.network_traffic_unit_gigabits
                            else R.string.network_traffic_unit_gigabytes
                    }
                )
            }
            .apply {
                setFontFamily(
                    context.getString(com.android.internal.R.string.config_bodyFontFamily))
            }
    }
}

/** Upload and download in bytes per second. */
private val SampleSpeeds =
    listOf(
        70L to 940L,
        12_400L to 86_000L,
        48_000L to 1_260_000L,
        310_000L to 24_800_000L,
        2_140_000L to 380_000L,
    )

@Composable
private fun Traffic(
    settings: TrafficSettings,
    style: Int,
    speeds: Pair<Long, Long>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val renderer = rememberRenderer()
    renderer.setStyle(style)
    renderer.setMode(settings.mode)
    renderer.setBits(settings.bits)
    renderer.setHideArrows(settings.hideArrows)
    renderer.setSpeeds(speeds.first, speeds.second)
    val width = with(LocalDensity.current) { renderer.measureWidth().toDp() }
    Canvas(modifier.size(width, 22.dp)) {
        // Set again: the renderer keeps its state between a composition and the drawing
        renderer.setStyle(style)
        renderer.setMode(settings.mode)
        renderer.setBits(settings.bits)
        renderer.setHideArrows(settings.hideArrows)
        renderer.setSpeeds(speeds.first, speeds.second)
        renderer.draw(drawContext.canvas.nativeCanvas, 0f, size.width, size.height, color.toArgb())
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatusBarPreview() {
    val colors = MaterialTheme.colorScheme
    val settings = rememberTrafficSettings()
    var sample by remember { mutableIntStateOf(1) }
    LaunchedEffect(settings.enabled) {
        while (settings.enabled) {
            delay(SAMPLE_MILLIS)
            sample = (sample + 1) % SampleSpeeds.size
        }
    }
    val description = stringResource(R.string.network_traffic_preview)
    Surface(
        modifier =
            Modifier.fillMaxWidth().padding(bottom = 8.dp).clearAndSetSemantics {
                contentDescription = description
            },
        shape = RoundedCornerShape(28.dp),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(shape = CircleShape, color = colors.surface, contentColor = colors.onSurface) {
                Row(
                    modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("12:30", style = MaterialTheme.typography.labelLargeEmphasized)
                    Spacer(Modifier.weight(1f))
                    PreviewIcon(R.drawable.ic_network_traffic_preview_alarm)
                    if (settings.enabled) {
                        val padding by animateDpAsState(settings.padding.dp, label = "padding")
                        Spacer(Modifier.width(ICON_SPACING + padding.coerceAtLeast(0.dp)))
                        Traffic(
                            settings, settings.style, SampleSpeeds[sample], colors.onSurface)
                        Spacer(Modifier.width(ICON_SPACING + padding.coerceAtLeast(0.dp)))
                    } else {
                        Spacer(Modifier.width(ICON_SPACING))
                    }
                    PreviewIcon(R.drawable.ic_network_traffic_preview_signal)
                    Spacer(Modifier.width(ICON_SPACING))
                    PreviewIcon(R.drawable.ic_network_traffic_preview_wifi)
                    Spacer(Modifier.width(ICON_SPACING))
                    PreviewIcon(R.drawable.ic_network_traffic_preview_battery)
                }
            }
            Text(
                text = stringResource(StyleNames[settings.style.coerceIn(StyleNames.indices)]),
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun PreviewIcon(@DrawableRes icon: Int) {
    // The drawings fill their box, so that the space between them is the space that is seen
    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.height(14.dp))
}

@Composable
private fun StylePicker() {
    val context = LocalContext.current
    val settings = rememberTrafficSettings()
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .padding(bottom = 8.dp)
                .alpha(if (settings.enabled) 1f else 0.38f)
                .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.network_traffic_style_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp),
        )
        StyleNames.indices.chunked(COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { style ->
                    StyleTile(
                        settings = settings,
                        style = style,
                        name = StyleNames[style],
                        selected = settings.style == style,
                        modifier = Modifier.weight(1f),
                    ) {
                        Settings.System.putIntForUser(
                            context.contentResolver,
                            Settings.System.NETWORK_TRAFFIC_STYLE,
                            style,
                            UserHandle.USER_CURRENT,
                        )
                    }
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StyleTile(
    settings: TrafficSettings,
    style: Int,
    @StringRes name: Int,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val container by
        animateColorAsState(
            if (selected) colors.primary else colors.surfaceBright,
            MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "container",
        )
    val content = if (selected) colors.onPrimary else colors.onSurface
    val radius by
        animateDpAsState(
            if (selected) 32.dp else 16.dp,
            MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "corners",
        )
    val shape = RoundedCornerShape(radius.coerceAtLeast(0.dp))
    Surface(
        modifier =
            modifier
                .clip(shape)
                .selectable(
                    selected = selected,
                    enabled = settings.enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                ),
        shape = shape,
        color = container,
        contentColor = content,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.height(28.dp), contentAlignment = Alignment.Center) {
                Traffic(settings, style, SampleSpeeds[1], content)
            }
            Text(
                text = stringResource(name),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val COLUMNS = 3
private const val SAMPLE_MILLIS = 2000L
private val ICON_SPACING = 6.dp

/** In the order of the STYLE constants of [NetworkTrafficRenderer]. */
private val StyleNames =
    listOf(
        R.string.network_traffic_style_default,
        R.string.network_traffic_style_hyperos,
        R.string.network_traffic_style_coloros,
        R.string.network_traffic_style_one_ui,
        R.string.network_traffic_style_dual_row,
        R.string.network_traffic_style_single_line,
        R.string.network_traffic_style_pill,
    )

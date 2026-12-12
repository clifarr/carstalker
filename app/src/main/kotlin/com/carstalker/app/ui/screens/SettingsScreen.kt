package com.carstalker.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carstalker.app.BuildConfig
import com.carstalker.app.R
import com.carstalker.app.data.AppLinks
import com.carstalker.app.data.CustomPid
import com.carstalker.app.data.ThemeMode
import com.carstalker.app.service.OemBackgroundGuides
import com.carstalker.app.service.SettingsDestination
import com.carstalker.app.ui.CarStalkerViewModel
import com.carstalker.app.ui.components.BackgroundSteps
import com.carstalker.app.ui.components.ChoiceRow
import com.carstalker.app.ui.components.CustomPidDialog
import com.carstalker.app.ui.components.stalkerSwitchColors
import com.carstalker.app.ui.components.SectionHeader
import com.carstalker.app.ui.components.StalkerCard
import com.carstalker.app.ui.theme.LocalStalkerColors
import com.carstalker.core.obd.UnitSystem
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: CarStalkerViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stalker = LocalStalkerColors.current

    var newCustomPid by remember { mutableStateOf(false) }
    var editingCustomPid by remember { mutableStateOf<CustomPid?>(null) }
    var showPrivacy by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text("SETTINGS", style = MaterialTheme.typography.labelSmall, color = stalker.accent)
        Spacer(Modifier.height(3.dp))
        Text(
            "App preferences",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Preferences for the app and your car. Adapter and network setup live on the Connect screen.",
            style = MaterialTheme.typography.bodySmall,
            color = stalker.muted,
        )
        Spacer(Modifier.height(18.dp))

        SettingsSection("Units") {
            ChoiceRow(
                options = listOf(UnitSystem.METRIC to "Metric", UnitSystem.IMPERIAL to "Imperial"),
                selected = settings.unitSystem,
                onSelect = viewModel::setUnitSystem,
            )
        }

        SettingsSection("Appearance") {
            ChoiceRow(
                options = listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.DARK to "Dark",
                    ThemeMode.LIGHT to "Light",
                ),
                selected = settings.themeMode,
                onSelect = viewModel::setTheme,
            )
        }

        SettingsSection("Live data") {
            Column {
                var advancedPolling by remember { mutableStateOf(settings.pollIntervalMs > 0) }
                SwitchRow(
                    title = "Automatic polling",
                    description = "The adapter decides the fastest safe rate. Recommended.",
                    checked = settings.pollIntervalMs == 0,
                    onCheckedChange = { automatic ->
                        advancedPolling = !automatic
                        viewModel.setPollInterval(if (automatic) 0 else 100)
                    },
                )
                if (!advancedPolling && settings.pollIntervalMs == 0) {
                    Text(
                        "Fast values such as RPM are requested more often than slow values such as coolant.",
                        style = MaterialTheme.typography.bodySmall,
                        color = stalker.muted,
                    )
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Minimum gap between polls",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "${settings.pollIntervalMs} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = stalker.accent,
                        )
                    }
                    // 0 means automatic, which the switch above already owns. Keeping it out of
                    // the manual range stops the switch saying "off" while the slider says 0.
                    Slider(
                        value = settings.pollIntervalMs.coerceIn(50, 1000).toFloat(),
                        onValueChange = { viewModel.setPollInterval(it.roundToInt()) },
                        valueRange = 50f..1000f,
                        steps = 18,
                        colors = SliderDefaults.colors(
                            thumbColor = stalker.accent,
                            activeTrackColor = stalker.accent,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    )
                    Text(
                        "The adapter handles one command at a time, so fast values like RPM are polled more often than slow ones like coolant. Turn Automatic polling back on to let the adapter pick the rate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = stalker.muted,
                    )
                }
            }
            SwitchRow(
                title = "Keep screen on",
                description = "Useful while watching live data on a dash mount.",
                checked = settings.keepScreenOn,
                onCheckedChange = viewModel::setKeepScreenOn,
            )
        }

        SettingsSection("Dashboards") {
            Text(
                "Create a dashboard with only the values you need. Only the values on the active dashboard are polled, so a single-value dashboard updates much faster than a full screen.",
                style = MaterialTheme.typography.bodySmall,
                color = stalker.muted,
            )
            settings.dashboards.forEach { dashboard ->
                val active = dashboard.id == settings.activeDashboardId
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.RadioButton(
                        selected = active,
                        onClick = { viewModel.selectDashboard(dashboard.id) },
                        colors = androidx.compose.material3.RadioButtonDefaults.colors(
                            selectedColor = stalker.accent,
                            unselectedColor = stalker.muted,
                        ),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            dashboard.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            buildString {
                                append(
                                    when {
                                        dashboard.automatic -> "Automatic selection"
                                        dashboard.pids.isEmpty() -> "Blank"
                                        dashboard.pids.size == 1 -> "1 value"
                                        else -> "${dashboard.pids.size} values"
                                    },
                                )
                                append(if (dashboard.showGauges) " · gauges" else " · no gauges")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = stalker.muted,
                        )
                    }
                    if (active) {
                        OutlinedButton(onClick = viewModel::openPidPicker) { Text("Edit") }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = viewModel::createBlankDashboard, modifier = Modifier.fillMaxWidth()) {
                Text("New blank dashboard")
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { viewModel.duplicateDashboard(settings.activeDashboardId) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Duplicate active dashboard")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Advanced: custom PIDs can be added to any dashboard from the parameter picker.",
                style = MaterialTheme.typography.labelSmall,
                color = stalker.muted,
            )
        }

        SettingsSection("Custom PIDs") {
            if (settings.customPids.isEmpty()) {
                Text(
                    "Add manufacturer-specific parameters with your own formula. A, B, C and D are the response data bytes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = stalker.muted,
                )
            } else {
                settings.customPids.forEach { custom ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            Modifier.weight(1f).padding(vertical = 2.dp),
                        ) {
                            Text(
                                custom.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "PID ${custom.pidHex.uppercase(Locale.US)} · ${custom.unit.ifBlank { "no unit" }} · ${custom.formula}",
                                style = MaterialTheme.typography.labelSmall,
                                color = stalker.muted,
                                maxLines = 1,
                            )
                        }
                        Switch(
                            checked = custom.enabled,
                            onCheckedChange = { viewModel.setCustomPidEnabled(custom.pidHex, it) },
                            colors = stalkerSwitchColors(),
                        )
                        IconButton(onClick = { editingCustomPid = custom }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit ${custom.name}",
                                tint = stalker.muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { viewModel.removeCustomPid(custom.pidHex) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete ${custom.name}",
                                tint = stalker.muted,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
            OutlinedButton(onClick = { newCustomPid = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Add custom PID")
            }
        }

        SettingsSection("Recording in the background") {
            val health by viewModel.backgroundHealth.collectAsStateWithLifecycle()
            val recording by viewModel.recording.collectAsStateWithLifecycle()
            val guide = OemBackgroundGuides.forFamily(health.oemFamily)

            BackgroundStatusRow(
                title = "Foreground recording service",
                value = when {
                    health.recordingServiceActive -> "Active"
                    recording -> "Not protected"
                    else -> "Inactive"
                },
                detail = when {
                    health.recordingServiceActive ->
                        "Android is running the connected-device service for this recording."
                    recording ->
                        "A recording is active, but Android did not keep the service. Keep the app " +
                            "open; lock-screen recording may stop."
                    else -> "Starts automatically when a recording starts."
                },
                warning = recording && !health.recordingServiceActive,
            )
            BackgroundStatusRow(
                title = "Android background usage",
                value = when (health.androidBatteryExempt) {
                    true -> "Not restricted"
                    false -> "Android may optimize"
                    null -> "Unavailable"
                },
                detail = when (health.androidBatteryExempt) {
                    true -> "Android will not apply Doze to CarStalker. This does not change " +
                        "manufacturer battery or autostart controls."
                    false -> "This is normal and not an error by itself. The foreground service " +
                        "protects a recording; an exemption is optional."
                    null -> "This Android version could not report the exemption state."
                },
                warning = false,
            )
            BackgroundStatusRow(
                title = "Battery saver",
                value = when (health.powerSaveMode) {
                    true -> "On"
                    false -> "Off"
                    null -> "Unknown"
                },
                detail = when (health.powerSaveMode) {
                    true -> "Battery saver can delay background work. Turn it off while recording " +
                        "if pauses appear."
                    false -> "The system battery saver is off."
                    null -> "This Android version could not report battery saver state."
                },
                warning = health.powerSaveMode == true,
            )
            if (health.powerSaveMode == true) {
                OutlinedButton(
                    onClick = {
                        viewModel.openBackgroundSettings(SettingsDestination.ANDROID_BATTERY_SAVER)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Open battery saver settings") }
            }
            BackgroundStatusRow(
                title = "Notifications",
                value = when (health.notificationsAllowed) {
                    true -> "Allowed"
                    false -> "Disabled"
                    null -> "Unknown"
                },
                detail = when (health.notificationsAllowed) {
                    true -> "The ongoing recording notice can show its sample count and Stop action."
                    false -> "A recording can still run, but its notice may only appear in " +
                        "Android's Task Manager instead of the notification drawer."
                    null -> "This Android version could not report notification permission."
                },
                warning = health.notificationsAllowed == false,
            )
            health.lastSampleAgeMs?.let { age ->
                BackgroundStatusRow(
                    title = "Newest sample",
                    value = if (age < 2_000) "Just now" else "${age / 1_000} s ago",
                    detail = "If this stops advancing, Android has paused the poll loop.",
                    warning = age >= 10_000,
                )
            }

            Text(
                "${guide.title} background settings",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                if (guide.needsOemSpecificExplanation) {
                    "May need attention if recordings stop. Android cannot read these settings, " +
                        "so check them yourself; the buttons open the closest screen this phone offers."
                } else {
                    "Standard Android settings are usually enough. Change them only if recordings stop."
                },
                style = MaterialTheme.typography.bodySmall,
                color = stalker.muted,
            )
            BackgroundSteps(
                guide = guide,
                onAction = viewModel::openBackgroundSettings,
                showSource = true,
            )
            Text(
                "A recording test: start one, lock the screen for a few minutes, then return. " +
                    "Any pause is shown on the dashboard and written into the recording.",
                style = MaterialTheme.typography.bodySmall,
                color = stalker.muted,
            )
        }

        SettingsSection("Reports") {
            OutlinedTextField(
                value = settings.shopName,
                onValueChange = viewModel::setShopName,
                label = { Text("Shop name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Printed at the top of exported PDF reports. Leave blank for a personal report.",
                style = MaterialTheme.typography.bodySmall,
                color = stalker.muted,
            )
            SwitchRow(
                title = "Include full VIN in reports",
                description = "Off by default. When off, exported PDF reports mask the VIN except its last four characters.",
                checked = settings.includeVinInReports,
                onCheckedChange = viewModel::setIncludeVinInReports,
            )
        }

        SettingsSection("About") {
            AboutRow("Version", BuildConfig.VERSION_NAME)
            AboutRow("Release channel", BuildConfig.RELEASE_CHANNEL.replaceFirstChar { it.uppercase() })
            OutlinedButton(
                onClick = { showPrivacy = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Privacy policy") }
            OutlinedButton(
                onClick = viewModel::exportConnectionDiagnostics,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Export connection diagnostics") }
            OutlinedButton(
                onClick = { viewModel.openExternal(AppLinks.SOURCE) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Source code") }
            OutlinedButton(
                onClick = { viewModel.openExternal(AppLinks.ISSUES) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Report an issue") }
            OutlinedButton(
                onClick = { viewModel.openExternal(AppLinks.RELEASES) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Releases") }
            Text(
                "Glossary: OBD adapter = the ELM327 dongle; DTC = diagnostic trouble code; PID = parameter identifier; Mode 06 = the ECU's own monitor self-tests; readiness = whether those monitors have completed.",
                style = MaterialTheme.typography.labelSmall,
                color = stalker.muted,
            )
            Text(
                "CarStalker is open source under the MIT license. Diagnostics export is local and contains no VIN or location.",
                style = MaterialTheme.typography.bodySmall,
                color = stalker.muted,
            )
        }

        Spacer(Modifier.height(26.dp))
    }

    if (newCustomPid || editingCustomPid != null) {
        CustomPidDialog(
            initial = editingCustomPid,
            onDismiss = {
                newCustomPid = false
                editingCustomPid = null
            },
            onSave = { custom ->
                viewModel.addCustomPid(custom)
                newCustomPid = false
                editingCustomPid = null
            },
        )
    }

    if (showPrivacy) {
        PrivacyPolicyDialog(
            onDismiss = { showPrivacy = false },
            onOpenOnline = { viewModel.openExternal(AppLinks.PRIVACY_POLICY) },
        )
    }
}

@Composable
private fun PrivacyPolicyDialog(onDismiss: () -> Unit, onOpenOnline: () -> Unit) {
    val context = LocalContext.current
    val policy = remember(context) {
        context.resources.openRawResource(R.raw.privacy_policy)
            .bufferedReader()
            .use { it.readText() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Privacy policy") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    policy,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenOnline) { Text("Open online") }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    SectionHeader(title)
    Spacer(Modifier.height(8.dp))
    StalkerCard {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
    }
    Spacer(Modifier.height(20.dp))
}

/**
 * One verifiable background-recording fact. Colour is never the only signal: the value text
 * says what the state is.
 */
@Composable
private fun BackgroundStatusRow(
    title: String,
    value: String,
    detail: String,
    warning: Boolean,
) {
    val stalker = LocalStalkerColors.current
    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                value,
                style = MaterialTheme.typography.labelMedium,
                color = if (warning) stalker.warning else stalker.muted,
            )
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = stalker.muted)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val stalker = LocalStalkerColors.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(description, style = MaterialTheme.typography.bodySmall, color = stalker.muted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = stalkerSwitchColors(),
        )
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    val stalker = LocalStalkerColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = stalker.muted)
    }
}

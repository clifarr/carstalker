package com.carstalker.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.carstalker.app.service.BackgroundOemGuide
import com.carstalker.app.service.GuideConfidence
import com.carstalker.app.service.SettingsDestination
import com.carstalker.app.ui.theme.LocalStalkerColors

/**
 * Manufacturer settings that may affect background recording.
 *
 * The steps are reference guidance, not a checklist: Android exposes no API for Xiaomi's "No
 * restrictions", Samsung's Never sleeping list or any other proprietary battery switch, so the
 * app cannot know whether a step is done and must not pretend otherwise.
 */
@Composable
fun BackgroundSteps(
    guide: BackgroundOemGuide,
    onAction: (SettingsDestination) -> Unit,
    modifier: Modifier = Modifier,
    showSource: Boolean = false,
) {
    val stalker = LocalStalkerColors.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        guide.steps.forEach { step ->
            Column(Modifier.fillMaxWidth()) {
                Text(
                    step.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                step.action?.let { destination ->
                    TextButton(
                        onClick = { onAction(destination) },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) {
                        Text(
                            step.actionLabel ?: "Open settings",
                            style = MaterialTheme.typography.labelMedium,
                            color = stalker.accent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (showSource) {
            Text(
                when (guide.sourceConfidence) {
                    GuideConfidence.DOCUMENTED -> "Source: the manufacturer's documentation."
                    GuideConfidence.TESTED ->
                        "Source: CarStalker device testing; menus can still differ by version."
                    GuideConfidence.COMMUNITY ->
                        "Source: user reports, not an official Android API; menus differ by version."
                    GuideConfidence.GENERIC -> "Uses Android's standard settings only."
                },
                style = MaterialTheme.typography.labelSmall,
                color = stalker.muted,
            )
        }
    }
}

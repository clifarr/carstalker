package com.carstalker.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.carstalker.app.service.ConnectionState
import com.carstalker.app.ui.theme.Carbon
import com.carstalker.app.ui.theme.LocalStalkerColors

/**
 * Blocking scrim shown while the session connects or initializes. It belongs in the shell's
 * top-level box, not in ConnectScreen: the screen only covers the Scaffold content area, so a
 * scrim drawn there stops at the tab bar and leaves it bright and tappable.
 */
@Composable
fun ConnectingOverlay(connection: ConnectionState) {
    val stalker = LocalStalkerColors.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Carbon.copy(alpha = 0.72f))
            // Swallow taps so the dimmed content and tab bar underneath stay blocked.
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                Modifier.padding(horizontal = 34.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(
                    color = stalker.accent,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(46.dp),
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    when (val state = connection) {
                        is ConnectionState.Initializing -> state.stage
                        else -> "Connecting to adapter"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Keep the ignition on",
                    style = MaterialTheme.typography.bodySmall,
                    color = stalker.muted,
                )
            }
        }
    }
}

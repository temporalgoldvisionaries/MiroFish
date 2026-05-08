package com.mirofish.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirofish.app.ui.components.PrimaryButton
import com.mirofish.app.ui.theme.*
import com.mirofish.app.viewmodel.MiroFishViewModel

@Composable
fun HomeScreen(
    viewModel: MiroFishViewModel,
    onNavigateToWorkflow: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Logo / icon area
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Indigo100),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.BubbleChart,
                contentDescription = null,
                tint = Indigo600,
                modifier = Modifier.size(56.dp),
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "MiroFish",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            "Social Media Opinion Simulator",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(48.dp))

        // Server status
        val serverStatusText = when {
            state.serverError != null -> "Server error: ${state.serverError}"
            state.serverReady        -> "Local server ready"
            else                     -> "Starting local server…"
        }
        val serverStatusColor = when {
            state.serverError != null -> Rose500
            state.serverReady        -> Emerald500
            else                     -> Amber500
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(serverStatusColor),
            )
            Text(serverStatusText, style = MaterialTheme.typography.bodyMedium, color = serverStatusColor)
        }

        Spacer(Modifier.height(32.dp))

        PrimaryButton(
            text = "Start New Simulation",
            onClick = onNavigateToWorkflow,
            enabled = state.serverReady,
        )

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onNavigateToSettings,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(10.dp),
        ) {
            Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Settings & API Keys", fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(48.dp))

        Text(
            "Upload documents → Build knowledge graph → Simulate social discourse → AI report",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

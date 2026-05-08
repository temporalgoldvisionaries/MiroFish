package com.mirofish.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirofish.app.ui.components.*
import com.mirofish.app.ui.theme.*
import com.mirofish.app.viewmodel.MiroFishViewModel

@Composable
fun Step3Screen(viewModel: MiroFishViewModel, onNext: () -> Unit) {
    val state by viewModel.state.collectAsState()

    var maxRounds      by remember { mutableStateOf(10f) }
    var enableTwitter  by remember { mutableStateOf(true) }
    var enableReddit   by remember { mutableStateOf(true) }

    val running  = state.runId != null && !state.simulationComplete
    val done     = state.simulationComplete

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard("Step 3 — Run Simulation") {
            if (!running && !done) {
                Text("Max rounds: ${maxRounds.toInt()}", style = MaterialTheme.typography.bodyMedium)
                Slider(value = maxRounds, onValueChange = { maxRounds = it }, valueRange = 3f..50f, steps = 46)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Info Plaza (Twitter)")
                    Switch(checked = enableTwitter, onCheckedChange = { enableTwitter = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Topic Community (Reddit)")
                    Switch(checked = enableReddit, onCheckedChange = { enableReddit = it })
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.runSimulation(maxRounds.toInt(), enableTwitter, enableReddit) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                    enabled = !state.loading,
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Start Simulation", fontWeight = FontWeight.SemiBold)
                }
            }

            // Live status
            state.runStatus?.let { status ->
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Round", "${status.currentRound}", color = Indigo600, modifier = Modifier.weight(1f))
                    StatCard("Twitter", "${status.twitterActionCount}", color = Sky500, modifier = Modifier.weight(1f))
                    StatCard("Reddit", "${status.redditActionCount}", color = Amber500, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val statusText = if (done) "Completed" else "Running"
                    val statusColor = if (done) Emerald500 else Indigo600
                    Chip(statusText, color = if (done) MaterialTheme.colorScheme.primaryContainer else Indigo100, textColor = statusColor)
                    Text(
                        "%.0fs elapsed".format(status.elapsedSeconds),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!done) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { /* stop not yet wired — requires run_id endpoint */ },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Rose500),
                    ) {
                        Icon(Icons.Default.Stop, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Stop")
                    }
                }
            }

            if (done) {
                Spacer(Modifier.height(16.dp))
                PrimaryButton(text = "Next: Generate Report →", onClick = onNext)
            }
        }

        state.error?.let { ErrorBanner(it, onDismiss = viewModel::clearError) }
    }
}

package com.mirofish.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mirofish.app.ui.components.*
import com.mirofish.app.viewmodel.MiroFishViewModel

@Composable
fun Step2Screen(viewModel: MiroFishViewModel, onNext: () -> Unit) {
    val state by viewModel.state.collectAsState()

    var enableTwitter     by remember { mutableStateOf(true) }
    var enableReddit      by remember { mutableStateOf(true) }
    var requirement       by remember { mutableStateOf("") }
    var useLlmEnhancement by remember { mutableStateOf(false) }

    val preparing = state.loading && state.prepareProgress < 100
    val ready     = state.simulationId != null && !state.loading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard("Step 2 — Environment Setup") {
            Text(
                "Configure which platforms agents will participate in and generate their profiles.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Info Plaza (Twitter)", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = enableTwitter, onCheckedChange = { enableTwitter = it })
            }
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Topic Community (Reddit)", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = enableReddit, onCheckedChange = { enableReddit = it })
            }
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("LLM Profile Enhancement", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Enriches each agent persona with LLM-generated context. Slower but richer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = useLlmEnhancement, onCheckedChange = { useLlmEnhancement = it })
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = requirement,
                onValueChange = { requirement = it },
                label = { Text("Simulation requirement (optional)") },
                modifier = Modifier.fillMaxWidth().height(80.dp),
                maxLines = 3,
            )
            Spacer(Modifier.height(16.dp))

            if (preparing) {
                ProgressSection(
                    progress = state.prepareProgress,
                    message = state.prepareMessage.ifBlank { "Generating agent profiles…" },
                )
            } else if (!ready) {
                PrimaryButton(
                    text = "Prepare Simulation",
                    onClick = {
                        viewModel.prepareSimulation(enableTwitter, enableReddit, requirement, useLlmEnhancement)
                    },
                    enabled = (enableTwitter || enableReddit) && !state.loading,
                    loading = state.loading,
                )
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Environment ready!", style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Simulation ID: ${state.simulationId}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Spacer(Modifier.height(12.dp))
                PrimaryButton(text = "Next: Run Simulation →", onClick = onNext)
            }
        }

        state.error?.let { ErrorBanner(it, onDismiss = viewModel::clearError) }
    }
}

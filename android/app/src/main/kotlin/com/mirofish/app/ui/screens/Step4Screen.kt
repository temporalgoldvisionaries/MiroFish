package com.mirofish.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirofish.app.ui.components.*
import com.mirofish.app.viewmodel.MiroFishViewModel

@Composable
fun Step4Screen(viewModel: MiroFishViewModel, onNext: () -> Unit) {
    val state by viewModel.state.collectAsState()

    var requirement by remember { mutableStateOf("") }

    val generating = state.loading && state.reportId != null && state.report == null
    val reportReady = state.report != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard("Step 4 — Generate Report") {
            if (!reportReady) {
                OutlinedTextField(
                    value = requirement,
                    onValueChange = { requirement = it },
                    label = { Text("Report focus (optional)") },
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                    maxLines = 3,
                )
                Spacer(Modifier.height(12.dp))

                if (generating) {
                    ProgressSection(
                        progress = state.reportProgress?.progress ?: 0,
                        message = state.reportProgress?.currentSectionTitle ?: "Generating report…",
                    )
                } else {
                    PrimaryButton(
                        text = "Generate AI Report",
                        onClick = { viewModel.generateReport(requirement) },
                        enabled = !state.loading,
                        loading = state.loading,
                    )
                }
            }

            if (reportReady) {
                val report = state.report!!
                Text(
                    "Report ready — ${report.sections.size} sections",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                report.sections.forEachIndexed { idx, section ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${idx + 1}. ${section.title}", fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                section.content.take(300) + if (section.content.length > 300) "…" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(8.dp))
                PrimaryButton(text = "Next: Interview Agents →", onClick = onNext)
            }
        }

        state.error?.let { ErrorBanner(it, onDismiss = viewModel::clearError) }
    }
}

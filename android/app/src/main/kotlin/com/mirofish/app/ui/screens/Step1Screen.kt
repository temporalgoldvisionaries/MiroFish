package com.mirofish.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirofish.app.ui.components.*
import com.mirofish.app.ui.theme.*
import com.mirofish.app.viewmodel.MiroFishViewModel

@Composable
fun Step1Screen(viewModel: MiroFishViewModel, onNext: () -> Unit) {
    val state   by viewModel.state.collectAsState()
    val context = LocalContext.current

    var projectName   by remember { mutableStateOf("My Simulation") }
    var requirement   by remember { mutableStateOf("") }
    var selectedUris  by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var chunkSize     by remember { mutableStateOf(500f) }
    var chunkOverlap  by remember { mutableStateOf(50f) }
    var graphName     by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris -> selectedUris = (selectedUris + uris).distinct() }

    val ontologyReady = state.ontology != null
    val graphReady    = state.graphId != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {

        // ── Phase A: Ontology generation ──────────────────────────────────────
        SectionCard("Step 1A — Upload & Generate Ontology") {
            OutlinedTextField(
                value = projectName,
                onValueChange = { projectName = it },
                label = { Text("Project name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = requirement,
                onValueChange = { requirement = it },
                label = { Text("Simulation requirement (optional)") },
                modifier = Modifier.fillMaxWidth().height(96.dp),
                maxLines = 4,
            )
            Spacer(Modifier.height(12.dp))

            // File list
            selectedUris.forEachIndexed { idx, uri ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.AttachFile, null, tint = Indigo600, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        uri.lastPathSegment ?: "file_$idx",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { selectedUris = selectedUris.toMutableList().also { it.removeAt(idx) } }) {
                        Icon(Icons.Default.Delete, null, tint = Rose500, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { filePicker.launch("*/*") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Files (PDF / MD / TXT)")
            }

            Spacer(Modifier.height(12.dp))

            if (state.loading && !ontologyReady) {
                ProgressSection(progress = 50, message = "Analysing documents with LLM…")
            } else {
                PrimaryButton(
                    text = "Generate Ontology",
                    onClick = { viewModel.generateOntology(context, selectedUris, projectName, requirement) },
                    enabled = selectedUris.isNotEmpty() && !state.loading,
                    loading = state.loading && !ontologyReady,
                )
            }
        }

        // ── Ontology result ───────────────────────────────────────────────────
        if (ontologyReady) {
            SectionCard("Generated Ontology") {
                Text("Entity Types", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.ontology!!.entityTypes.forEach { et ->
                        Chip(text = et.name)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Edge Types", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.ontology!!.edgeTypes.forEach { et ->
                        Chip(text = et.name, color = MaterialTheme.colorScheme.surfaceVariant, textColor = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // ── Phase B: Graph building ───────────────────────────────────────────
        if (ontologyReady) {
            SectionCard("Step 1B — Build Knowledge Graph") {
                Text("Chunk size: ${chunkSize.toInt()} chars", style = MaterialTheme.typography.bodyMedium)
                Slider(value = chunkSize, onValueChange = { chunkSize = it }, valueRange = 200f..1000f, steps = 15)
                Spacer(Modifier.height(4.dp))
                Text("Chunk overlap: ${chunkOverlap.toInt()} chars", style = MaterialTheme.typography.bodyMedium)
                Slider(value = chunkOverlap, onValueChange = { chunkOverlap = it }, valueRange = 0f..200f, steps = 19)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = graphName,
                    onValueChange = { graphName = it },
                    label = { Text("Graph name (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(12.dp))

                if (state.loading && !graphReady) {
                    ProgressSection(progress = state.buildProgress, message = state.buildMessage.ifBlank { "Building graph…" })
                } else if (!graphReady) {
                    PrimaryButton(
                        text = "Build Graph",
                        onClick = { viewModel.buildGraph(chunkSize.toInt(), chunkOverlap.toInt(), graphName) },
                        enabled = !state.loading,
                    )
                } else {
                    val data = state.graphData
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("Nodes", data?.nodeCount?.toString() ?: "—", color = Emerald500, modifier = Modifier.weight(1f))
                        StatCard("Edges", data?.edgeCount?.toString() ?: "—", color = Sky500, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(text = "Next: Environment Setup →", onClick = onNext)
                }
            }
        }

        state.error?.let { ErrorBanner(it, onDismiss = viewModel::clearError) }
    }
}

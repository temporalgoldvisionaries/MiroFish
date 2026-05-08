package com.mirofish.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirofish.app.ui.components.ErrorBanner
import com.mirofish.app.ui.components.SectionCard
import com.mirofish.app.ui.theme.*
import com.mirofish.app.viewmodel.MiroFishViewModel

private data class ChatMessage(val role: String, val text: String)   // role: "user" | "agent"

@Composable
fun Step5Screen(viewModel: MiroFishViewModel) {
    val state by viewModel.state.collectAsState()

    var agentName  by remember { mutableStateOf("") }
    var question   by remember { mutableStateOf("") }
    val history    = remember { mutableStateListOf<ChatMessage>() }
    val listState  = rememberLazyListState()

    // Append agent response when it arrives
    val latestResponse = state.interviewResponse
    LaunchedEffect(latestResponse) {
        if (latestResponse != null) {
            history.add(ChatMessage("agent", latestResponse))
            listState.animateScrollToItem(history.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard("Step 5 — Interview Agents") {
            OutlinedTextField(
                value = agentName,
                onValueChange = { agentName = it },
                label = { Text("Agent name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }

        // Chat history
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(history) { msg ->
                val isUser  = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .background(
                                color = if (isUser) Indigo600 else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(
                                    topStart = 12.dp, topEnd = 12.dp,
                                    bottomStart = if (isUser) 12.dp else 2.dp,
                                    bottomEnd = if (isUser) 2.dp else 12.dp,
                                )
                            )
                            .padding(10.dp),
                    ) {
                        Text(
                            msg.text,
                            color = if (isUser) White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            if (state.interviewLoading) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Indigo600)
                        }
                    }
                }
            }
        }

        // Input bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Ask the agent…") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            IconButton(
                onClick = {
                    val q = question.trim()
                    if (q.isNotBlank()) {
                        history.add(ChatMessage("user", q))
                        viewModel.interview(agentName.ifBlank { "Agent" }, q)
                        question = ""
                    }
                },
                enabled = !state.interviewLoading,
                modifier = Modifier
                    .size(48.dp)
                    .background(Indigo600, RoundedCornerShape(10.dp)),
            ) {
                Icon(Icons.Default.Send, null, tint = White)
            }
        }

        state.error?.let { ErrorBanner(it, onDismiss = viewModel::clearError) }
    }
}

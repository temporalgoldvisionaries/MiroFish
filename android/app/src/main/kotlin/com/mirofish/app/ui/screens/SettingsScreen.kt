package com.mirofish.app.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mirofish.app.ui.components.PrimaryButton
import com.mirofish.app.ui.components.SectionCard

private const val PREFS = "mirofish_prefs"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var llmApiKey   by remember { mutableStateOf(prefs.getString("LLM_API_KEY", "") ?: "") }
    var llmBaseUrl  by remember { mutableStateOf(prefs.getString("LLM_BASE_URL", "https://api.openai.com/v1") ?: "") }
    var llmModel    by remember { mutableStateOf(prefs.getString("LLM_MODEL_NAME", "gpt-4o-mini") ?: "") }
    var zepApiKey   by remember { mutableStateOf(prefs.getString("ZEP_API_KEY", "") ?: "") }
    var showKey     by remember { mutableStateOf(false) }
    var saved       by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard("LLM Configuration") {
                OutlinedTextField(
                    value = llmApiKey,
                    onValueChange = { llmApiKey = it; saved = false },
                    label = { Text("LLM API Key") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = llmBaseUrl,
                    onValueChange = { llmBaseUrl = it; saved = false },
                    label = { Text("LLM Base URL") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = llmModel,
                    onValueChange = { llmModel = it; saved = false },
                    label = { Text("Model Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            SectionCard("Zep Graph Memory") {
                OutlinedTextField(
                    value = zepApiKey,
                    onValueChange = { zepApiKey = it; saved = false },
                    label = { Text("Zep API Key") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
            }

            if (saved) {
                Text(
                    "Settings saved. Restart the app for changes to take effect.",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            PrimaryButton(text = "Save Settings", onClick = {
                prefs.edit()
                    .putString("LLM_API_KEY", llmApiKey)
                    .putString("LLM_BASE_URL", llmBaseUrl)
                    .putString("LLM_MODEL_NAME", llmModel)
                    .putString("ZEP_API_KEY", zepApiKey)
                    .apply()
                // Write to environment for the embedded Python server
                System.setProperty("LLM_API_KEY", llmApiKey)
                System.setProperty("LLM_BASE_URL", llmBaseUrl)
                System.setProperty("LLM_MODEL_NAME", llmModel)
                System.setProperty("ZEP_API_KEY", zepApiKey)
                saved = true
            })
        }
    }
}

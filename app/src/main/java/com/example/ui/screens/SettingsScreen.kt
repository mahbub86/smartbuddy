package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.OpenRouterQwenClient
import com.example.model.AiMode
import com.example.model.DispatchStatus
import com.example.model.LocalModelStatus
import com.example.model.SmartBuddyUiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun SettingsScreen(
    uiState: SmartBuddyUiState,
    onArduinoIpChange: (String) -> Unit,
    onTestArduino: () -> Unit,
    onAiModeChange: (AiMode) -> Unit,
    onOpenRouterKeyChange: (String) -> Unit,
    onLocalModelSelected: (Uri) -> Unit,
    onLoadLocalModel: () -> Unit,
    onUnloadLocalModel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showApiKey by rememberSaveable { mutableStateOf(false) }

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onLocalModelSelected(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "Settings & Hardware",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Configure your Arduino OLED endpoint and Hybrid Qwen AI engine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Arduino IP Card
            SettingsCard(title = "Arduino OLED Target", icon = Icons.Rounded.Router) {
                OutlinedTextField(
                    value = uiState.arduinoIp,
                    onValueChange = onArduinoIpChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("arduino_ip_input"),
                    label = { Text("Arduino Local IP / Host") },
                    placeholder = { Text("192.168.68.53") },
                    singleLine = true,
                    supportingText = {
                        Text(
                            text = "Saved in SharedPreferences. Dispatches GET /mood, /draw, and /text.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (val ds = uiState.dispatchStatus) {
                            is DispatchStatus.Success -> "Reachable (HTTP ${ds.httpCode})"
                            is DispatchStatus.Error -> ds.message
                            is DispatchStatus.Sending -> "Pinging..."
                            DispatchStatus.Idle -> "Ready on LAN"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when (uiState.dispatchStatus) {
                            is DispatchStatus.Success -> EmeraldSuccess
                            is DispatchStatus.Error -> AmberWarning
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedButton(
                        onClick = onTestArduino,
                        modifier = Modifier.testTag("test_arduino_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Test Ping")
                    }
                }
            }

            // 2. AI Mode Switch Card
            SettingsCard(
                title = "Qwen AI Engine Mode",
                icon = if (uiState.aiMode == AiMode.CLOUD_OPENROUTER) {
                    Icons.Rounded.Cloud
                } else {
                    Icons.Rounded.Memory
                }
            ) {
                val isLocalMode = uiState.aiMode == AiMode.LOCAL_OFFLINE
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isLocalMode) {
                                    "Mode 2: Offline Local GGUF Model"
                                } else {
                                    "Mode 1: OpenRouter Free Cloud Qwen"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isLocalMode) {
                                    "Llamatik llama.cpp runner (qwen-0.8b.gguf)"
                                } else {
                                    "${OpenRouterQwenClient.PRIMARY_MODEL_ID} (fallback: gemma-4-31b)"
                                },
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = isLocalMode,
                            onCheckedChange = { checked ->
                                onAiModeChange(
                                    if (checked) AiMode.LOCAL_OFFLINE else AiMode.CLOUD_OPENROUTER
                                )
                            },
                            modifier = Modifier.testTag("ai_mode_switch")
                        )
                    }
                }
            }

            // 3. Mode 1: OpenRouter Free API Key Card
            SettingsCard(title = "Mode 1: OpenRouter Cloud Key", icon = Icons.Rounded.Key) {
                OutlinedTextField(
                    value = uiState.openRouterApiKey,
                    onValueChange = onOpenRouterKeyChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("openrouter_key_input"),
                    label = { Text("OpenRouter API Key") },
                    placeholder = { Text("sk-or-v1-...") },
                    singleLine = true,
                    visualTransformation = if (showApiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { showApiKey = !showApiKey },
                            modifier = Modifier.testTag("toggle_api_key_visibility")
                        ) {
                            Icon(
                                imageVector = if (showApiKey) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (showApiKey) {
                                    "Hide API key"
                                } else {
                                    "Show API key"
                                }
                            )
                        }
                    },
                    supportingText = {
                        Text(
                            text = if (uiState.openRouterApiKey.isBlank() && uiState.hasEnvFallbackKey) {
                                "Using default OPENROUTER_API_KEY from build secrets. Enter a key here to override."
                            } else {
                                "Primary: ${OpenRouterQwenClient.PRIMARY_MODEL_ID}. Saved in SharedPreferences."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                )
            }

            // 4. Mode 2: Local GGUF Model Picker Card
            SettingsCard(title = "Mode 2: Offline Local GGUF Model", icon = Icons.Rounded.Memory) {
                Text(
                    text = "Select a local Qwen .gguf file (e.g., qwen-0.8b.gguf). It will be copied to internal app cache and initialized with Llamatik LlamaBridge.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val modelStatus = uiState.localModelStatus
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = when (modelStatus) {
                        is LocalModelStatus.Loaded -> EmeraldContainer
                        is LocalModelStatus.Error -> CrimsonContainer
                        is LocalModelStatus.SelectedReady, is LocalModelStatus.CopyingAndLoading -> AmberContainer
                        LocalModelStatus.NotSelected -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (modelStatus) {
                            is LocalModelStatus.CopyingAndLoading -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                            is LocalModelStatus.Loaded -> {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Model loaded",
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            else -> Unit
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (modelStatus) {
                                    LocalModelStatus.NotSelected -> "No .gguf model file selected"
                                    is LocalModelStatus.SelectedReady -> "Selected: ${modelStatus.fileName}"
                                    is LocalModelStatus.CopyingAndLoading -> "Copying to cache & loading ${modelStatus.fileName}..."
                                    is LocalModelStatus.Loaded -> "Loaded: ${modelStatus.fileName} (Llamatik)"
                                    is LocalModelStatus.Error -> modelStatus.message
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = when (modelStatus) {
                                    is LocalModelStatus.Loaded -> EmeraldSuccess
                                    is LocalModelStatus.Error -> CrimsonError
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { modelPickerLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_gguf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Select .gguf Model File")
                    }

                    if (modelStatus is LocalModelStatus.Loaded) {
                        OutlinedButton(
                            onClick = onUnloadLocalModel,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("unload_gguf_button")
                        ) {
                            Text("Unload")
                        }
                    } else {
                        Button(
                            onClick = onLoadLocalModel,
                            enabled = uiState.localModelUri.isNotBlank() &&
                                modelStatus !is LocalModelStatus.CopyingAndLoading,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("load_gguf_button")
                        ) {
                            Text("Init")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OpenRouterQwenClient
import com.example.model.AiMode
import com.example.model.DispatchStatus
import com.example.model.LocalModelStatus
import com.example.model.PipelinePhase
import com.example.model.RobotCommand
import com.example.model.SmartBuddyUiState
import com.example.model.SpeechLang
import com.example.ui.components.OledPreviewCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseListeningGlow

@Composable
fun StudioScreen(
    uiState: SmartBuddyUiState,
    onMicClick: () -> Unit,
    onSpeechLangChange: (SpeechLang) -> Unit,
    onSubmitTypedCommand: (String) -> Unit,
    onResendCommand: () -> Unit,
    onToggleSettingsCard: () -> Unit,
    onArduinoIpChange: (String) -> Unit,
    onTestArduino: () -> Unit,
    onAiModeChange: (AiMode) -> Unit,
    onOpenRouterKeyChange: (String) -> Unit,
    onLocalModelSelected: (Uri) -> Unit,
    onLoadLocalModel: () -> Unit,
    onReplaySplash: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var askBuddyInput by rememberSaveable { mutableStateOf("") }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val isWideLayout = maxWidth >= 840.dp
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            StudioHeader(
                uiState = uiState,
                onToggleSettingsCard = onToggleSettingsCard,
                onReplaySplash = onReplaySplash,
                modifier = Modifier.widthIn(max = if (isWideLayout) 1100.dp else 600.dp)
            )

            // Top Collapsible Settings / AI Mode Bar Card
            CollapsibleAiModeBar(
                uiState = uiState,
                onToggleExpand = onToggleSettingsCard,
                onArduinoIpChange = onArduinoIpChange,
                onTestArduino = onTestArduino,
                onAiModeChange = onAiModeChange,
                onOpenRouterKeyChange = onOpenRouterKeyChange,
                onLocalModelSelected = onLocalModelSelected,
                onLoadLocalModel = onLoadLocalModel,
                modifier = Modifier.widthIn(max = if (isWideLayout) 1100.dp else 600.dp)
            )

            // Dismissible Error Banner
            AnimatedVisibility(
                visible = !uiState.errorBanner.isNullOrBlank(),
                modifier = Modifier.widthIn(max = if (isWideLayout) 1100.dp else 600.dp)
            ) {
                ErrorBannerCard(
                    message = uiState.errorBanner.orEmpty(),
                    onDismiss = onDismissError
                )
            }

            if (isWideLayout) {
                Row(
                    modifier = Modifier.widthIn(max = 1100.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        VoiceControlCard(
                            uiState = uiState,
                            askBuddyInput = askBuddyInput,
                            onAskBuddyInputChange = { askBuddyInput = it },
                            onSubmitTyped = {
                                if (askBuddyInput.isNotBlank()) {
                                    onSubmitTypedCommand(askBuddyInput)
                                    askBuddyInput = ""
                                }
                            },
                            onMicClick = onMicClick,
                            onSpeechLangChange = onSpeechLangChange
                        )
                        DecisionAndArduinoCard(
                            uiState = uiState,
                            onResendCommand = onResendCommand
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OledPreviewCard(
                            command = uiState.lastCommand,
                            isThinking = uiState.pipelinePhase == PipelinePhase.THINKING,
                            onResend = onResendCommand
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    VoiceControlCard(
                        uiState = uiState,
                        askBuddyInput = askBuddyInput,
                        onAskBuddyInputChange = { askBuddyInput = it },
                        onSubmitTyped = {
                            if (askBuddyInput.isNotBlank()) {
                                onSubmitTypedCommand(askBuddyInput)
                                askBuddyInput = ""
                            }
                        },
                        onMicClick = onMicClick,
                        onSpeechLangChange = onSpeechLangChange
                    )

                    OledPreviewCard(
                        command = uiState.lastCommand,
                        isThinking = uiState.pipelinePhase == PipelinePhase.THINKING,
                        onResend = onResendCommand
                    )

                    DecisionAndArduinoCard(
                        uiState = uiState,
                        onResendCommand = onResendCommand
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StudioHeader(
    uiState: SmartBuddyUiState,
    onToggleSettingsCard: () -> Unit,
    onReplaySplash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "header_pulse")
    val livePulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("studio_hero_header"),
        shape = MaterialTheme.shapes.large,
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(EmeraldContainer.copy(alpha = livePulse))
                        )
                        Text(
                            text = "SMART BUDDY AI",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                    Text(
                        text = "OLED Desk Companion",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "Bengali & English Voice -> Qwen Brain -> Arduino",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                    ) {
                        IconButton(
                            onClick = onReplaySplash,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("replay_splash_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Power,
                                contentDescription = "Replay robot plug-in splash animation",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                    ) {
                        IconButton(
                            onClick = onToggleSettingsCard,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("header_toggle_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Toggle AI mode and Arduino settings bar",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleAiModeBar(
    uiState: SmartBuddyUiState,
    onToggleExpand: () -> Unit,
    onArduinoIpChange: (String) -> Unit,
    onTestArduino: () -> Unit,
    onAiModeChange: (AiMode) -> Unit,
    onOpenRouterKeyChange: (String) -> Unit,
    onLocalModelSelected: (Uri) -> Unit,
    onLoadLocalModel: () -> Unit,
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

    val isLocalMode = uiState.aiMode == AiMode.LOCAL_OFFLINE
    val isReadyForActiveMode = if (isLocalMode) {
        uiState.localModelStatus is LocalModelStatus.Loaded
    } else {
        uiState.openRouterApiKey.isNotBlank() || uiState.hasEnvFallbackKey
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (uiState.isSettingsCardExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "settings_chevron_rotation"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("top_collapsible_ai_bar"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (uiState.isSettingsCardExpanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact Top Bar Header (Click to expand/collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("ai_mode_bar_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isReadyForActiveMode) EmeraldContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = if (isLocalMode) Icons.Rounded.Memory else Icons.Rounded.Cloud,
                        contentDescription = null,
                        tint = if (isReadyForActiveMode) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isLocalMode) {
                            "Mode 2: Offline Local GGUF Model"
                        } else {
                            "Mode 1: OpenRouter Free Cloud Qwen"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("IP: ${uiState.arduinoIp}")
                            append(" • ")
                            if (isLocalMode) {
                                append(
                                    when (val st = uiState.localModelStatus) {
                                        is LocalModelStatus.Loaded -> "GGUF Ready (${st.fileName})"
                                        is LocalModelStatus.CopyingAndLoading -> "Loading ${st.fileName}..."
                                        is LocalModelStatus.SelectedReady -> "Selected: ${st.fileName}"
                                        is LocalModelStatus.Error -> "GGUF Error"
                                        LocalModelStatus.NotSelected -> "Fallback Active (Pick .gguf)"
                                    }
                                )
                            } else {
                                append(
                                    if (isReadyForActiveMode) "API Key Saved"
                                    else "Fallback Active (Add API Key)"
                                )
                            }
                        },
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (uiState.isSettingsCardExpanded) {
                        "Collapse settings bar"
                    } else {
                        "Expand settings bar"
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            // Expanded Configuration Body
            AnimatedVisibility(visible = uiState.isSettingsCardExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mode 1 vs Mode 2 Switch
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isLocalMode) {
                                        "Mode 2: Offline Local GGUF"
                                    } else {
                                        "Mode 1: OpenRouter Cloud Qwen"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isLocalMode) {
                                        "Llamatik llama.cpp (qwen-0.8b.gguf)"
                                    } else {
                                        "gemma-4-26b:free -> gemma-4-31b:free fallback"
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
                                modifier = Modifier.testTag("top_ai_mode_switch")
                            )
                        }
                    }

                    // Mode-specific configuration
                    if (!isLocalMode) {
                        OutlinedTextField(
                            value = uiState.openRouterApiKey,
                            onValueChange = onOpenRouterKeyChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("top_openrouter_key_input"),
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
                                    modifier = Modifier.testTag("top_toggle_key_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (showApiKey) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = if (showApiKey) "Hide key" else "Show key"
                                    )
                                }
                            },
                            supportingText = {
                                Text(
                                    text = if (uiState.openRouterApiKey.isBlank() && uiState.hasEnvFallbackKey) {
                                        "Using default OPENROUTER_API_KEY from Secrets. Saved in SharedPreferences if entered."
                                    } else {
                                        "Saved in SharedPreferences. Fallback keyword engine runs if left blank."
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { modelPickerLauncher.launch(arrayOf("*/*")) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("top_select_gguf_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Select .gguf Model File")
                                }

                                if (uiState.localModelStatus is LocalModelStatus.SelectedReady ||
                                    uiState.localModelStatus is LocalModelStatus.Error
                                ) {
                                    OutlinedButton(
                                        onClick = onLoadLocalModel,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("top_load_gguf_button")
                                    ) {
                                        Text("Init")
                                    }
                                }
                            }

                            when (val status = uiState.localModelStatus) {
                                is LocalModelStatus.CopyingAndLoading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "Copying ${status.fileName} to cacheDir & initializing Llamatik...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                is LocalModelStatus.Loaded -> {
                                    Text(
                                        text = "Loaded in cache: ${status.fileName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldSuccess
                                    )
                                }

                                is LocalModelStatus.SelectedReady -> {
                                    Text(
                                        text = "Selected: ${status.fileName} (tap Init to warm up)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                is LocalModelStatus.Error -> {
                                    Text(
                                        text = status.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrimsonError
                                    )
                                }

                                LocalModelStatus.NotSelected -> {
                                    Text(
                                        text = "Pick qwen-0.8b.gguf to run offline Llamatik inference (keyword fallback active meanwhile).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Arduino IP Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.arduinoIp,
                            onValueChange = onArduinoIpChange,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("top_arduino_ip_input"),
                            label = { Text("Arduino IP") },
                            placeholder = { Text("192.168.68.53") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Router,
                                    contentDescription = null
                                )
                            },
                            singleLine = true
                        )

                        OutlinedButton(
                            onClick = onTestArduino,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("top_test_arduino_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NetworkCheck,
                                contentDescription = "Test Arduino IP",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Ping")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceControlCard(
    uiState: SmartBuddyUiState,
    askBuddyInput: String,
    onAskBuddyInputChange: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onMicClick: () -> Unit,
    onSpeechLangChange: (SpeechLang) -> Unit
) {
    val isBusy = uiState.pipelinePhase == PipelinePhase.THINKING ||
        uiState.pipelinePhase == PipelinePhase.SENDING_ARDUINO

    val infiniteTransition = rememberInfiniteTransition(label = "mic_idle_breathing")
    val idleBreath by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_breath"
    )
    val outerWave by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "outer_wave"
    )

    val normalizedRms = ((uiState.rmsDb.coerceIn(0f, 12f)) / 12f)
    val pulseScale by animateFloatAsState(
        targetValue = if (uiState.isListening) 1.10f + (normalizedRms * 0.25f) else idleBreath,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mic_pulse_scale"
    )
    val buttonColor by animateColorAsState(
        targetValue = if (uiState.isListening) CrimsonError else MaterialTheme.colorScheme.primary,
        animationSpec = tween(250),
        label = "mic_button_color"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("voice_control_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpeechLang.entries.forEach { lang ->
                        val selected = uiState.speechLang == lang
                        FilterChip(
                            selected = selected,
                            onClick = { onSpeechLangChange(lang) },
                            label = {
                                Text(
                                    text = lang.shortLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}")
                        )
                    }
                }
            }

            // Big Animated Multi-Ring Mic Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                // Outer breathing/listening aura ring
                Box(
                    modifier = Modifier
                        .size(126.dp)
                        .scale(if (uiState.isListening) outerWave + normalizedRms * 0.14f else idleBreath)
                        .clip(CircleShape)
                        .background(
                            if (uiState.isListening) {
                                CrimsonError.copy(alpha = 0.10f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            }
                        )
                )

                // Inner RMS pulse ring
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            if (uiState.isListening) {
                                CrimsonError.copy(alpha = 0.18f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            }
                        )
                )

                Surface(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        // Always allow tap while listening so second press can Stop.
                        .clickable(
                            enabled = uiState.isListening || !isBusy,
                            onClick = onMicClick
                        )
                        .testTag("mic_button"),
                    shape = CircleShape,
                    shadowElevation = 8.dp,
                    color = buttonColor
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = if (uiState.isListening) {
                                        listOf(CrimsonError, RoseListeningGlow)
                                    } else {
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBusy && !uiState.isListening) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp)
                            )
                        } else {
                            AnimatedContent(
                                targetState = uiState.isListening,
                                label = "mic_icon_transition"
                            ) { listening ->
                                Icon(
                                    imageVector = if (listening) {
                                        Icons.Rounded.Stop
                                    } else {
                                        Icons.Rounded.Mic
                                    },
                                    contentDescription = if (listening) {
                                        "Stop listening"
                                    } else {
                                        "Tap to speak in Bengali or English"
                                    },
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = uiState.statusDetail,
                style = MaterialTheme.typography.titleSmall,
                color = when (uiState.pipelinePhase) {
                    PipelinePhase.LISTENING -> CrimsonError
                    PipelinePhase.COMPLETED -> EmeraldSuccess
                    PipelinePhase.ERROR -> CrimsonError
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )

            // Live Voice Transcript Surface
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_transcript_box"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (uiState.isListening) {
                            CrimsonError
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LIVE VOICE TRANSCRIPT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.liveTranscript.ifBlank {
                                "Speak in বাংলা or English, e.g. \"Draw a cute cat\" or \"আমি খুব অবাক হয়েছি\""
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (uiState.liveTranscript.isBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }

            // Always-visible "Ask Buddy Anything" Prompt Box
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = askBuddyInput,
                    onValueChange = onAskBuddyInputChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ask_buddy_anything_input"),
                    label = { Text("Ask Buddy Anything") },
                    placeholder = { Text("e.g. Draw a cat, Sleepy, বা হ্যালো") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSubmitTyped() })
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (askBuddyInput.isNotBlank() && !isBusy) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    IconButton(
                        onClick = onSubmitTyped,
                        enabled = askBuddyInput.isNotBlank() && !isBusy,
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("send_ask_buddy_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Ask Buddy Anything",
                            tint = if (askBuddyInput.isNotBlank() && !isBusy) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DecisionAndArduinoCard(
    uiState: SmartBuddyUiState,
    onResendCommand: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("qwen_decision_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Qwen Decision & Arduino Sync",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Brain: ${uiState.brainSourceLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val commandBadge = when (uiState.lastCommand) {
                    is RobotCommand.Mood -> "MOOD: ${uiState.lastCommand.mood.apiValue.uppercase()}"
                    is RobotCommand.Draw -> "DRAW: 16×16"
                    is RobotCommand.Text -> "TEXT"
                    null -> "WAITING"
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = commandBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Qwen JSON Preview Box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "QWEN JSON OUTPUT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = uiState.lastCommand?.rawJson
                            ?: uiState.lastRawModelOutput.ifBlank {
                                "{\"status\":\"awaiting_voice_or_text\"}"
                            },
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Arduino HTTP GET Execution Status
            when (val status = uiState.dispatchStatus) {
                is DispatchStatus.Idle -> {
                    Text(
                        text = "Target: http://${uiState.arduinoIp}/(mood|draw|text)",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is DispatchStatus.Sending -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "GET ${status.url}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                is DispatchStatus.Success -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = EmeraldContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Sent to Arduino",
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dispatched (HTTP ${status.httpCode} • ${status.responseBody})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldSuccess
                                )
                                Text(
                                    text = status.url,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                is DispatchStatus.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = AmberContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Arduino connection error",
                                tint = AmberWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberWarning
                                )
                                Text(
                                    text = status.url,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberWarning,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (uiState.lastCommand != null) {
                                Text(
                                    text = "Retry",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clickable(onClick = onResendCommand)
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("retry_arduino_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBannerCard(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("error_banner"),
        shape = MaterialTheme.shapes.medium,
        color = CrimsonContainer,
        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = CrimsonError,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = CrimsonError,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_error_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss error",
                    tint = CrimsonError
                )
            }
        }
    }
}

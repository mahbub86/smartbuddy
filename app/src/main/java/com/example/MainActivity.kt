package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AnimatedSplashOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.DaylightBackground
import com.example.ui.theme.DaylightBackgroundAccent
import com.example.ui.theme.SmartBuddyTheme
import com.example.viewmodel.SmartBuddyViewModel

private enum class BuddyTab(val label: String) {
    STUDIO("Buddy"),
    SETTINGS("Settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartBuddyTheme {
                SmartBuddyApp()
            }
        }
    }
}

@Composable
fun SmartBuddyApp(
    viewModel: SmartBuddyViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(BuddyTab.STUDIO) }
    var showSplash by androidx.compose.runtime.remember { mutableStateOf(true) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onMicClicked()
        } else {
            viewModel.onMicrophonePermissionDenied()
        }
    }

    val handleMicTap = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.onMicClicked()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    if (currentTab == BuddyTab.SETTINGS && !showSplash) {
        BackHandler {
            currentTab = BuddyTab.STUDIO
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Animated Daylight Aurora Background Mesh
        AnimatedDaylightBackdrop(modifier = Modifier.fillMaxSize())

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        ) {
                            BuddyTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = when (tab) {
                                                BuddyTab.STUDIO -> if (selected) Icons.Rounded.SmartToy else Icons.Outlined.SmartToy
                                                BuddyTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                                            },
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CobaltPrimary,
                                        selectedTextColor = CobaltPrimary,
                                        indicatorColor = CobaltContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        ) {
                            BuddyTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = when (tab) {
                                                BuddyTab.STUDIO -> if (selected) Icons.Rounded.SmartToy else Icons.Outlined.SmartToy
                                                BuddyTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                                            },
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CobaltPrimary,
                                        selectedTextColor = CobaltPrimary,
                                        indicatorColor = CobaltContainer
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        Crossfade(
                            targetState = currentTab,
                            animationSpec = tween(260),
                            label = "tab_crossfade"
                        ) { tab ->
                            when (tab) {
                                BuddyTab.STUDIO -> StudioScreen(
                                    uiState = uiState,
                                    onMicClick = handleMicTap,
                                    onSpeechLangChange = viewModel::setSpeechLanguage,
                                    onSubmitTypedCommand = viewModel::submitTypedCommand,
                                    onResendCommand = viewModel::resendLastCommand,
                                    onToggleSettingsCard = viewModel::toggleSettingsCard,
                                    onArduinoIpChange = viewModel::updateArduinoIp,
                                    onTestArduino = viewModel::testArduinoConnection,
                                    onAiModeChange = viewModel::setAiMode,
                                    onOpenRouterKeyChange = viewModel::updateOpenRouterApiKey,
                                    onLocalModelSelected = viewModel::onLocalModelSelected,
                                    onLoadLocalModel = viewModel::loadSelectedLocalModel,
                                    onReplaySplash = { showSplash = true },
                                    onDismissError = viewModel::clearErrorBanner
                                )

                                BuddyTab.SETTINGS -> SettingsScreen(
                                    uiState = uiState,
                                    onArduinoIpChange = viewModel::updateArduinoIp,
                                    onTestArduino = viewModel::testArduinoConnection,
                                    onAiModeChange = viewModel::setAiMode,
                                    onOpenRouterKeyChange = viewModel::updateOpenRouterApiKey,
                                    onLocalModelSelected = viewModel::onLocalModelSelected,
                                    onLoadLocalModel = viewModel::loadSelectedLocalModel,
                                    onUnloadLocalModel = viewModel::unloadLocalModel
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Robot + Plug-in Cable Launch Splash
        AnimatedSplashOverlay(
            visible = showSplash,
            onFinished = { showSplash = false }
        )
    }
}

@Composable
private fun AnimatedDaylightBackdrop(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "daylight_aurora")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift"
    )

    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(DaylightBackground, DaylightBackgroundAccent, DaylightBackground)
            )
        )

        val orb1Center = Offset(
            x = size.width * (0.15f + 0.18f * drift),
            y = size.height * (0.12f + 0.08f * drift)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CobaltContainer.copy(alpha = 0.7f), Color.Transparent),
                center = orb1Center,
                radius = size.maxDimension * 0.45f
            ),
            radius = size.maxDimension * 0.45f,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = size.width * (0.88f - 0.16f * drift),
            y = size.height * (0.62f - 0.12f * drift)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CyanContainer.copy(alpha = 0.65f), Color.Transparent),
                center = orb2Center,
                radius = size.maxDimension * 0.42f
            ),
            radius = size.maxDimension * 0.42f,
            center = orb2Center
        )

        val orb3Center = Offset(
            x = size.width * (0.35f + 0.15f * drift),
            y = size.height * (0.90f - 0.06f * drift)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CobaltPrimary.copy(alpha = 0.08f), CyanSecondary.copy(alpha = 0.05f), Color.Transparent),
                center = orb3Center,
                radius = size.maxDimension * 0.36f
            ),
            radius = size.maxDimension * 0.36f,
            center = orb3Center
        )
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.DrivingEngine
import com.example.engine.DrivingSurfaceView
import com.example.model.CameraMode
import com.example.model.ControlMode
import com.example.model.EffectiveCarStats
import com.example.model.GameMode
import com.example.model.HudState
import com.example.model.TrackSpec
import com.example.ui.RaceSummary
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RacingCoral
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.ceil

@Composable
fun RaceScreen(
    sessionKey: Int,
    carStats: EffectiveCarStats,
    track: TrackSpec,
    mode: GameMode,
    controlMode: ControlMode,
    initialCameraMode: CameraMode,
    raceSummary: RaceSummary?,
    onRaceFinished: (score: Int, distanceMeters: Int, coinsCollected: Int, nearMisses: Int, reason: String) -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hudFlow = remember(sessionKey) { MutableStateFlow(HudState()) }
    val hud by hudFlow.collectAsStateWithLifecycle()

    val engine = remember(sessionKey) {
        DrivingEngine(
            carStats = carStats,
            track = track,
            mode = mode,
            initialCameraMode = initialCameraMode,
        )
    }

    var leftPressed by remember(sessionKey) { mutableStateOf(false) }
    var rightPressed by remember(sessionKey) { mutableStateOf(false) }
    var brakePressed by remember(sessionKey) { mutableStateOf(false) }
    var nitroPressed by remember(sessionKey) { mutableStateOf(false) }
    var paused by remember(sessionKey) { mutableStateOf(false) }
    var cameraMode by remember(sessionKey) { mutableStateOf(initialCameraMode) }

    // Sync button inputs to engine when using Touch controls
    LaunchedEffect(leftPressed, rightPressed, controlMode, sessionKey) {
        if (controlMode == ControlMode.TOUCH) {
            engine.steerInput = when {
                leftPressed && !rightPressed -> -1f
                rightPressed && !leftPressed -> 1f
                else -> 0f
            }
        }
    }
    LaunchedEffect(brakePressed, sessionKey) { engine.brakeInput = brakePressed }
    LaunchedEffect(nitroPressed, sessionKey) { engine.nitroInput = nitroPressed }
    LaunchedEffect(paused, sessionKey) { engine.isPaused = paused }

    // Trigger haptic & finish callback when race ends
    LaunchedEffect(hud.isGameOver, sessionKey) {
        if (hud.isGameOver) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onRaceFinished(
                hud.score,
                hud.distanceMeters,
                hud.coinsCollected,
                hud.nearMissCount,
                hud.finishReason,
            )
        }
    }

    // Subtle haptic feedback on shield hit
    var prevShields by remember(sessionKey) { mutableStateOf(3) }
    LaunchedEffect(hud.shieldCount) {
        if (hud.shieldCount < prevShields && !hud.isGameOver) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        prevShields = hud.shieldCount
    }

    BackHandler {
        if (hud.isGameOver) {
            onExitToMenu()
        } else {
            paused = !paused
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 3D OpenGL Viewport
        DrivingSurfaceView(
            engine = engine,
            carSpec = carStats.spec,
            track = track,
            controlMode = controlMode,
            onHudUpdate = { hudFlow.value = it },
            modifier = Modifier.fillMaxSize(),
        )

        // Top Motorsport Telemetry HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left: Speed + Shields + Mode Distance/Timer
            Surface(
                color = ObsidianBg.copy(alpha = 0.74f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CarbonOutline),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${hud.speedKmh}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (hud.isNitroActive) ElectricCyan else Color.White,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.label_speed_unit),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Shields",
                            tint = if (hud.shieldCount == 1) RacingCoral else ElectricCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        repeat(hud.maxShields) { idx ->
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (idx < hud.shieldCount) {
                                            if (hud.shieldCount == 1) RacingCoral else ElectricCyan
                                        } else {
                                            CarbonOutline
                                        },
                                    ),
                            )
                        }
                    }
                    Text(
                        text = if (mode == GameMode.TIME_TRIAL) {
                            "TIME ${ceil(hud.timeRemainingSec).toInt()}s • ${hud.distanceMeters}m"
                        } else {
                            "DIST ${hud.distanceMeters}m"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mode == GameMode.TIME_TRIAL && hud.timeRemainingSec <= 12f) RacingCoral else TextSecondary,
                    )
                }
            }

            // Right: Score + Coins + Camera + Pause
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.74f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CarbonOutline),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = "${hud.score}",
                            style = MaterialTheme.typography.titleLarge,
                            color = ElectricCyan,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (hud.comboMultiplier > 1) {
                                Text(
                                    text = "x${hud.comboMultiplier}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RacingCoral,
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = "Coins",
                                tint = ChampionshipGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${hud.coinsCollected}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampionshipGold,
                            )
                        }
                    }
                }

                Surface(
                    color = ObsidianBg.copy(alpha = 0.78f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CarbonOutline),
                ) {
                    IconButton(
                        onClick = {
                            val next = CameraMode.entries[(cameraMode.ordinal + 1) % CameraMode.entries.size]
                            cameraMode = next
                            engine.cameraMode = next
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("switch_camera_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = stringResource(R.string.label_camera),
                            tint = Color.White,
                        )
                    }
                }

                Surface(
                    color = ObsidianBg.copy(alpha = 0.78f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CarbonOutline),
                ) {
                    IconButton(
                        onClick = { paused = !paused },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pause_race_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.action_pause),
                            tint = Color.White,
                        )
                    }
                }
            }
        }

        // Center Event Banner (Near Miss / Nitro Surge / Checkpoint)
        AnimatedVisibility(
            visible = hud.eventBanner != null && !hud.isPaused && !hud.isGameOver,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 104.dp),
        ) {
            Surface(
                color = ObsidianBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.5.dp, ChampionshipGold),
            ) {
                Text(
                    text = hud.eventBanner.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = ChampionshipGold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
        }

        // Bottom Driving Controls + Nitro Bar
        if (!paused && !hud.isGameOver) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Nitro Charge Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, CarbonOutline),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = stringResource(R.string.label_nitro),
                                tint = if (hud.isNitroActive) ElectricCyan else ChampionshipGold,
                                modifier = Modifier.size(16.dp),
                            )
                            LinearProgressIndicator(
                                progress = { hud.nitroCharge },
                                modifier = Modifier
                                    .width(140.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (hud.isNitroActive) ElectricCyan else EmeraldBoost,
                                trackColor = CarbonOutline,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    if (controlMode == ControlMode.TOUCH) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            HoldControlPad(
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                label = null,
                                contentDescription = stringResource(R.string.label_steer_left),
                                accent = ElectricCyan,
                                active = leftPressed,
                                tag = "steer_left_pad",
                                onPressedChange = { leftPressed = it },
                                modifier = Modifier.size(72.dp),
                            )
                            HoldControlPad(
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                label = null,
                                contentDescription = stringResource(R.string.label_steer_right),
                                accent = ElectricCyan,
                                active = rightPressed,
                                tag = "steer_right_pad",
                                onPressedChange = { rightPressed = it },
                                modifier = Modifier.size(72.dp),
                            )
                        }
                    } else {
                        Surface(
                            color = ObsidianBg.copy(alpha = 0.70f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CarbonOutline),
                        ) {
                            Text(
                                text = "TILT DEVICE TO STEER",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HoldControlPad(
                            icon = Icons.Filled.StopCircle,
                            label = stringResource(R.string.label_brake),
                            contentDescription = stringResource(R.string.label_brake),
                            accent = RacingCoral,
                            active = brakePressed,
                            tag = "brake_pad",
                            onPressedChange = { brakePressed = it },
                            modifier = Modifier.size(72.dp),
                        )
                        HoldControlPad(
                            icon = Icons.Filled.Bolt,
                            label = stringResource(R.string.label_nitro),
                            contentDescription = stringResource(R.string.label_nitro),
                            accent = ChampionshipGold,
                            active = nitroPressed,
                            tag = "nitro_pad",
                            onPressedChange = { nitroPressed = it },
                            modifier = Modifier.size(72.dp),
                        )
                    }
                }
            }
        }

        // Pause Overlay
        if (paused && !hud.isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.76f)),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_paused),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "${track.name} • ${carStats.spec.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = { paused = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("resume_race_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = ObsidianBg,
                            ),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pause_restart_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_restart), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onExitToMenu,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pause_exit_button"),
                            border = BorderStroke(1.dp, RacingCoral.copy(alpha = 0.65f)),
                        ) {
                            Text(
                                text = stringResource(R.string.action_exit_race),
                                color = RacingCoral,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }

        // Game Over / Summary Overlay
        if (hud.isGameOver) {
            val summary = raceSummary
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 440.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.5.dp, ChampionshipGold.copy(alpha = 0.7f)),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_race_finished),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = summary?.finishReason ?: hud.finishReason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        if (summary?.isNewRecord == true) {
                            Surface(
                                color = ChampionshipGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, ChampionshipGold),
                            ) {
                                Text(
                                    text = stringResource(R.string.label_new_record),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampionshipGold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }

                        SummaryMetricRow(stringResource(R.string.label_score), "${summary?.score ?: hud.score}", ElectricCyan)
                        SummaryMetricRow(stringResource(R.string.label_distance), "${summary?.distanceMeters ?: hud.distanceMeters} m", Color.White)
                        SummaryMetricRow(stringResource(R.string.label_near_misses), "${summary?.nearMisses ?: hud.nearMissCount}", RacingCoral)
                        SummaryMetricRow(stringResource(R.string.label_coins_earned), "+${summary?.coinsEarned ?: hud.coinsCollected}", ChampionshipGold)

                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("race_again_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = ObsidianBg,
                            ),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_restart),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        OutlinedButton(
                            onClick = onExitToMenu,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("summary_exit_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_exit_race),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldControlPad(
    icon: ImageVector,
    label: String?,
    contentDescription: String,
    accent: Color,
    active: Boolean,
    tag: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (active) accent.copy(alpha = 0.36f) else ObsidianBg.copy(alpha = 0.72f),
            )
            .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) accent else CarbonOutline,
                shape = RoundedCornerShape(20.dp),
            )
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressedChange(true)
                    waitForUpOrCancellation()
                    onPressedChange(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) Color.White else accent,
                modifier = Modifier.size(if (label == null) 38.dp else 28.dp),
            )
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) Color.White else accent,
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = valueColor)
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EffectiveCarStats
import com.example.ui.AppScreen
import com.example.ui.MainUiState
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceElevated
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextSecondary

@Composable
fun GarageScreen(
    uiState: MainUiState,
    onSelectCar: (String) -> Unit,
    onUnlockCar: (String) -> Unit,
    onUpgradeStat: (String, String) -> Unit,
    onClearFeedback: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
) {
    BackHandler { onNavigate(AppScreen.HOME) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearFeedback()
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            ApexBottomNav(
                currentScreen = AppScreen.GARAGE,
                onNavigate = onNavigate,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.label_garage_title),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = "Coins",
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "${uiState.profile.coins}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampionshipGold,
                                )
                            }
                        }
                    }
                }

                items(uiState.cars, key = { it.spec.id }) { car ->
                    val isSelected = uiState.selectedCar?.spec?.id == car.spec.id
                    CarGarageCard(
                        car = car,
                        isSelected = isSelected,
                        coins = uiState.profile.coins,
                        onSelect = { onSelectCar(car.spec.id) },
                        onUnlock = { onUnlockCar(car.spec.id) },
                        onUpgrade = { stat -> onUpgradeStat(car.spec.id, stat) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CarGarageCard(
    car: EffectiveCarStats,
    isSelected: Boolean,
    coins: Int,
    onSelect: () -> Unit,
    onUnlock: () -> Unit,
    onUpgrade: (String) -> Unit,
) {
    val paintColor = Color(car.spec.primaryRgb[0], car.spec.primaryRgb[1], car.spec.primaryRgb[2])

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("garage_car_${car.spec.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) CarbonSurfaceElevated else CarbonSurface,
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) paintColor else CarbonOutline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(paintColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsCar,
                            contentDescription = car.spec.name,
                            tint = paintColor,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column {
                        Text(
                            text = car.spec.name,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = car.spec.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // Stats & Upgrade rows
            StatUpgradeRow(
                label = "Top Speed (${car.topSpeedKmh} KM/H)",
                level = car.speedLevel,
                progress = ((car.topSpeedKmh - 200f) / 180f).coerceIn(0.2f, 1f),
                color = ElectricCyan,
                icon = Icons.Filled.Speed,
                unlocked = car.unlocked,
                cost = car.speedUpgradeCost(),
                canAfford = coins >= car.speedUpgradeCost(),
                tag = "upgrade_speed_${car.spec.id}",
                onUpgrade = { onUpgrade("speed") },
            )
            StatUpgradeRow(
                label = "Handling & Grip",
                level = car.handlingLevel,
                progress = ((car.handling - 0.8f) / 1.1f).coerceIn(0.2f, 1f),
                color = paintColor,
                icon = Icons.Filled.Tune,
                unlocked = car.unlocked,
                cost = car.handlingUpgradeCost(),
                canAfford = coins >= car.handlingUpgradeCost(),
                tag = "upgrade_handling_${car.spec.id}",
                onUpgrade = { onUpgrade("handling") },
            )
            StatUpgradeRow(
                label = "Nitro Capacity (${"%.1f".format(car.nitroDurationSec)}s)",
                level = car.nitroLevel,
                progress = (car.nitroDurationSec / 7.5f).coerceIn(0.2f, 1f),
                color = ChampionshipGold,
                icon = Icons.Filled.Bolt,
                unlocked = car.unlocked,
                cost = car.nitroUpgradeCost(),
                canAfford = coins >= car.nitroUpgradeCost(),
                tag = "upgrade_nitro_${car.spec.id}",
                onUpgrade = { onUpgrade("nitro") },
            )

            // Select or Unlock button
            if (car.unlocked) {
                Button(
                    onClick = onSelect,
                    enabled = !isSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("select_car_${car.spec.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) CarbonOutline else ElectricCyan,
                        contentColor = ObsidianBg,
                        disabledContainerColor = CarbonOutline,
                        disabledContentColor = ElectricCyan,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSelected) stringResource(R.string.action_selected) else stringResource(R.string.action_select_car),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Button(
                    onClick = onUnlock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_car_${car.spec.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (coins >= car.spec.unlockCost) ChampionshipGold else CarbonOutline,
                        contentColor = ObsidianBg,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.action_unlock_car)} • ${car.spec.unlockCost} COINS",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatUpgradeRow(
    label: String,
    level: Int,
    progress: Float,
    color: Color,
    icon: ImageVector,
    unlocked: Boolean,
    cost: Int,
    canAfford: Boolean,
    tag: String,
    onUpgrade: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = label, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "LVL $level/5",
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = color,
                trackColor = ObsidianBg,
            )
        }
        if (unlocked) {
            OutlinedButton(
                onClick = onUpgrade,
                enabled = level < 5,
                modifier = Modifier
                    .height(48.dp)
                    .testTag(tag),
                border = BorderStroke(
                    1.dp,
                    if (level < 5 && canAfford) ChampionshipGold else CarbonOutline,
                ),
                contentPadding = PaddingValues(horizontal = 10.dp),
            ) {
                Text(
                    text = if (level >= 5) "MAX" else "$cost",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (level >= 5) TextSecondary else ChampionshipGold,
                )
            }
        }
    }
}

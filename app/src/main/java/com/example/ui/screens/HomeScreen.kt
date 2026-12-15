package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameMode
import com.example.model.TrackCatalog
import com.example.model.TrackSpec
import com.example.ui.AppScreen
import com.example.ui.MainUiState
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceElevated
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RacingCoral
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectTrack: (String) -> Unit,
    onStartRace: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
) {
    Scaffold(
        containerColor = ObsidianBg,
        bottomBar = {
            ApexBottomNav(
                currentScreen = AppScreen.HOME,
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    HeroBannerCard(
                        coins = uiState.profile.coins,
                        bestScore = maxOf(
                            uiState.profile.highScoreEndless,
                            uiState.profile.highScoreTimeTrial,
                        ),
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.label_select_mode),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ModeChipCard(
                                title = stringResource(R.string.mode_endless),
                                subtitle = "Survive traffic & build combos",
                                icon = Icons.Filled.Speed,
                                selected = uiState.selectedMode == GameMode.ENDLESS,
                                tag = "mode_endless_card",
                                onClick = { onSelectMode(GameMode.ENDLESS) },
                                modifier = Modifier.weight(1f),
                            )
                            ModeChipCard(
                                title = stringResource(R.string.mode_time_trial),
                                subtitle = "90s sprint + checkpoint bonus",
                                icon = Icons.Filled.Timer,
                                selected = uiState.selectedMode == GameMode.TIME_TRIAL,
                                tag = "mode_time_trial_card",
                                onClick = { onSelectMode(GameMode.TIME_TRIAL) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.label_select_track),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(TrackCatalog.all, key = { it.id }) { track ->
                                TrackCard(
                                    track = track,
                                    selected = track.id == uiState.selectedTrack.id,
                                    onClick = { onSelectTrack(track.id) },
                                )
                            }
                        }
                    }
                }

                item {
                    val car = uiState.selectedCar
                    if (car != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.label_active_ride),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                            )
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("active_car_card")
                                    .clickable { onNavigate(AppScreen.GARAGE) },
                                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                                border = BorderStroke(1.dp, CarbonOutline),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Color(
                                                        car.spec.primaryRgb[0],
                                                        car.spec.primaryRgb[1],
                                                        car.spec.primaryRgb[2],
                                                    ).copy(alpha = 0.22f),
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DirectionsCar,
                                                contentDescription = car.spec.name,
                                                tint = Color(
                                                    car.spec.primaryRgb[0],
                                                    car.spec.primaryRgb[1],
                                                    car.spec.primaryRgb[2],
                                                ),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = car.spec.name,
                                                style = MaterialTheme.typography.titleLarge,
                                            )
                                            Text(
                                                text = "Top ${car.topSpeedKmh} KM/H • Nitro ${"%.1f".format(car.nitroDurationSec)}s",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "TUNE >",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricCyan,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = onStartRace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("race_now_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianBg,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_race_now),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    coins: Int,
    bestScore: Int,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(210.dp),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, CarbonOutline),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_garage_1797351459746),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.25f),
                                ObsidianBg.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Best score",
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "BEST $bestScore",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                        )
                    }
                }

                Surface(
                    color = ObsidianBg.copy(alpha = 0.78f),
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
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "$coins",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampionshipGold,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricCyan,
                )
            }
        }
    }
}

@Composable
private fun ModeChipCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .testTag(tag)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) CarbonSurfaceElevated else CarbonSurface,
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ElectricCyan else CarbonOutline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) ElectricCyan else TextSecondary,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackCard(
    track: TrackSpec,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val horizonColor = Color(track.skyHorizonRgb[0], track.skyHorizonRgb[1], track.skyHorizonRgb[2])
    val topColor = Color(track.skyTopRgb[0], track.skyTopRgb[1], track.skyTopRgb[2])
    val accentColor = Color(track.stripeRgb[0], track.stripeRgb[1], track.stripeRgb[2])

    Card(
        modifier = Modifier
            .width(230.dp)
            .testTag("track_card_${track.id}")
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else CarbonOutline,
        ),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Brush.verticalGradient(listOf(topColor, horizonColor)))
                    .padding(12.dp),
            ) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Text(
                        text = track.difficulty.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = track.name,
                    tint = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = track.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ApexBottomNav(
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit,
) {
    NavigationBar(
        containerColor = CarbonSurface,
        modifier = Modifier.navigationBarsPadding(),
    ) {
        val items = listOf(
            Triple(AppScreen.HOME, R.string.nav_race, Icons.Filled.Flag),
            Triple(AppScreen.GARAGE, R.string.nav_garage, Icons.Filled.DirectionsCar),
            Triple(AppScreen.RECORDS, R.string.nav_records, Icons.Filled.EmojiEvents),
            Triple(AppScreen.SETTINGS, R.string.nav_settings, Icons.Filled.Settings),
        )
        items.forEach { (screen, labelRes, icon) ->
            val selected = currentScreen == screen
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(screen) },
                modifier = Modifier.testTag("nav_${screen.name.lowercase()}"),
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(labelRes),
                    )
                },
                label = {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ElectricCyan,
                    selectedTextColor = ElectricCyan,
                    indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                ),
            )
        }
    }
}

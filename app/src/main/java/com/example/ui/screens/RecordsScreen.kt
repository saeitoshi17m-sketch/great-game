package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RaceRecordEntity
import com.example.model.CarCatalog
import com.example.model.GameMode
import com.example.model.TrackCatalog
import com.example.ui.AppScreen
import com.example.ui.MainUiState
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RacingCoral
import com.example.ui.theme.TextSecondary

@Composable
fun RecordsScreen(
    uiState: MainUiState,
    onNavigate: (AppScreen) -> Unit,
) {
    BackHandler { onNavigate(AppScreen.HOME) }

    Scaffold(
        containerColor = ObsidianBg,
        bottomBar = {
            ApexBottomNav(
                currentScreen = AppScreen.RECORDS,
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.label_records_title),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.statusBarsPadding(),
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatBadgeCard(
                            title = "Endless Best",
                            value = "${uiState.profile.highScoreEndless}",
                            icon = Icons.Filled.EmojiEvents,
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f),
                        )
                        StatBadgeCard(
                            title = "Time Trial Best",
                            value = "${uiState.profile.highScoreTimeTrial}",
                            icon = Icons.Filled.Speed,
                            accent = RacingCoral,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatBadgeCard(
                            title = "Best Distance",
                            value = "${uiState.profile.bestDistanceMeters} m",
                            icon = Icons.Filled.Flag,
                            accent = EmeraldBoost,
                            modifier = Modifier.weight(1f),
                        )
                        StatBadgeCard(
                            title = "Total Races",
                            value = "${uiState.profile.totalRaces}",
                            icon = Icons.Filled.DirectionsCar,
                            accent = ChampionshipGold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    Text(
                        text = "RECENT RUNS",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                if (uiState.recentRecords.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                            border = BorderStroke(1.dp, CarbonOutline),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = stringResource(R.string.empty_records_title),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = stringResource(R.string.empty_records_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(uiState.recentRecords, key = { it.id }) { record ->
                        RaceRecordRow(record)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadgeCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, CarbonOutline),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun RaceRecordRow(record: RaceRecordEntity) {
    val trackName = TrackCatalog.byId(record.trackId).name
    val carName = CarCatalog.byId(record.carId).name
    val modeLabel = if (record.mode == GameMode.TIME_TRIAL.name) "Time Trial" else "Endless"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, CarbonOutline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "$trackName • $modeLabel",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "$carName • ${record.distanceMeters}m • ${record.nearMisses} near misses",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${record.score}",
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricCyan,
                )
                Text(
                    text = "+${record.coinsEarned} coins",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampionshipGold,
                )
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RaceScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ApexDriftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ApexDriftTheme {
                val viewModel: GameViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                when (uiState.screen) {
                    AppScreen.HOME -> HomeScreen(
                        uiState = uiState,
                        onSelectMode = viewModel::selectMode,
                        onSelectTrack = viewModel::selectTrack,
                        onStartRace = viewModel::startRace,
                        onNavigate = viewModel::navigateTo,
                    )

                    AppScreen.GARAGE -> GarageScreen(
                        uiState = uiState,
                        onSelectCar = viewModel::selectCar,
                        onUnlockCar = viewModel::unlockCar,
                        onUpgradeStat = viewModel::upgradeCarStat,
                        onClearFeedback = viewModel::clearFeedback,
                        onNavigate = viewModel::navigateTo,
                    )

                    AppScreen.RECORDS -> RecordsScreen(
                        uiState = uiState,
                        onNavigate = viewModel::navigateTo,
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        uiState = uiState,
                        onSetControlMode = viewModel::setControlMode,
                        onSetCameraMode = viewModel::setCameraMode,
                        onResetProgress = viewModel::resetProgress,
                        onClearFeedback = viewModel::clearFeedback,
                        onNavigate = viewModel::navigateTo,
                    )

                    AppScreen.RACING -> {
                        val car = uiState.selectedCar
                        if (car != null) {
                            RaceScreen(
                                sessionKey = uiState.raceSessionKey,
                                carStats = car,
                                track = uiState.selectedTrack,
                                mode = uiState.selectedMode,
                                controlMode = uiState.controlMode,
                                initialCameraMode = uiState.cameraMode,
                                raceSummary = uiState.lastRaceSummary,
                                onRaceFinished = viewModel::onRaceFinished,
                                onRestart = viewModel::restartRace,
                                onExitToMenu = viewModel::exitRaceToMenu,
                            )
                        }
                    }
                }
            }
        }
    }
}

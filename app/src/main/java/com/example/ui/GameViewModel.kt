package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.GameRepository
import com.example.data.PlayerProfileEntity
import com.example.data.RaceRecordEntity
import com.example.model.CameraMode
import com.example.model.ControlMode
import com.example.model.EffectiveCarStats
import com.example.model.GameMode
import com.example.model.TrackCatalog
import com.example.model.TrackSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    HOME,
    GARAGE,
    RECORDS,
    SETTINGS,
    RACING,
}

data class RaceSummary(
    val score: Int,
    val distanceMeters: Int,
    val coinsEarned: Int,
    val nearMisses: Int,
    val isNewRecord: Boolean,
    val finishReason: String,
)

data class MainUiState(
    val screen: AppScreen = AppScreen.HOME,
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val cars: List<EffectiveCarStats> = emptyList(),
    val selectedCar: EffectiveCarStats? = null,
    val selectedTrack: TrackSpec = TrackCatalog.all.first(),
    val selectedMode: GameMode = GameMode.ENDLESS,
    val controlMode: ControlMode = ControlMode.TOUCH,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val recentRecords: List<RaceRecordEntity> = emptyList(),
    val lastRaceSummary: RaceSummary? = null,
    val raceSessionKey: Int = 0,
    val feedbackMessage: String? = null,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(AppDatabase.getInstance(application).gameDao())

    private val currentScreen = MutableStateFlow(AppScreen.HOME)
    private val lastRaceSummary = MutableStateFlow<RaceSummary?>(null)
    private val raceSessionKey = MutableStateFlow(0)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        repository.profile,
        repository.carsWithStats,
        repository.selectedCarStats,
        repository.recentRecords,
    ) { profile, cars, selectedCar, records ->
        Triple(profile, cars to selectedCar, records)
    }

    val uiState: StateFlow<MainUiState> = combine(
        baseDataFlow,
        currentScreen,
        lastRaceSummary,
        raceSessionKey,
        feedbackMessage,
    ) { (profile, carPair, records), screen, summary, sessionKey, feedback ->
        val mode = GameMode.entries.firstOrNull { it.name == profile.selectedMode } ?: GameMode.ENDLESS
        val control = ControlMode.entries.firstOrNull { it.name == profile.controlMode } ?: ControlMode.TOUCH
        val camera = CameraMode.entries.firstOrNull { it.name == profile.cameraMode } ?: CameraMode.CHASE
        MainUiState(
            screen = screen,
            profile = profile,
            cars = carPair.first,
            selectedCar = carPair.second,
            selectedTrack = TrackCatalog.byId(profile.selectedTrackId),
            selectedMode = mode,
            controlMode = control,
            cameraMode = camera,
            recentRecords = records,
            lastRaceSummary = summary,
            raceSessionKey = sessionKey,
            feedbackMessage = feedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun navigateTo(screen: AppScreen) {
        currentScreen.value = screen
    }

    fun startRace() {
        lastRaceSummary.value = null
        raceSessionKey.value += 1
        currentScreen.value = AppScreen.RACING
    }

    fun restartRace() {
        lastRaceSummary.value = null
        raceSessionKey.value += 1
    }

    fun exitRaceToMenu() {
        lastRaceSummary.value = null
        currentScreen.value = AppScreen.HOME
    }

    fun selectTrack(trackId: String) {
        viewModelScope.launch { repository.selectTrack(trackId) }
    }

    fun selectMode(mode: GameMode) {
        viewModelScope.launch { repository.selectMode(mode) }
    }

    fun setControlMode(mode: ControlMode) {
        viewModelScope.launch { repository.setControlMode(mode) }
    }

    fun setCameraMode(mode: CameraMode) {
        viewModelScope.launch { repository.setCameraMode(mode) }
    }

    fun selectCar(carId: String) {
        viewModelScope.launch { repository.selectCar(carId) }
    }

    fun unlockCar(carId: String) {
        viewModelScope.launch {
            val ok = repository.unlockCar(carId)
            feedbackMessage.value = if (ok) "Car unlocked and equipped!" else "Not enough coins yet — hit the track!"
        }
    }

    fun upgradeCarStat(carId: String, stat: String) {
        viewModelScope.launch {
            val ok = repository.upgradeCarStat(carId, stat)
            feedbackMessage.value = if (ok) "Upgrade installed!" else "Need more coins or max level reached."
        }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    fun onRaceFinished(
        score: Int,
        distanceMeters: Int,
        coinsCollected: Int,
        nearMisses: Int,
        finishReason: String,
    ) {
        val state = uiState.value
        val carId = state.selectedCar?.spec?.id ?: "vortex_gt"
        viewModelScope.launch {
            val isNewRecord = repository.recordRaceFinish(
                mode = state.selectedMode,
                trackId = state.selectedTrack.id,
                carId = carId,
                score = score,
                distanceMeters = distanceMeters,
                coinsCollected = coinsCollected,
                nearMisses = nearMisses,
            )
            val bonusCoins = (distanceMeters / 120).coerceAtLeast(5)
            lastRaceSummary.value = RaceSummary(
                score = score,
                distanceMeters = distanceMeters,
                coinsEarned = coinsCollected + bonusCoins,
                nearMisses = nearMisses,
                isNewRecord = isNewRecord,
                finishReason = finishReason,
            )
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetAllProgress()
            feedbackMessage.value = "Career progress reset."
        }
    }
}

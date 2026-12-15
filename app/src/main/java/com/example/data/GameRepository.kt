package com.example.data

import com.example.model.CameraMode
import com.example.model.CarCatalog
import com.example.model.ControlMode
import com.example.model.EffectiveCarStats
import com.example.model.GameMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class GameRepository(private val dao: GameDao) {

    val profile: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }

    val carsWithStats: Flow<List<EffectiveCarStats>> = dao.observeCarUpgrades().map { saved ->
        val byId = saved.associateBy { it.carId }
        CarCatalog.all.map { spec ->
            val upgrade = byId[spec.id]
            EffectiveCarStats(
                spec = spec,
                unlocked = upgrade?.unlocked ?: spec.isStarter,
                speedLevel = upgrade?.speedLevel ?: 1,
                handlingLevel = upgrade?.handlingLevel ?: 1,
                nitroLevel = upgrade?.nitroLevel ?: 1,
            )
        }
    }

    val selectedCarStats: Flow<EffectiveCarStats> = combine(profile, carsWithStats) { prof, cars ->
        cars.firstOrNull { it.spec.id == prof.selectedCarId } ?: cars.first()
    }

    val recentRecords: Flow<List<RaceRecordEntity>> = dao.observeRecentRecords()

    suspend fun ensureSeeded() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val starterId = CarCatalog.all.first().id
        if (dao.getCarUpgradeOnce(starterId) == null) {
            val defaults = CarCatalog.all.map { spec ->
                CarUpgradeEntity(
                    carId = spec.id,
                    unlocked = spec.isStarter,
                )
            }
            dao.upsertCarUpgrades(defaults)
        }
    }

    suspend fun selectTrack(trackId: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(selectedTrackId = trackId))
    }

    suspend fun selectMode(mode: GameMode) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(selectedMode = mode.name))
    }

    suspend fun setControlMode(mode: ControlMode) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(controlMode = mode.name))
    }

    suspend fun setCameraMode(mode: CameraMode) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(cameraMode = mode.name))
    }

    suspend fun selectCar(carId: String) {
        val upgrade = dao.getCarUpgradeOnce(carId)
        val spec = CarCatalog.byId(carId)
        if (upgrade?.unlocked == true || spec.isStarter) {
            val current = dao.getProfileOnce() ?: PlayerProfileEntity()
            dao.upsertProfile(current.copy(selectedCarId = carId))
        }
    }

    suspend fun unlockCar(carId: String): Boolean {
        val spec = CarCatalog.byId(carId)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val existing = dao.getCarUpgradeOnce(carId)
        if (existing?.unlocked == true || spec.isStarter) {
            dao.upsertProfile(profile.copy(selectedCarId = carId))
            return true
        }
        if (profile.coins < spec.unlockCost) return false
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins - spec.unlockCost,
                selectedCarId = carId,
            ),
        )
        dao.upsertCarUpgrade(
            (existing ?: CarUpgradeEntity(carId = carId, unlocked = true)).copy(unlocked = true),
        )
        return true
    }

    suspend fun upgradeCarStat(carId: String, stat: String): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val existing = dao.getCarUpgradeOnce(carId) ?: CarUpgradeEntity(
            carId = carId,
            unlocked = CarCatalog.byId(carId).isStarter,
        )
        if (!existing.unlocked) return false
        val cost = when (stat) {
            "speed" -> if (existing.speedLevel >= 5) return false else 150 * existing.speedLevel
            "handling" -> if (existing.handlingLevel >= 5) return false else 130 * existing.handlingLevel
            "nitro" -> if (existing.nitroLevel >= 5) return false else 140 * existing.nitroLevel
            else -> return false
        }
        if (profile.coins < cost) return false
        val updated = when (stat) {
            "speed" -> existing.copy(speedLevel = existing.speedLevel + 1)
            "handling" -> existing.copy(handlingLevel = existing.handlingLevel + 1)
            else -> existing.copy(nitroLevel = existing.nitroLevel + 1)
        }
        dao.upsertProfile(profile.copy(coins = profile.coins - cost))
        dao.upsertCarUpgrade(updated)
        return true
    }

    suspend fun recordRaceFinish(
        mode: GameMode,
        trackId: String,
        carId: String,
        score: Int,
        distanceMeters: Int,
        coinsCollected: Int,
        nearMisses: Int,
    ): Boolean {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val distanceBonusCoins = (distanceMeters / 120).coerceAtLeast(5)
        val totalCoinsEarned = coinsCollected + distanceBonusCoins
        val isNewBest = when (mode) {
            GameMode.ENDLESS -> score > current.highScoreEndless
            GameMode.TIME_TRIAL -> score > current.highScoreTimeTrial
        }
        val updatedProfile = current.copy(
            coins = current.coins + totalCoinsEarned,
            highScoreEndless = if (mode == GameMode.ENDLESS) maxOf(current.highScoreEndless, score) else current.highScoreEndless,
            highScoreTimeTrial = if (mode == GameMode.TIME_TRIAL) maxOf(current.highScoreTimeTrial, score) else current.highScoreTimeTrial,
            bestDistanceMeters = maxOf(current.bestDistanceMeters, distanceMeters),
            totalRaces = current.totalRaces + 1,
        )
        dao.upsertProfile(updatedProfile)
        dao.insertRaceRecord(
            RaceRecordEntity(
                mode = mode.name,
                trackId = trackId,
                carId = carId,
                score = score,
                distanceMeters = distanceMeters,
                coinsEarned = totalCoinsEarned,
                nearMisses = nearMisses,
            ),
        )
        return isNewBest
    }

    suspend fun resetAllProgress() {
        dao.clearRaceRecords()
        dao.clearCarUpgrades()
        dao.upsertProfile(PlayerProfileEntity())
        ensureSeeded()
    }
}

package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 250,
    val selectedCarId: String = "vortex_gt",
    val selectedTrackId: String = "neon_coast",
    val selectedMode: String = "ENDLESS",
    val controlMode: String = "TOUCH",
    val cameraMode: String = "CHASE",
    val highScoreEndless: Int = 0,
    val highScoreTimeTrial: Int = 0,
    val bestDistanceMeters: Int = 0,
    val totalRaces: Int = 0,
)

@Entity(tableName = "car_upgrades")
data class CarUpgradeEntity(
    @PrimaryKey val carId: String,
    val unlocked: Boolean,
    val speedLevel: Int = 1,
    val handlingLevel: Int = 1,
    val nitroLevel: Int = 1,
)

@Entity(tableName = "race_records")
data class RaceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val mode: String,
    val trackId: String,
    val carId: String,
    val score: Int,
    val distanceMeters: Int,
    val coinsEarned: Int,
    val nearMisses: Int,
    val timestamp: Long = System.currentTimeMillis(),
)

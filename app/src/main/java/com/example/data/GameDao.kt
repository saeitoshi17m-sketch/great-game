package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM car_upgrades")
    fun observeCarUpgrades(): Flow<List<CarUpgradeEntity>>

    @Query("SELECT * FROM car_upgrades WHERE carId = :carId")
    suspend fun getCarUpgradeOnce(carId: String): CarUpgradeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCarUpgrade(carUpgrade: CarUpgradeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCarUpgrades(carUpgrades: List<CarUpgradeEntity>)

    @Query("SELECT * FROM race_records ORDER BY timestamp DESC LIMIT 25")
    fun observeRecentRecords(): Flow<List<RaceRecordEntity>>

    @Insert
    suspend fun insertRaceRecord(record: RaceRecordEntity)

    @Query("DELETE FROM race_records")
    suspend fun clearRaceRecords()

    @Query("DELETE FROM car_upgrades")
    suspend fun clearCarUpgrades()
}

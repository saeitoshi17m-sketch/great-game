package com.example

import com.example.engine.DrivingEngine
import com.example.engine.TrafficVehicle
import com.example.model.CameraMode
import com.example.model.CarCatalog
import com.example.model.EffectiveCarStats
import com.example.model.GameMode
import com.example.model.TrackCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrivingEngineTest {

    private fun createEngine(mode: GameMode = GameMode.ENDLESS): DrivingEngine {
        val car = EffectiveCarStats(
            spec = CarCatalog.all.first(),
            unlocked = true,
            speedLevel = 1,
            handlingLevel = 1,
            nitroLevel = 1,
        )
        return DrivingEngine(
            carStats = car,
            track = TrackCatalog.all.first(),
            mode = mode,
            initialCameraMode = CameraMode.CHASE,
        )
    }

    @Test
    fun steeringAndAccelerationAdvanceCar() {
        val engine = createEngine()
        val initialX = engine.playerLaneX
        engine.steerInput = 1f
        repeat(20) { engine.step(0.016f) }

        assertTrue("Car should advance forward", engine.playerZ > 5f)
        assertTrue("Steering right should increase lane X", engine.playerLaneX > initialX)
    }

    @Test
    fun nitroBoostIncreasesSpeedAndDrainsCharge() {
        val engine = createEngine()
        repeat(40) { engine.step(0.016f) }
        val baseSpeed = engine.speedUnitsPerSec

        engine.nitroInput = true
        repeat(30) { engine.step(0.016f) }

        assertTrue("Nitro should increase speed", engine.speedUnitsPerSec > baseSpeed)
        assertTrue("Nitro should consume charge", engine.nitroCharge < 1f)
    }

    @Test
    fun nearMissAwardsComboAndBonusScore() {
        val engine = createEngine()
        engine.traffic.clear()
        engine.playerLaneX = 1.6f
        engine.playerZ = 50f
        engine.traffic.add(
            TrafficVehicle(
                id = 99,
                laneIndex = 1,
                laneX = -0.3f, // 1.9f away laterally -> near miss without collision
                z = 48.5f,
                speedUnitsPerSec = 0f,
                isVan = false,
                colorRgb = floatArrayOf(1f, 1f, 1f),
            ),
        )
        engine.step(0.016f)
        assertEquals(1, engine.nearMissCount)
        assertEquals(2, engine.comboMultiplier)
    }

    @Test
    fun timeTrialEndsWhenTimerExpires() {
        val engine = createEngine(GameMode.TIME_TRIAL)
        engine.timeRemainingSec = 0.02f
        engine.step(0.03f)
        assertTrue(engine.isGameOver)
    }
}

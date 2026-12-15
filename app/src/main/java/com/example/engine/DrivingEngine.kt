package com.example.engine

import com.example.model.CameraMode
import com.example.model.EffectiveCarStats
import com.example.model.GameMode
import com.example.model.HudState
import com.example.model.TrackSpec
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class TrafficVehicle(
    val id: Int,
    var laneIndex: Int,
    var laneX: Float,
    var z: Float,
    var speedUnitsPerSec: Float,
    val isVan: Boolean,
    val colorRgb: FloatArray,
    var nearMissAwarded: Boolean = false,
)

data class RoadCoin(
    var z: Float,
    var laneX: Float,
    var collected: Boolean = false,
)

data class BoostPad(
    var z: Float,
    var laneX: Float,
    var triggered: Boolean = false,
)

data class Particle3D(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    var maxLife: Float,
    var size: Float,
    var r: Float,
    var g: Float,
    var b: Float,
)

class DrivingEngine(
    private val carStats: EffectiveCarStats,
    private val track: TrackSpec,
    private val mode: GameMode,
    initialCameraMode: CameraMode,
) {
    private val rng = Random(System.nanoTime())

    var cameraMode: CameraMode = initialCameraMode
    var isPaused: Boolean = false
    var isGameOver: Boolean = false
    var finishReason: String = ""

    // Player state
    var playerZ: Float = 0f
    var playerLaneX: Float = 1.6f
    var speedUnitsPerSec: Float = 18f
    var steerInput: Float = 0f
    var brakeInput: Boolean = false
    var nitroInput: Boolean = false

    var wheelSpinAngle: Float = 0f
    var steerVisualAngle: Float = 0f
    var carRollAngle: Float = 0f
    var carYawAngle: Float = 0f

    var nitroCharge: Float = 1.0f
    var isNitroActive: Boolean = false
    private var boostPadTimer: Float = 0f

    var shieldCount: Int = 3
    val maxShields: Int = 3
    var invulnTimer: Float = 0f
    var cameraShake: Float = 0f

    var score: Float = 0f
    var coinsCollected: Int = 0
    var nearMissCount: Int = 0
    var comboMultiplier: Int = 1
    private var comboDecayTimer: Float = 0f
    var timeRemainingSec: Float = 90f

    private var bannerText: String? = null
    private var bannerTimer: Float = 0f

    // Camera smoothed coordinates (in engine track-relative space)
    var camFov: Float = 62f
    var camOffsetX: Float = 0f

    private var nextTrafficId = 1
    private var nextTrafficSpawnZ = 65f
    private var nextCoinGroupZ = 48f
    private var nextBoostPadZ = 110f
    var nextCheckpointZ: Float = 750f

    val traffic = mutableListOf<TrafficVehicle>()
    val coins = mutableListOf<RoadCoin>()
    val boostPads = mutableListOf<BoostPad>()
    val particles = mutableListOf<Particle3D>()

    val laneCenters = floatArrayOf(-4.8f, -1.6f, 1.6f, 4.8f)
    private val trafficPalette = listOf(
        floatArrayOf(0.86f, 0.88f, 0.92f),
        floatArrayOf(0.24f, 0.34f, 0.56f),
        floatArrayOf(0.84f, 0.24f, 0.24f),
        floatArrayOf(0.22f, 0.62f, 0.50f),
        floatArrayOf(0.88f, 0.62f, 0.18f),
        floatArrayOf(0.32f, 0.34f, 0.40f),
    )

    init {
        repeat(8) { spawnTrafficAhead() }
        repeat(6) { spawnCoinArcAhead() }
        spawnBoostPadAhead()
    }

    fun trackCenterX(z: Float): Float {
        val c = track.curveIntensity
        return sin(z * 0.011f) * 14f * c + sin(z * 0.0047f) * 22f * c
    }

    fun trackSlopeX(z: Float): Float {
        val c = track.curveIntensity
        return cos(z * 0.011f) * 0.154f * c + cos(z * 0.0047f) * 0.1034f * c
    }

    fun trackHeightY(z: Float): Float {
        val h = track.hillIntensity
        return sin(z * 0.015f) * 2.4f * h + cos(z * 0.0063f) * 3.8f * h
    }

    fun step(rawDt: Float) {
        if (isPaused || isGameOver) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)

        // Timers
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (cameraShake > 0f) cameraShake = (cameraShake - dt * 2.5f).coerceAtLeast(0f)
        if (boostPadTimer > 0f) boostPadTimer = (boostPadTimer - dt).coerceAtLeast(0f)
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }
        if (comboMultiplier > 1) {
            comboDecayTimer -= dt
            if (comboDecayTimer <= 0f) {
                comboMultiplier = 1
            }
        }

        // Mode timer
        if (mode == GameMode.TIME_TRIAL) {
            timeRemainingSec -= dt
            if (timeRemainingSec <= 0f) {
                timeRemainingSec = 0f
                isGameOver = true
                finishReason = "Time Expired — Finish!"
                return
            }
        }

        // Speed & Nitro
        val maxBaseUnits = carStats.topSpeedKmh / 4.2f
        val wantNitro = (nitroInput && nitroCharge > 0.08f) || boostPadTimer > 0f
        if (wantNitro && !brakeInput) {
            isNitroActive = true
            if (nitroInput) {
                nitroCharge = (nitroCharge - dt / carStats.nitroDurationSec).coerceAtLeast(0f)
            }
        } else {
            isNitroActive = false
            nitroCharge = (nitroCharge + dt * 0.055f).coerceAtMost(1f)
        }

        val targetSpeed = when {
            brakeInput -> maxBaseUnits * 0.42f
            isNitroActive -> maxBaseUnits * 1.34f
            else -> maxBaseUnits
        }
        val accelRate = if (isNitroActive) carStats.acceleration * 36f else carStats.acceleration * 18f
        val decelRate = if (brakeInput) 42f else 18f

        if (speedUnitsPerSec < targetSpeed) {
            speedUnitsPerSec = (speedUnitsPerSec + accelRate * dt).coerceAtMost(targetSpeed)
        } else if (speedUnitsPerSec > targetSpeed) {
            speedUnitsPerSec = (speedUnitsPerSec - decelRate * dt).coerceAtLeast(targetSpeed)
        }

        // Lateral steering & visual lean
        val speedFactor = (speedUnitsPerSec / 30f).coerceIn(0.45f, 1.35f)
        val lateralSpeed = steerInput * 10.2f * carStats.handling * speedFactor
        playerLaneX = (playerLaneX + lateralSpeed * dt).coerceIn(-6.0f, 6.0f)

        steerVisualAngle += (steerInput * 24f - steerVisualAngle) * (dt * 12f).coerceAtMost(1f)
        carRollAngle += (-steerInput * 6.5f - carRollAngle) * (dt * 10f).coerceAtMost(1f)
        carYawAngle += (-steerInput * 11f - carYawAngle) * (dt * 10f).coerceAtMost(1f)
        wheelSpinAngle = (wheelSpinAngle + speedUnitsPerSec * dt * 2.6f) % 36f

        // Advance forward
        val prevZ = playerZ
        playerZ += speedUnitsPerSec * dt
        val dz = playerZ - prevZ

        // Score accumulates with speed & combo
        score += dz * 1.4f * comboMultiplier

        // Camera FOV & smooth lateral tracking
        val desiredFov = if (isNitroActive) 74f else 60f + (speedUnitsPerSec / maxBaseUnits) * 6f
        camFov += (desiredFov - camFov) * (dt * 6f).coerceAtMost(1f)
        camOffsetX += (playerLaneX * 0.72f - camOffsetX) * (dt * 8f).coerceAtMost(1f)

        // Drift / Nitro particles
        if (abs(steerInput) > 0.65f && speedUnitsPerSec > 32f && rng.nextFloat() < 0.65f) {
            spawnParticle(
                x = trackCenterX(playerZ) + playerLaneX + (if (steerInput > 0) -0.7f else 0.7f),
                y = trackHeightY(playerZ) + 0.18f,
                z = playerZ - 1.6f,
                vx = (rng.nextFloat() - 0.5f) * 2.5f,
                vy = 0.8f + rng.nextFloat() * 1.2f,
                vz = -speedUnitsPerSec * 0.25f,
                life = 0.35f,
                size = 0.26f,
                r = 0.82f, g = 0.85f, b = 0.90f,
            )
        }
        if (isNitroActive && rng.nextFloat() < 0.85f) {
            spawnParticle(
                x = trackCenterX(playerZ) + playerLaneX + (if (rng.nextBoolean()) -0.42f else 0.42f),
                y = trackHeightY(playerZ) + 0.34f,
                z = playerZ - 2.3f,
                vx = (rng.nextFloat() - 0.5f) * 1.2f,
                vy = (rng.nextFloat() - 0.5f) * 0.8f,
                vz = -speedUnitsPerSec * 0.5f,
                life = 0.22f,
                size = 0.22f,
                r = 0.1f, g = 0.92f, b = 1.0f,
            )
        }

        // Update particles
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIter.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
            }
        }

        // Time Trial Checkpoints
        if (mode == GameMode.TIME_TRIAL && playerZ >= nextCheckpointZ) {
            timeRemainingSec = (timeRemainingSec + 15f).coerceAtMost(99f)
            score += 500f
            nextCheckpointZ += 750f
            showBanner("CHECKPOINT! +15s")
        }

        // Spawn ahead
        while (nextTrafficSpawnZ < playerZ + 220f) spawnTrafficAhead()
        while (nextCoinGroupZ < playerZ + 200f) spawnCoinArcAhead()
        while (nextBoostPadZ < playerZ + 240f) spawnBoostPadAhead()

        // Update & collide traffic
        val tIter = traffic.iterator()
        while (tIter.hasNext()) {
            val tv = tIter.next()
            tv.z += tv.speedUnitsPerSec * dt
            if (tv.z < playerZ - 24f) {
                tIter.remove()
                continue
            }
            val dx = abs(playerLaneX - tv.laneX)
            val dzRel = abs(playerZ - tv.z)
            val hitHalfW = if (tv.isVan) 1.68f else 1.56f
            val hitHalfL = if (tv.isVan) 3.9f else 3.55f

            if (dx < hitHalfW && dzRel < hitHalfL) {
                if (invulnTimer <= 0f) {
                    handleCollision(tv)
                    if (isGameOver) return
                }
            } else if (!tv.nearMissAwarded && tv.z < playerZ + 1.5f && tv.z > playerZ - 4.0f && dx < 2.75f) {
                tv.nearMissAwarded = true
                nearMissCount++
                comboMultiplier = (comboMultiplier + 1).coerceAtMost(8)
                comboDecayTimer = 4.2f
                nitroCharge = (nitroCharge + 0.16f).coerceAtMost(1f)
                val bonus = 150 * comboMultiplier
                score += bonus
                showBanner("NEAR MISS! x$comboMultiplier (+$bonus)")
            }
        }

        // Collect coins
        val cIter = coins.iterator()
        while (cIter.hasNext()) {
            val c = cIter.next()
            if (c.z < playerZ - 14f || c.collected) {
                cIter.remove()
                continue
            }
            if (abs(c.z - playerZ) < 2.4f && abs(c.laneX - playerLaneX) < 1.55f) {
                c.collected = true
                coinsCollected += 5
                score += 60 * comboMultiplier
                repeat(5) {
                    spawnParticle(
                        x = trackCenterX(c.z) + c.laneX,
                        y = trackHeightY(c.z) + 0.9f,
                        z = c.z,
                        vx = (rng.nextFloat() - 0.5f) * 5f,
                        vy = 2f + rng.nextFloat() * 3f,
                        vz = (rng.nextFloat() - 0.5f) * 5f,
                        life = 0.35f,
                        size = 0.2f,
                        r = 1.0f, g = 0.85f, b = 0.15f,
                    )
                }
            }
        }

        // Boost pads
        val bIter = boostPads.iterator()
        while (bIter.hasNext()) {
            val pad = bIter.next()
            if (pad.z < playerZ - 16f) {
                bIter.remove()
                continue
            }
            if (!pad.triggered && abs(pad.z - playerZ) < 3.0f && abs(pad.laneX - playerLaneX) < 1.9f) {
                pad.triggered = true
                boostPadTimer = 1.6f
                nitroCharge = (nitroCharge + 0.30f).coerceAtMost(1f)
                score += 200
                showBanner("NITRO SURGE!")
            }
        }
    }

    private fun handleCollision(tv: TrafficVehicle) {
        shieldCount--
        cameraShake = 1.0f
        invulnTimer = 1.9f
        comboMultiplier = 1
        speedUnitsPerSec = (speedUnitsPerSec * 0.45f).coerceAtLeast(16f)

        // Push traffic car forward slightly to clear overlap
        tv.z = playerZ + 7.5f

        repeat(14) {
            spawnParticle(
                x = trackCenterX(playerZ) + playerLaneX,
                y = trackHeightY(playerZ) + 0.7f,
                z = playerZ + 1.4f,
                vx = (rng.nextFloat() - 0.5f) * 11f,
                vy = 2f + rng.nextFloat() * 6f,
                vz = (rng.nextFloat() - 0.5f) * 9f,
                life = 0.55f,
                size = 0.25f,
                r = 1.0f, g = 0.35f, b = 0.18f,
            )
        }

        if (shieldCount <= 0) {
            isGameOver = true
            finishReason = "Chassis Wrecked"
        } else {
            showBanner("IMPACT! $shieldCount SHIELD LEFT")
        }
    }

    private fun showBanner(text: String) {
        bannerText = text
        bannerTimer = 1.45f
    }

    private fun spawnTrafficAhead() {
        val spacing = (42f / track.trafficDensity) - (playerZ * 0.002f).coerceAtMost(14f)
        val z = nextTrafficSpawnZ + rng.nextFloat() * 14f
        val laneIdx = rng.nextInt(laneCenters.size)
        val isVan = rng.nextFloat() < 0.30f
        val speed = (if (isVan) 20f else 26f) + rng.nextFloat() * 12f
        traffic.add(
            TrafficVehicle(
                id = nextTrafficId++,
                laneIndex = laneIdx,
                laneX = laneCenters[laneIdx],
                z = z,
                speedUnitsPerSec = speed,
                isVan = isVan,
                colorRgb = trafficPalette[rng.nextInt(trafficPalette.size)],
            ),
        )
        nextTrafficSpawnZ = z + spacing.coerceAtLeast(22f)
    }

    private fun spawnCoinArcAhead() {
        val startZ = nextCoinGroupZ
        val lane = laneCenters[rng.nextInt(laneCenters.size)]
        val count = 4 + rng.nextInt(3)
        for (i in 0 until count) {
            coins.add(RoadCoin(z = startZ + i * 4.5f, laneX = lane))
        }
        nextCoinGroupZ = startZ + 52f + rng.nextFloat() * 28f
    }

    private fun spawnBoostPadAhead() {
        val z = nextBoostPadZ
        val lane = laneCenters[rng.nextInt(laneCenters.size)]
        boostPads.add(BoostPad(z = z, laneX = lane))
        nextBoostPadZ = z + 95f + rng.nextFloat() * 45f
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        life: Float, size: Float,
        r: Float, g: Float, b: Float,
    ) {
        if (particles.size >= 90) return
        particles.add(Particle3D(x, y, z, vx, vy, vz, life, life, size, r, g, b))
    }

    fun snapshotHud(): HudState {
        return HudState(
            speedKmh = (speedUnitsPerSec * 4.2f).toInt(),
            score = score.toInt(),
            distanceMeters = playerZ.toInt(),
            coinsCollected = coinsCollected,
            nearMissCount = nearMissCount,
            comboMultiplier = comboMultiplier,
            nitroCharge = nitroCharge,
            isNitroActive = isNitroActive,
            shieldCount = shieldCount,
            maxShields = maxShields,
            timeRemainingSec = timeRemainingSec,
            eventBanner = bannerText,
            isPaused = isPaused,
            isGameOver = isGameOver,
            finishReason = finishReason,
        )
    }
}

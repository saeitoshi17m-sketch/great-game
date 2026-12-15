package com.example.model

enum class GameMode(val label: String) {
    ENDLESS("Endless Highway"),
    TIME_TRIAL("90s Time Trial"),
}

enum class ControlMode(val label: String) {
    TOUCH("Touch Controls"),
    TILT("Tilt Steering"),
}

enum class CameraMode(val label: String) {
    CHASE("Chase Cam"),
    HOOD("Hood Cam"),
    HIGH("Aerial Cam"),
}

data class CarSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val primaryRgb: FloatArray,
    val accentRgb: FloatArray,
    val baseTopSpeedKmh: Int,
    val baseAcceleration: Float,
    val baseHandling: Float,
    val baseNitroDurationSec: Float,
    val unlockCost: Int,
    val isStarter: Boolean = false,
)

data class EffectiveCarStats(
    val spec: CarSpec,
    val unlocked: Boolean,
    val speedLevel: Int,
    val handlingLevel: Int,
    val nitroLevel: Int,
) {
    val topSpeedKmh: Int get() = spec.baseTopSpeedKmh + (speedLevel - 1) * 14
    val acceleration: Float get() = spec.baseAcceleration + (speedLevel - 1) * 0.14f
    val handling: Float get() = spec.baseHandling + (handlingLevel - 1) * 0.12f
    val nitroDurationSec: Float get() = spec.baseNitroDurationSec + (nitroLevel - 1) * 0.6f

    fun speedUpgradeCost(): Int = 150 * speedLevel
    fun handlingUpgradeCost(): Int = 130 * handlingLevel
    fun nitroUpgradeCost(): Int = 140 * nitroLevel
}

enum class SceneryStyle {
    NEON_PYLON,
    CANYON_PILLAR,
    ALPINE_PINE,
}

data class TrackSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val difficulty: String,
    val skyTopRgb: FloatArray,
    val skyHorizonRgb: FloatArray,
    val groundRgb: FloatArray,
    val roadRgb: FloatArray,
    val shoulderRgb: FloatArray,
    val stripeRgb: FloatArray,
    val curbPrimaryRgb: FloatArray,
    val curbSecondaryRgb: FloatArray,
    val sceneryRgb: FloatArray,
    val sceneryAccentRgb: FloatArray,
    val sceneryStyle: SceneryStyle,
    val trafficDensity: Float,
    val curveIntensity: Float,
    val hillIntensity: Float,
)

data class HudState(
    val speedKmh: Int = 0,
    val score: Int = 0,
    val distanceMeters: Int = 0,
    val coinsCollected: Int = 0,
    val nearMissCount: Int = 0,
    val comboMultiplier: Int = 1,
    val nitroCharge: Float = 1f,
    val isNitroActive: Boolean = false,
    val shieldCount: Int = 3,
    val maxShields: Int = 3,
    val timeRemainingSec: Float = 90f,
    val eventBanner: String? = null,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val finishReason: String = "",
)

object CarCatalog {
    val all: List<CarSpec> = listOf(
        CarSpec(
            id = "vortex_gt",
            name = "Vortex GT",
            tagline = "Balanced street-tuned coupe with razor turn-in",
            primaryRgb = floatArrayOf(0.05f, 0.72f, 0.92f),
            accentRgb = floatArrayOf(0.95f, 0.98f, 1.0f),
            baseTopSpeedKmh = 245,
            baseAcceleration = 1.05f,
            baseHandling = 1.15f,
            baseNitroDurationSec = 3.2f,
            unlockCost = 0,
            isStarter = true,
        ),
        CarSpec(
            id = "solaris_rs",
            name = "Solaris RS",
            tagline = "High-revving crimson interceptor built for top speed",
            primaryRgb = floatArrayOf(0.95f, 0.20f, 0.34f),
            accentRgb = floatArrayOf(1.0f, 0.75f, 0.15f),
            baseTopSpeedKmh = 270,
            baseAcceleration = 1.22f,
            baseHandling = 1.05f,
            baseNitroDurationSec = 3.5f,
            unlockCost = 400,
        ),
        CarSpec(
            id = "apex_titan",
            name = "Apex Titan",
            tagline = "Wide-body endurance racer with huge nitrous reserve",
            primaryRgb = floatArrayOf(0.98f, 0.72f, 0.08f),
            accentRgb = floatArrayOf(0.10f, 0.12f, 0.16f),
            baseTopSpeedKmh = 285,
            baseAcceleration = 1.28f,
            baseHandling = 1.25f,
            baseNitroDurationSec = 4.4f,
            unlockCost = 900,
        ),
        CarSpec(
            id = "phantom_x",
            name = "Phantom X",
            tagline = "Prototype carbon hypercar with unmatched downforce",
            primaryRgb = floatArrayOf(0.58f, 0.28f, 0.98f),
            accentRgb = floatArrayOf(0.0f, 0.92f, 1.0f),
            baseTopSpeedKmh = 315,
            baseAcceleration = 1.45f,
            baseHandling = 1.38f,
            baseNitroDurationSec = 5.0f,
            unlockCost = 1600,
        ),
    )

    fun byId(id: String): CarSpec = all.firstOrNull { it.id == id } ?: all.first()
}

object TrackCatalog {
    val all: List<TrackSpec> = listOf(
        TrackSpec(
            id = "neon_coast",
            name = "Neon Coastline",
            subtitle = "Midnight coastal expressway lit by cyan beacons",
            difficulty = "Standard",
            skyTopRgb = floatArrayOf(0.03f, 0.05f, 0.14f),
            skyHorizonRgb = floatArrayOf(0.06f, 0.24f, 0.42f),
            groundRgb = floatArrayOf(0.04f, 0.08f, 0.15f),
            roadRgb = floatArrayOf(0.11f, 0.13f, 0.19f),
            shoulderRgb = floatArrayOf(0.08f, 0.10f, 0.16f),
            stripeRgb = floatArrayOf(0.0f, 0.90f, 1.0f),
            curbPrimaryRgb = floatArrayOf(0.0f, 0.85f, 0.98f),
            curbSecondaryRgb = floatArrayOf(0.95f, 0.22f, 0.42f),
            sceneryRgb = floatArrayOf(0.14f, 0.18f, 0.28f),
            sceneryAccentRgb = floatArrayOf(0.0f, 0.92f, 1.0f),
            sceneryStyle = SceneryStyle.NEON_PYLON,
            trafficDensity = 1.0f,
            curveIntensity = 0.85f,
            hillIntensity = 0.70f,
        ),
        TrackSpec(
            id = "sunset_canyon",
            name = "Sunset Canyon",
            subtitle = "Sweeping desert red-rock curves under an amber sky",
            difficulty = "Fast",
            skyTopRgb = floatArrayOf(0.16f, 0.06f, 0.22f),
            skyHorizonRgb = floatArrayOf(0.96f, 0.44f, 0.20f),
            groundRgb = floatArrayOf(0.32f, 0.16f, 0.12f),
            roadRgb = floatArrayOf(0.15f, 0.13f, 0.15f),
            shoulderRgb = floatArrayOf(0.28f, 0.17f, 0.13f),
            stripeRgb = floatArrayOf(1.0f, 0.76f, 0.18f),
            curbPrimaryRgb = floatArrayOf(0.98f, 0.38f, 0.16f),
            curbSecondaryRgb = floatArrayOf(0.96f, 0.92f, 0.85f),
            sceneryRgb = floatArrayOf(0.56f, 0.24f, 0.16f),
            sceneryAccentRgb = floatArrayOf(0.84f, 0.42f, 0.22f),
            sceneryStyle = SceneryStyle.CANYON_PILLAR,
            trafficDensity = 1.18f,
            curveIntensity = 1.15f,
            hillIntensity = 1.05f,
        ),
        TrackSpec(
            id = "alpine_circuit",
            name = "Alpine Circuit",
            subtitle = "High-elevation mountain pass with sharp elevation drops",
            difficulty = "Pro",
            skyTopRgb = floatArrayOf(0.05f, 0.10f, 0.22f),
            skyHorizonRgb = floatArrayOf(0.40f, 0.64f, 0.84f),
            groundRgb = floatArrayOf(0.10f, 0.20f, 0.17f),
            roadRgb = floatArrayOf(0.14f, 0.16f, 0.20f),
            shoulderRgb = floatArrayOf(0.76f, 0.82f, 0.88f),
            stripeRgb = floatArrayOf(0.96f, 0.98f, 1.0f),
            curbPrimaryRgb = floatArrayOf(0.92f, 0.18f, 0.22f),
            curbSecondaryRgb = floatArrayOf(0.96f, 0.97f, 0.99f),
            sceneryRgb = floatArrayOf(0.08f, 0.30f, 0.20f),
            sceneryAccentRgb = floatArrayOf(0.88f, 0.94f, 1.0f),
            sceneryStyle = SceneryStyle.ALPINE_PINE,
            trafficDensity = 1.32f,
            curveIntensity = 1.35f,
            hillIntensity = 1.35f,
        ),
    )

    fun byId(id: String): TrackSpec = all.firstOrNull { it.id == id } ?: all.first()
}

package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.CameraMode
import com.example.model.CarSpec
import com.example.model.HudState
import com.example.model.SceneryStyle
import com.example.model.TrackSpec
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.sin

class DrivingRenderer(
    private val engine: DrivingEngine,
    private val carSpec: CarSpec,
    private val track: TrackSpec,
    private val onHudUpdate: (HudState) -> Unit,
) : GLSurfaceView.Renderer {

    private lateinit var shader: ShaderProgram

    private lateinit var skyQuad: StaticMesh
    private lateinit var playerBody: StaticMesh
    private lateinit var playerTrim: StaticMesh
    private lateinit var playerTailLights: StaticMesh
    private lateinit var playerHeadLights: StaticMesh
    private lateinit var wheelMesh: StaticMesh
    private lateinit var nitroFlameMesh: StaticMesh

    private lateinit var trafficSedanBody: StaticMesh
    private lateinit var trafficSedanTrim: StaticMesh
    private lateinit var trafficVanBody: StaticMesh
    private lateinit var trafficVanTrim: StaticMesh

    private lateinit var coinMesh: StaticMesh
    private lateinit var boostPadMesh: StaticMesh
    private lateinit var checkpointArchMesh: StaticMesh
    private lateinit var sceneryMesh: StaticMesh
    private lateinit var particleCube: StaticMesh

    private val roadDynamicMesh = DynamicMesh(maxVertices = 9000)

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    private var aspectRatio = 16f / 9f
    private var lastFrameNs = 0L
    private var hudPostTimer = 0f
    private var totalTimeSec = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glClearColor(track.skyHorizonRgb[0], track.skyHorizonRgb[1], track.skyHorizonRgb[2], 1f)

        shader = ShaderProgram()
        skyQuad = MeshBuilder.createSkyQuad(track.skyTopRgb, track.skyHorizonRgb)
        playerBody = MeshBuilder.createPlayerCarBody()
        playerTrim = MeshBuilder.createPlayerCarTrim()
        playerTailLights = MeshBuilder.createPlayerTailLights()
        playerHeadLights = MeshBuilder.createPlayerHeadLights()
        wheelMesh = MeshBuilder.createWheelMesh()
        nitroFlameMesh = MeshBuilder.createNitroFlameMesh()

        trafficSedanBody = MeshBuilder.createTrafficBody(isVan = false)
        trafficSedanTrim = MeshBuilder.createTrafficTrim(isVan = false)
        trafficVanBody = MeshBuilder.createTrafficBody(isVan = true)
        trafficVanTrim = MeshBuilder.createTrafficTrim(isVan = true)

        coinMesh = MeshBuilder.createCoinMesh()
        boostPadMesh = MeshBuilder.createBoostPadMesh()
        checkpointArchMesh = MeshBuilder.createCheckpointArchMesh()
        sceneryMesh = when (track.sceneryStyle) {
            SceneryStyle.NEON_PYLON -> MeshBuilder.createNeonPylonMesh(track.sceneryRgb, track.sceneryAccentRgb)
            SceneryStyle.CANYON_PILLAR -> MeshBuilder.createCanyonPillarMesh(track.sceneryRgb, track.sceneryAccentRgb)
            SceneryStyle.ALPINE_PINE -> MeshBuilder.createAlpinePineMesh(track.sceneryRgb, track.sceneryAccentRgb)
        }
        particleCube = MeshBuilder.createUnitCubeMesh()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        totalTimeSec += dt

        engine.step(dt)

        hudPostTimer += dt
        if (hudPostTimer >= 0.05f || engine.isGameOver) {
            hudPostTimer = 0f
            onHudUpdate(engine.snapshotHud())
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        shader.use()

        // 1. Sky gradient pass
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, identityMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, identityMatrix, 0)
        GLES20.glUniform3f(shader.uFogColorLoc, track.skyHorizonRgb[0], track.skyHorizonRgb[1], track.skyHorizonRgb[2])
        GLES20.glUniform1f(shader.uFogDensityLoc, 0f)
        GLES20.glUniform1f(shader.uEmissiveLoc, 1f)
        GLES20.glUniform3f(shader.uTintColorLoc, 1f, 1f, 1f)
        GLES20.glUniform1f(shader.uAlphaLoc, 1f)
        skyQuad.draw(shader)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        // 2. Camera setup (world space keeps playerZ at Z = 0, forward is -Z)
        val pZ = engine.playerZ
        val roadX = engine.trackCenterX(pZ)
        val roadY = engine.trackHeightY(pZ)
        val slopeDeg = Math.toDegrees(atan(engine.trackSlopeX(pZ).toDouble())).toFloat()

        val shakeX = if (engine.cameraShake > 0f) sin(totalTimeSec * 55f) * engine.cameraShake * 0.45f else 0f
        val shakeY = if (engine.cameraShake > 0f) sin(totalTimeSec * 47f) * engine.cameraShake * 0.30f else 0f

        Matrix.perspectiveM(projMatrix, 0, engine.camFov, aspectRatio, 0.4f, 260f)

        when (engine.cameraMode) {
            CameraMode.CHASE -> {
                val eyeX = roadX + engine.camOffsetX + shakeX
                val eyeY = roadY + 2.85f + shakeY
                val eyeZ = 6.4f
                val lookZ = 30f
                val lookX = engine.trackCenterX(pZ + lookZ) + engine.playerLaneX * 0.45f
                val lookY = engine.trackHeightY(pZ + lookZ) + 1.0f
                Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, -lookZ, 0f, 1f, 0f)
            }
            CameraMode.HOOD -> {
                val eyeX = roadX + engine.playerLaneX + shakeX * 0.5f
                val eyeY = roadY + 1.28f + shakeY * 0.5f
                val eyeZ = 0.35f
                val lookZ = 34f
                val lookX = engine.trackCenterX(pZ + lookZ) + engine.playerLaneX * 0.6f
                val lookY = engine.trackHeightY(pZ + lookZ) + 1.1f
                Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, -lookZ, 0f, 1f, 0f)
            }
            CameraMode.HIGH -> {
                val eyeX = roadX + engine.camOffsetX * 0.5f + shakeX
                val eyeY = roadY + 6.2f + shakeY
                val eyeZ = 10.5f
                val lookZ = 28f
                val lookX = engine.trackCenterX(pZ + lookZ) + engine.playerLaneX * 0.35f
                val lookY = engine.trackHeightY(pZ + lookZ) + 0.5f
                Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, -lookZ, 0f, 1f, 0f)
            }
        }
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Global lighting & distance fog
        GLES20.glUniform3f(shader.uLightDirLoc, 0.35f, 0.85f, 0.40f)
        GLES20.glUniform3f(shader.uFogColorLoc, track.skyHorizonRgb[0], track.skyHorizonRgb[1], track.skyHorizonRgb[2])
        GLES20.glUniform1f(shader.uFogDensityLoc, 0.0052f)
        GLES20.glUniform1f(shader.uAlphaLoc, 1f)

        // 3. Dynamic curved 3D road & ground ribbon
        buildAndDrawRoad(pZ)

        // 4. Trackside scenery props
        drawSceneryProps(pZ)

        // 5. Boost pads
        for (pad in engine.boostPads) {
            val relZ = pad.z - pZ
            if (relZ < -12f || relZ > 210f) continue
            val cx = engine.trackCenterX(pad.z) + pad.laneX
            val cy = engine.trackHeightY(pad.z)
            val rotY = -Math.toDegrees(atan(engine.trackSlopeX(pad.z).toDouble())).toFloat()
            drawMesh(boostPadMesh, cx, cy, -relZ, rotY, 0f, 0f, 1f, 1f, 1f, emissive = 1f)
        }

        // 6. Time Trial Checkpoint Arch
        val cpRelZ = engine.nextCheckpointZ - pZ
        if (cpRelZ in -8f..220f) {
            val cx = engine.trackCenterX(engine.nextCheckpointZ)
            val cy = engine.trackHeightY(engine.nextCheckpointZ)
            val rotY = -Math.toDegrees(atan(engine.trackSlopeX(engine.nextCheckpointZ).toDouble())).toFloat()
            drawMesh(checkpointArchMesh, cx, cy, -cpRelZ, rotY, 0f, 0f, 1f, 1f, 1f, emissive = 0.65f)
        }

        // 7. Spinning gold coins
        val coinRot = (totalTimeSec * 180f) % 360f
        for (coin in engine.coins) {
            if (coin.collected) continue
            val relZ = coin.z - pZ
            if (relZ < -8f || relZ > 200f) continue
            val cx = engine.trackCenterX(coin.z) + coin.laneX
            val cy = engine.trackHeightY(coin.z) + 0.85f + sin(totalTimeSec * 4f + coin.z) * 0.14f
            drawMesh(coinMesh, cx, cy, -relZ, coinRot, 0f, 0f, 1f, 1f, 1f, emissive = 0.55f)
        }

        // 8. Traffic cars
        for (tv in engine.traffic) {
            val relZ = tv.z - pZ
            if (relZ < -14f || relZ > 220f) continue
            val cx = engine.trackCenterX(tv.z) + tv.laneX
            val cy = engine.trackHeightY(tv.z)
            val rotY = -Math.toDegrees(atan(engine.trackSlopeX(tv.z).toDouble())).toFloat()
            val body = if (tv.isVan) trafficVanBody else trafficSedanBody
            val trim = if (tv.isVan) trafficVanTrim else trafficSedanTrim
            drawMesh(body, cx, cy, -relZ, rotY, 0f, 0f, tv.colorRgb[0], tv.colorRgb[1], tv.colorRgb[2], emissive = 0f)
            drawMesh(trim, cx, cy, -relZ, rotY, 0f, 0f, 1f, 1f, 1f, emissive = 0.25f)
            drawCarWheels(cx, cy, -relZ, rotY, 0f, if (tv.isVan) 0.94f else 0.86f, 1.32f, 0f)
        }

        // 9. Player car (unless in HOOD cam, or blinking during invulnerability)
        val showPlayer = engine.cameraMode != CameraMode.HOOD &&
            (engine.invulnTimer <= 0f || ((totalTimeSec * 16f).toInt() % 2 == 0))
        if (showPlayer) {
            val px = roadX + engine.playerLaneX
            val py = roadY
            val totalYaw = -slopeDeg + engine.carYawAngle
            drawMesh(
                playerBody, px, py, 0f,
                totalYaw, 0f, engine.carRollAngle,
                carSpec.primaryRgb[0], carSpec.primaryRgb[1], carSpec.primaryRgb[2],
                emissive = 0.08f,
            )
            drawMesh(playerTrim, px, py, 0f, totalYaw, 0f, engine.carRollAngle, 1f, 1f, 1f, emissive = 0f)
            val tailGlow = if (engine.brakeInput) 1.0f else 0.60f
            drawMesh(playerTailLights, px, py, 0f, totalYaw, 0f, engine.carRollAngle, tailGlow, tailGlow, tailGlow, emissive = 1f)
            drawMesh(playerHeadLights, px, py, 0f, totalYaw, 0f, engine.carRollAngle, 1f, 1f, 1f, emissive = 1f)
            drawCarWheels(px, py, 0f, totalYaw, engine.steerVisualAngle, 0.88f, 1.30f, engine.wheelSpinAngle)
            if (engine.isNitroActive) {
                val flicker = 0.85f + 0.30f * sin(totalTimeSec * 45f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, px, py, 0f)
                Matrix.rotateM(modelMatrix, 0, totalYaw, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, engine.carRollAngle, 0f, 0f, 1f)
                Matrix.scaleM(modelMatrix, 0, 1f, 1f, flicker)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
                GLES20.glUniform3f(shader.uTintColorLoc, 1f, 1f, 1f)
                GLES20.glUniform1f(shader.uEmissiveLoc, 1f)
                nitroFlameMesh.draw(shader)
            }
        }

        // 10. Particles
        for (pt in engine.particles) {
            val relZ = pt.z - pZ
            if (relZ < -12f || relZ > 150f) continue
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            GLES20.glUniform1f(shader.uAlphaLoc, alpha * 0.85f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pt.x, pt.y, -relZ)
            Matrix.scaleM(modelMatrix, 0, pt.size, pt.size, pt.size)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
            GLES20.glUniform3f(shader.uTintColorLoc, pt.r, pt.g, pt.b)
            GLES20.glUniform1f(shader.uEmissiveLoc, 0.85f)
            particleCube.draw(shader)
        }
        GLES20.glUniform1f(shader.uAlphaLoc, 1f)
    }

    private fun buildAndDrawRoad(pZ: Float) {
        roadDynamicMesh.reset()
        val segLen = 5f
        val startIdx = floor((pZ - 15f) / segLen).toInt()
        val numSegs = 46

        for (i in 0 until numSegs) {
            val z0 = (startIdx + i) * segLen
            val z1 = z0 + segLen
            val x0 = engine.trackCenterX(z0); val y0 = engine.trackHeightY(z0); val rz0 = -(z0 - pZ)
            val x1 = engine.trackCenterX(z1); val y1 = engine.trackHeightY(z1); val rz1 = -(z1 - pZ)

            // Ground flanks
            roadDynamicMesh.addQuad(
                x0 - 90f, y0 - 0.14f, rz0, x0 - 6.9f, y0 - 0.04f, rz0,
                x1 - 6.9f, y1 - 0.04f, rz1, x1 - 90f, y1 - 0.14f, rz1,
                0f, 1f, 0f, track.groundRgb[0], track.groundRgb[1], track.groundRgb[2],
            )
            roadDynamicMesh.addQuad(
                x0 + 6.9f, y0 - 0.04f, rz0, x0 + 90f, y0 - 0.14f, rz0,
                x1 + 90f, y1 - 0.14f, rz1, x1 + 6.9f, y1 - 0.04f, rz1,
                0f, 1f, 0f, track.groundRgb[0], track.groundRgb[1], track.groundRgb[2],
            )

            // Shoulders
            roadDynamicMesh.addQuad(
                x0 - 7.8f, y0 - 0.02f, rz0, x0 - 6.4f, y0, rz0,
                x1 - 6.4f, y1, rz1, x1 - 7.8f, y1 - 0.02f, rz1,
                0f, 1f, 0f, track.shoulderRgb[0], track.shoulderRgb[1], track.shoulderRgb[2],
            )
            roadDynamicMesh.addQuad(
                x0 + 6.4f, y0, rz0, x0 + 7.8f, y0 - 0.02f, rz0,
                x1 + 7.8f, y1 - 0.02f, rz1, x1 + 6.4f, y1, rz1,
                0f, 1f, 0f, track.shoulderRgb[0], track.shoulderRgb[1], track.shoulderRgb[2],
            )

            // Main asphalt
            roadDynamicMesh.addQuad(
                x0 - 6.4f, y0, rz0, x0 + 6.4f, y0, rz0,
                x1 + 6.4f, y1, rz1, x1 - 6.4f, y1, rz1,
                0f, 1f, 0f, track.roadRgb[0], track.roadRgb[1], track.roadRgb[2],
            )

            // Alternating racing curbs
            val curbColor = if ((startIdx + i) % 2 == 0) track.curbPrimaryRgb else track.curbSecondaryRgb
            roadDynamicMesh.addQuad(
                x0 - 6.85f, y0 + 0.06f, rz0, x0 - 6.35f, y0 + 0.02f, rz0,
                x1 - 6.35f, y1 + 0.02f, rz1, x1 - 6.85f, y1 + 0.06f, rz1,
                0f, 1f, 0f, curbColor[0], curbColor[1], curbColor[2],
            )
            roadDynamicMesh.addQuad(
                x0 + 6.35f, y0 + 0.02f, rz0, x0 + 6.85f, y0 + 0.06f, rz0,
                x1 + 6.85f, y1 + 0.06f, rz1, x1 + 6.35f, y1 + 0.02f, rz1,
                0f, 1f, 0f, curbColor[0], curbColor[1], curbColor[2],
            )

            // Center double stripe + dashed outer lane lines
            roadDynamicMesh.addQuad(
                x0 - 0.14f, y0 + 0.025f, rz0, x0 - 0.04f, y0 + 0.025f, rz0,
                x1 - 0.04f, y1 + 0.025f, rz1, x1 - 0.14f, y1 + 0.025f, rz1,
                0f, 1f, 0f, track.stripeRgb[0], track.stripeRgb[1], track.stripeRgb[2],
            )
            roadDynamicMesh.addQuad(
                x0 + 0.04f, y0 + 0.025f, rz0, x0 + 0.14f, y0 + 0.025f, rz0,
                x1 + 0.14f, y1 + 0.025f, rz1, x1 + 0.04f, y1 + 0.025f, rz1,
                0f, 1f, 0f, track.stripeRgb[0], track.stripeRgb[1], track.stripeRgb[2],
            )
            if ((startIdx + i) % 2 == 0) {
                for (laneLineX in floatArrayOf(-3.2f, 3.2f)) {
                    roadDynamicMesh.addQuad(
                        x0 + laneLineX - 0.09f, y0 + 0.025f, rz0, x0 + laneLineX + 0.09f, y0 + 0.025f, rz0,
                        x1 + laneLineX + 0.09f, y1 + 0.025f, rz1, x1 + laneLineX - 0.09f, y1 + 0.025f, rz1,
                        0f, 1f, 0f, 0.92f, 0.95f, 1.0f,
                    )
                }
            }
        }

        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, identityMatrix, 0)
        GLES20.glUniform3f(shader.uTintColorLoc, 1f, 1f, 1f)
        GLES20.glUniform1f(shader.uEmissiveLoc, 0f)
        roadDynamicMesh.draw(shader)
    }

    private fun drawSceneryProps(pZ: Float) {
        val spacing = 22f
        val firstIdx = floor((pZ - 10f) / spacing).toInt()
        for (i in 0..10) {
            val idx = firstIdx + i
            val z = idx * spacing
            val relZ = z - pZ
            if (relZ < -10f || relZ > 220f) continue
            val cx = engine.trackCenterX(z)
            val cy = engine.trackHeightY(z)
            val offset = if (track.sceneryStyle == SceneryStyle.NEON_PYLON) 8.4f else 11.2f
            val emissive = if (track.sceneryStyle == SceneryStyle.NEON_PYLON) 0.40f else 0f
            drawMesh(sceneryMesh, cx - offset, cy, -relZ, 0f, 0f, 0f, 1f, 1f, 1f, emissive)
            drawMesh(sceneryMesh, cx + offset, cy, -relZ, 180f, 0f, 0f, 1f, 1f, 1f, emissive)
        }
    }

    private fun drawCarWheels(
        cx: Float,
        cy: Float,
        cz: Float,
        carYaw: Float,
        frontSteer: Float,
        halfTrackX: Float,
        axleZ: Float,
        spinAngle: Float,
    ) {
        val offsets = arrayOf(
            floatArrayOf(-halfTrackX, 0.36f, -axleZ, frontSteer),
            floatArrayOf(halfTrackX, 0.36f, -axleZ, frontSteer),
            floatArrayOf(-halfTrackX, 0.36f, axleZ, 0f),
            floatArrayOf(halfTrackX, 0.36f, axleZ, 0f),
        )
        for (w in offsets) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, cx, cy, cz)
            Matrix.rotateM(modelMatrix, 0, carYaw, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, w[0], w[1], w[2])
            if (w[3] != 0f) Matrix.rotateM(modelMatrix, 0, w[3], 0f, 1f, 0f)
            if (spinAngle != 0f) Matrix.rotateM(modelMatrix, 0, -spinAngle * 10f, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

            GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
            GLES20.glUniform3f(shader.uTintColorLoc, 1f, 1f, 1f)
            GLES20.glUniform1f(shader.uEmissiveLoc, 0f)
            wheelMesh.draw(shader)
        }
    }

    private fun drawMesh(
        mesh: StaticMesh,
        x: Float,
        y: Float,
        z: Float,
        rotY: Float,
        rotX: Float,
        rotZ: Float,
        r: Float,
        g: Float,
        b: Float,
        emissive: Float,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(shader.uTintColorLoc, r, g, b)
        GLES20.glUniform1f(shader.uEmissiveLoc, emissive)
        mesh.draw(shader)
    }
}

package com.example.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class StaticMesh(val buffer: FloatBuffer, val vertexCount: Int) {
    fun draw(shader: ShaderProgram) {
        buffer.position(0)
        GLES20.glVertexAttribPointer(
            shader.aPositionLoc,
            3,
            GLES20.GL_FLOAT,
            false,
            ShaderProgram.STRIDE_BYTES,
            buffer,
        )
        GLES20.glEnableVertexAttribArray(shader.aPositionLoc)

        buffer.position(3)
        GLES20.glVertexAttribPointer(
            shader.aNormalLoc,
            3,
            GLES20.GL_FLOAT,
            false,
            ShaderProgram.STRIDE_BYTES,
            buffer,
        )
        GLES20.glEnableVertexAttribArray(shader.aNormalLoc)

        buffer.position(6)
        GLES20.glVertexAttribPointer(
            shader.aColorLoc,
            3,
            GLES20.GL_FLOAT,
            false,
            ShaderProgram.STRIDE_BYTES,
            buffer,
        )
        GLES20.glEnableVertexAttribArray(shader.aColorLoc)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

class DynamicMesh(maxVertices: Int) {
    private val floatArray = FloatArray(maxVertices * ShaderProgram.FLOATS_PER_VERTEX)
    private val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(floatArray.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private var count = 0

    fun reset() {
        count = 0
    }

    fun addVertex(
        x: Float,
        y: Float,
        z: Float,
        nx: Float,
        ny: Float,
        nz: Float,
        r: Float,
        g: Float,
        b: Float,
    ) {
        val base = count * ShaderProgram.FLOATS_PER_VERTEX
        if (base + ShaderProgram.FLOATS_PER_VERTEX > floatArray.size) return
        floatArray[base] = x
        floatArray[base + 1] = y
        floatArray[base + 2] = z
        floatArray[base + 3] = nx
        floatArray[base + 4] = ny
        floatArray[base + 5] = nz
        floatArray[base + 6] = r
        floatArray[base + 7] = g
        floatArray[base + 8] = b
        count++
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
    ) {
        addVertex(x0, y0, z0, nx, ny, nz, r, g, b)
        addVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        addVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        addVertex(x0, y0, z0, nx, ny, nz, r, g, b)
        addVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    fun draw(shader: ShaderProgram) {
        if (count == 0) return
        buffer.position(0)
        buffer.put(floatArray, 0, count * ShaderProgram.FLOATS_PER_VERTEX)

        buffer.position(0)
        GLES20.glVertexAttribPointer(
            shader.aPositionLoc,
            3,
            GLES20.GL_FLOAT,
            false,
            ShaderProgram.STRIDE_BYTES,
            buffer,
        )
        GLES20.glEnableVertexAttribArray(shader.aPositionLoc)

        buffer.position(3)
        GLES20.glVertexAttribPointer(
            shader.aNormalLoc,
            3,
            GLES20.GL_FLOAT,
            false,
            ShaderProgram.STRIDE_BYTES,
            buffer,
        )
        GLES20.glEnableVertexAttribArray(shader.aNormalLoc)

        buffer.position(6)
        GLES20.glVertexAttribPointer(
            shader.aColorLoc,
            3,
            GLES20.GL_FLOAT,
            false,
            ShaderProgram.STRIDE_BYTES,
            buffer,
        )
        GLES20.glEnableVertexAttribArray(shader.aColorLoc)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count)
    }
}

object MeshBuilder {
    private class Builder {
        val data = ArrayList<Float>(1024)

        fun vertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
            data.add(x); data.add(y); data.add(z)
            data.add(nx); data.add(ny); data.add(nz)
            data.add(r); data.add(g); data.add(b)
        }

        fun tri(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            r: Float, g: Float, b: Float,
        ) {
            val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
            val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= len; ny /= len; nz /= len
            vertex(x0, y0, z0, nx, ny, nz, r, g, b)
            vertex(x1, y1, z1, nx, ny, nz, r, g, b)
            vertex(x2, y2, z2, nx, ny, nz, r, g, b)
        }

        fun quad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            r: Float, g: Float, b: Float,
        ) {
            tri(x0, y0, z0, x1, y1, z1, x2, y2, z2, r, g, b)
            tri(x0, y0, z0, x2, y2, z2, x3, y3, z3, r, g, b)
        }

        fun box(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
            val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
            val x0 = cx - hx; val x1 = cx + hx
            val y0 = cy - hy; val y1 = cy + hy
            val z0 = cz - hz; val z1 = cz + hz
            // Front (+Z), Back (-Z), Top (+Y), Bottom (-Y), Right (+X), Left (-X)
            quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b)
            quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b)
            quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b)
            quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b)
            quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b)
            quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b)
        }

        fun taperedBox(
            cx: Float, cy: Float, cz: Float,
            botW: Float, botL: Float,
            topW: Float, topL: Float,
            h: Float,
            topZOffset: Float,
            r: Float, g: Float, b: Float,
        ) {
            val y0 = cy - h * 0.5f
            val y1 = cy + h * 0.5f
            val bx0 = cx - botW * 0.5f; val bx1 = cx + botW * 0.5f
            val bz0 = cz - botL * 0.5f; val bz1 = cz + botL * 0.5f
            val tx0 = cx - topW * 0.5f; val tx1 = cx + topW * 0.5f
            val tz0 = cz + topZOffset - topL * 0.5f; val tz1 = cz + topZOffset + topL * 0.5f

            quad(bx0, y0, bz1, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz1, r, g, b)
            quad(bx1, y0, bz0, bx0, y0, bz0, tx0, y1, tz0, tx1, y1, tz0, r, g, b)
            quad(tx0, y1, tz1, tx1, y1, tz1, tx1, y1, tz0, tx0, y1, tz0, r, g, b)
            quad(bx0, y0, bz0, bx1, y0, bz0, bx1, y0, bz1, bx0, y0, bz1, r, g, b)
            quad(bx1, y0, bz1, bx1, y0, bz0, tx1, y1, tz0, tx1, y1, tz1, r, g, b)
            quad(bx0, y0, bz0, bx0, y0, bz1, tx0, y1, tz1, tx0, y1, tz0, r, g, b)
        }

        fun wheelCylinder(radius: Float, width: Float, segments: Int, tireRgb: FloatArray, rimRgb: FloatArray) {
            val hx = width * 0.5f
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * (Math.PI.toFloat() * 2f)
                val a1 = ((i + 1).toFloat() / segments) * (Math.PI.toFloat() * 2f)
                val y0 = cos(a0) * radius; val z0 = sin(a0) * radius
                val y1 = cos(a1) * radius; val z1 = sin(a1) * radius
                // Tire tread
                quad(-hx, y0, z0, hx, y0, z0, hx, y1, z1, -hx, y1, z1, tireRgb[0], tireRgb[1], tireRgb[2])
                // Side caps with alternating rim spoke shading
                val spoke = if (i % 2 == 0) 1.0f else 0.65f
                tri(hx, 0f, 0f, hx, y1, z1, hx, y0, z0, rimRgb[0] * spoke, rimRgb[1] * spoke, rimRgb[2] * spoke)
                tri(-hx, 0f, 0f, -hx, y0, z0, -hx, y1, z1, rimRgb[0] * spoke, rimRgb[1] * spoke, rimRgb[2] * spoke)
            }
        }

        fun coneZ(cx: Float, cy: Float, zBase: Float, zTip: Float, radius: Float, segments: Int, r: Float, g: Float, b: Float) {
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * (Math.PI.toFloat() * 2f)
                val a1 = ((i + 1).toFloat() / segments) * (Math.PI.toFloat() * 2f)
                val x0 = cx + cos(a0) * radius; val y0 = cy + sin(a0) * radius
                val x1 = cx + cos(a1) * radius; val y1 = cy + sin(a1) * radius
                tri(x0, y0, zBase, x1, y1, zBase, cx, cy, zTip, r, g, b)
            }
        }

        fun coneY(cx: Float, yBase: Float, yTip: Float, cz: Float, radius: Float, segments: Int, r: Float, g: Float, b: Float) {
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * (Math.PI.toFloat() * 2f)
                val a1 = ((i + 1).toFloat() / segments) * (Math.PI.toFloat() * 2f)
                val x0 = cx + cos(a0) * radius; val z0 = cz + sin(a0) * radius
                val x1 = cx + cos(a1) * radius; val z1 = cz + sin(a1) * radius
                tri(x0, yBase, z0, x1, yBase, z1, cx, yTip, cz, r, g, b)
            }
        }

        fun build(): StaticMesh {
            val arr = FloatArray(data.size) { data[it] }
            val buf = ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            buf.put(arr)
            buf.position(0)
            return StaticMesh(buf, arr.size / ShaderProgram.FLOATS_PER_VERTEX)
        }
    }

    fun createSkyQuad(topRgb: FloatArray, horizonRgb: FloatArray): StaticMesh {
        val b = Builder()
        // Clip-space full-screen quad (-1..1), z=0.999
        b.vertex(-1f, -1f, 0.999f, 0f, 1f, 0f, horizonRgb[0], horizonRgb[1], horizonRgb[2])
        b.vertex(1f, -1f, 0.999f, 0f, 1f, 0f, horizonRgb[0], horizonRgb[1], horizonRgb[2])
        b.vertex(1f, 1f, 0.999f, 0f, 1f, 0f, topRgb[0], topRgb[1], topRgb[2])
        b.vertex(-1f, -1f, 0.999f, 0f, 1f, 0f, horizonRgb[0], horizonRgb[1], horizonRgb[2])
        b.vertex(1f, 1f, 0.999f, 0f, 1f, 0f, topRgb[0], topRgb[1], topRgb[2])
        b.vertex(-1f, 1f, 0.999f, 0f, 1f, 0f, topRgb[0], topRgb[1], topRgb[2])
        return b.build()
    }

    // Player sports car painted body (white-ish base so uTintColor tints cleanly!)
    fun createPlayerCarBody(): StaticMesh {
        val b = Builder()
        // Main lower fuselage (front is -Z, rear is +Z)
        b.taperedBox(0f, 0.45f, 0f, 1.92f, 4.10f, 1.76f, 3.85f, 0.42f, 0.05f, 1.0f, 1.0f, 1.0f)
        // Hood slope forward
        b.taperedBox(0f, 0.56f, -1.25f, 1.72f, 1.45f, 1.50f, 1.15f, 0.18f, 0.12f, 0.96f, 0.96f, 0.96f)
        // Rear deck & fenders
        b.box(0f, 0.68f, 1.35f, 1.78f, 0.24f, 1.15f, 0.94f, 0.94f, 0.94f)
        // GT Spoiler wing blade
        b.box(0f, 1.04f, 1.88f, 1.88f, 0.07f, 0.34f, 0.92f, 0.92f, 0.92f)
        return b.build()
    }

    // Player car dark cockpit glass, carbon splitters, spoiler struts
    fun createPlayerCarTrim(): StaticMesh {
        val b = Builder()
        // Sloped cockpit canopy (dark tinted glass)
        b.taperedBox(0f, 0.86f, 0.15f, 1.44f, 2.05f, 1.10f, 1.25f, 0.44f, 0.15f, 0.10f, 0.14f, 0.22f)
        // Front carbon splitter
        b.box(0f, 0.23f, -2.02f, 1.96f, 0.08f, 0.26f, 0.08f, 0.09f, 0.12f)
        // Side skirts
        b.box(-0.96f, 0.25f, 0.05f, 0.12f, 0.12f, 2.65f, 0.10f, 0.11f, 0.15f)
        b.box(0.96f, 0.25f, 0.05f, 0.12f, 0.12f, 2.65f, 0.10f, 0.11f, 0.15f)
        // Rear diffuser
        b.box(0f, 0.26f, 2.04f, 1.65f, 0.18f, 0.18f, 0.08f, 0.09f, 0.12f)
        // Spoiler struts
        b.box(-0.55f, 0.88f, 1.82f, 0.08f, 0.30f, 0.16f, 0.12f, 0.14f, 0.18f)
        b.box(0.55f, 0.88f, 1.82f, 0.08f, 0.30f, 0.16f, 0.12f, 0.14f, 0.18f)
        return b.build()
    }

    fun createPlayerTailLights(): StaticMesh {
        val b = Builder()
        b.box(-0.62f, 0.56f, 2.04f, 0.44f, 0.12f, 0.08f, 1.0f, 0.14f, 0.22f)
        b.box(0.62f, 0.56f, 2.04f, 0.44f, 0.12f, 0.08f, 1.0f, 0.14f, 0.22f)
        return b.build()
    }

    fun createPlayerHeadLights(): StaticMesh {
        val b = Builder()
        b.box(-0.64f, 0.48f, -2.02f, 0.38f, 0.10f, 0.08f, 0.72f, 0.96f, 1.0f)
        b.box(0.64f, 0.48f, -2.02f, 0.38f, 0.10f, 0.08f, 0.72f, 0.96f, 1.0f)
        return b.build()
    }

    fun createWheelMesh(): StaticMesh {
        val b = Builder()
        b.wheelCylinder(0.36f, 0.28f, 12, floatArrayOf(0.08f, 0.09f, 0.11f), floatArrayOf(0.75f, 0.80f, 0.88f))
        return b.build()
    }

    fun createNitroFlameMesh(): StaticMesh {
        val b = Builder()
        b.coneZ(-0.42f, 0.32f, 2.10f, 3.55f, 0.16f, 8, 0.15f, 0.92f, 1.0f)
        b.coneZ(0.42f, 0.32f, 2.10f, 3.55f, 0.16f, 8, 0.15f, 0.92f, 1.0f)
        return b.build()
    }

    fun createTrafficBody(isVan: Boolean): StaticMesh {
        val b = Builder()
        if (isVan) {
            b.taperedBox(0f, 0.78f, 0f, 2.12f, 4.75f, 1.92f, 4.35f, 1.18f, 0.15f, 1.0f, 1.0f, 1.0f)
        } else {
            b.taperedBox(0f, 0.48f, 0f, 1.88f, 4.10f, 1.72f, 3.80f, 0.48f, 0.0f, 1.0f, 1.0f, 1.0f)
            b.taperedBox(0f, 0.88f, 0.18f, 1.56f, 2.15f, 1.26f, 1.48f, 0.42f, 0.05f, 0.92f, 0.92f, 0.92f)
        }
        return b.build()
    }

    fun createTrafficTrim(isVan: Boolean): StaticMesh {
        val b = Builder()
        if (isVan) {
            // Windshield & rear red lights
            b.box(0f, 1.05f, -2.22f, 1.72f, 0.48f, 0.12f, 0.10f, 0.14f, 0.22f)
            b.box(-0.72f, 0.62f, 2.38f, 0.32f, 0.18f, 0.08f, 1.0f, 0.15f, 0.15f)
            b.box(0.72f, 0.62f, 2.38f, 0.32f, 0.18f, 0.08f, 1.0f, 0.15f, 0.15f)
        } else {
            b.box(0f, 0.88f, -0.78f, 1.32f, 0.32f, 0.22f, 0.10f, 0.14f, 0.22f)
            b.box(-0.62f, 0.56f, 2.06f, 0.36f, 0.12f, 0.08f, 1.0f, 0.15f, 0.15f)
            b.box(0.62f, 0.56f, 2.06f, 0.36f, 0.12f, 0.08f, 1.0f, 0.15f, 0.15f)
        }
        return b.build()
    }

    fun createCoinMesh(): StaticMesh {
        val b = Builder()
        val segs = 10
        val r = 0.62f
        val thick = 0.16f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (Math.PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / segs) * (Math.PI.toFloat() * 2f)
            val x0 = cos(a0) * r; val y0 = sin(a0) * r
            val x1 = cos(a1) * r; val y1 = sin(a1) * r
            b.quad(x0, y0, -thick, x0, y0, thick, x1, y1, thick, x1, y1, -thick, 0.92f, 0.68f, 0.06f)
            b.tri(0f, 0f, thick, x0, y0, thick, x1, y1, thick, 1.0f, 0.84f, 0.18f)
            b.tri(0f, 0f, -thick, x1, y1, -thick, x0, y0, -thick, 1.0f, 0.84f, 0.18f)
        }
        return b.build()
    }

    fun createBoostPadMesh(): StaticMesh {
        val b = Builder()
        b.box(0f, 0.04f, 0f, 2.3f, 0.06f, 4.6f, 0.0f, 0.92f, 1.0f)
        b.box(0f, 0.07f, -0.9f, 1.6f, 0.04f, 0.6f, 0.90f, 1.0f, 1.0f)
        b.box(0f, 0.07f, 0.6f, 1.6f, 0.04f, 0.6f, 0.90f, 1.0f, 1.0f)
        return b.build()
    }

    fun createCheckpointArchMesh(): StaticMesh {
        val b = Builder()
        // Left & right pillars outside curbs
        b.box(-7.5f, 3.0f, 0f, 0.8f, 6.0f, 0.8f, 0.16f, 0.22f, 0.34f)
        b.box(7.5f, 3.0f, 0f, 0.8f, 6.0f, 0.8f, 0.16f, 0.22f, 0.34f)
        // Top glowing crossbar
        b.box(0f, 5.8f, 0f, 15.8f, 0.85f, 0.95f, 0.0f, 0.94f, 0.68f)
        return b.build()
    }

    fun createNeonPylonMesh(poleRgb: FloatArray, glowRgb: FloatArray): StaticMesh {
        val b = Builder()
        b.box(0f, 2.6f, 0f, 0.24f, 5.2f, 0.24f, poleRgb[0], poleRgb[1], poleRgb[2])
        b.box(0f, 5.2f, 0f, 0.85f, 0.22f, 0.55f, glowRgb[0], glowRgb[1], glowRgb[2])
        return b.build()
    }

    fun createCanyonPillarMesh(rockRgb: FloatArray, capRgb: FloatArray): StaticMesh {
        val b = Builder()
        b.taperedBox(0f, 3.2f, 0f, 3.2f, 3.2f, 2.0f, 2.0f, 6.4f, 0f, rockRgb[0], rockRgb[1], rockRgb[2])
        b.taperedBox(0f, 7.2f, 0f, 2.2f, 2.2f, 1.4f, 1.4f, 1.6f, 0f, capRgb[0], capRgb[1], capRgb[2])
        return b.build()
    }

    fun createAlpinePineMesh(foliageRgb: FloatArray, snowRgb: FloatArray): StaticMesh {
        val b = Builder()
        b.box(0f, 0.9f, 0f, 0.45f, 1.8f, 0.45f, 0.30f, 0.18f, 0.10f)
        b.coneY(0f, 1.6f, 4.4f, 0f, 1.55f, 7, foliageRgb[0], foliageRgb[1], foliageRgb[2])
        b.coneY(0f, 3.2f, 5.8f, 0f, 1.15f, 7, foliageRgb[0] * 1.15f, foliageRgb[1] * 1.15f, foliageRgb[2] * 1.15f)
        b.coneY(0f, 4.6f, 6.5f, 0f, 0.70f, 7, snowRgb[0], snowRgb[1], snowRgb[2])
        return b.build()
    }

    fun createUnitCubeMesh(r: Float = 1f, g: Float = 1f, bColor: Float = 1f): StaticMesh {
        val b = Builder()
        b.box(0f, 0f, 0f, 1f, 1f, 1f, r, g, bColor)
        return b.build()
    }
}

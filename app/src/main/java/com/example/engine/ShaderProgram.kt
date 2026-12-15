package com.example.engine

import android.opengl.GLES20

class ShaderProgram {
    val programId: Int

    val aPositionLoc: Int
    val aNormalLoc: Int
    val aColorLoc: Int

    val uMvpMatrixLoc: Int
    val uModelMatrixLoc: Int
    val uLightDirLoc: Int
    val uFogColorLoc: Int
    val uFogDensityLoc: Int
    val uEmissiveLoc: Int
    val uTintColorLoc: Int
    val uAlphaLoc: Int

    init {
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vertexShader)
        GLES20.glAttachShader(programId, fragmentShader)
        GLES20.glLinkProgram(programId)

        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(programId)
            GLES20.glDeleteProgram(programId)
            throw RuntimeException("OpenGL shader link failed: $log")
        }

        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)

        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
        aColorLoc = GLES20.glGetAttribLocation(programId, "aColor")

        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrixLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uLightDirLoc = GLES20.glGetUniformLocation(programId, "uLightDir")
        uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensityLoc = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
        uTintColorLoc = GLES20.glGetUniformLocation(programId, "uTintColor")
        uAlphaLoc = GLES20.glGetUniformLocation(programId, "uAlpha")
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile error: $log")
        }
        return shader
    }

    companion object {
        const val FLOATS_PER_VERTEX = 9
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4

        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vDepth;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vec4 clipPos = uMvpMatrix * vec4(aPosition, 1.0);
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                vColor = aColor;
                vDepth = clipPos.w;
                gl_Position = clipPos;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uEmissive;
            uniform vec3 uTintColor;
            uniform float uAlpha;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vDepth;
            void main() {
                vec3 baseColor = vColor * uTintColor;
                vec3 norm = normalize(vNormal);
                float diff = max(dot(norm, normalize(uLightDir)), 0.0);
                float hemi = 0.5 + 0.5 * norm.y;
                vec3 litColor = baseColor * (0.38 + 0.24 * hemi + 0.55 * diff);
                vec3 surfaceColor = mix(litColor, baseColor, uEmissive);
                float fogFactor = 1.0 - exp(-pow(max(vDepth, 0.0) * uFogDensity, 2.0));
                fogFactor = clamp(fogFactor, 0.0, 1.0);
                vec3 finalColor = mix(surfaceColor, uFogColor, fogFactor * (1.0 - uEmissive * 0.45));
                gl_FragColor = vec4(finalColor, uAlpha);
            }
        """
    }
}

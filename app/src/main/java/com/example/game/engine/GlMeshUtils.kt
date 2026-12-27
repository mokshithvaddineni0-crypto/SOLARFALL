package com.example.game.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class GlMesh(
    val vertexBuffer: FloatBuffer,
    val normalBuffer: FloatBuffer,
    val vertexCount: Int
)

object GlMeshUtils {
    const val VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vNormal = normalize(mat3(uModelMatrix) * aNormal);
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """

    const val FRAGMENT_SHADER = """
        precision mediump float;
        uniform vec3 uColor;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uCameraPos;
        uniform float uEmissive;
        uniform float uRimStrength;
        uniform float uAlpha;
        uniform float uSpecular;
        varying vec3 vWorldPos;
        varying vec3 vNormal;

        void main() {
            vec3 n = normalize(vNormal);
            vec3 l = normalize(uSunDir);
            vec3 v = normalize(uCameraPos - vWorldPos);
            float ndl = max(dot(n, l), 0.0);

            // Hemisphere sky/ground ambient GI approximation
            float hemi = n.y * 0.5 + 0.5;
            vec3 ambient = mix(uFogColor * 0.42, uSkyColor * 0.62, hemi);

            // Blinn-Phong specular highlight
            vec3 h = normalize(l + v);
            float spec = pow(max(dot(n, h), 0.0), 28.0) * uSpecular;

            // Fresnel rim lighting for cinematic AAA silhouette readability
            float rim = pow(1.0 - max(dot(n, v), 0.0), 3.0) * uRimStrength;

            vec3 lit = uColor * (ambient + uSunColor * ndl * 0.92) +
                       uSunColor * spec * 0.45 +
                       mix(uSkyColor, uSunColor, 0.35) * rim * 0.55;
            lit = mix(lit, uColor * 1.45, uEmissive);

            // Exponential atmospheric distance fog
            float dist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.45)), 0.0, 1.0);
            vec3 finalColor = mix(lit, uFogColor, fogFactor * (1.0 - uEmissive * 0.65));

            gl_FragColor = vec4(finalColor, uAlpha);
        }
    """

    fun createProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun toBuffer(arr: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(arr.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(arr)
                position(0)
            }

    fun buildCube(): GlMesh {
        val p = floatArrayOf(
            // Front
            -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f,
            -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
            // Back
            0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f,
            0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f,
            // Left
            -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
            -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f,
            // Right
            0.5f, -0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f,
            0.5f, -0.5f, 0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f,
            // Top
            -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f,
            -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f,
            // Bottom
            -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f,
            -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f
        )
        val n = floatArrayOf(
            0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f,
            0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f,
            -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f,
            1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f,
            0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f,
            0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f
        )
        return GlMesh(toBuffer(p), toBuffer(n), 36)
    }

    fun buildOpenCylinder(segments: Int = 24): GlMesh {
        val verts = FloatArray(segments * 6 * 3)
        val norms = FloatArray(segments * 6 * 3)
        var vi = 0
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val x0 = cos(a0)
            val z0 = sin(a0)
            val x1 = cos(a1)
            val z1 = sin(a1)

            fun push(x: Float, y: Float, z: Float, nx: Float, nz: Float) {
                verts[vi] = x; verts[vi + 1] = y; verts[vi + 2] = z
                norms[vi] = nx; norms[vi + 1] = 0f; norms[vi + 2] = nz
                vi += 3
            }
            push(x0, -0.5f, z0, x0, z0)
            push(x1, -0.5f, z1, x1, z1)
            push(x1, 0.5f, z1, x1, z1)
            push(x0, -0.5f, z0, x0, z0)
            push(x1, 0.5f, z1, x1, z1)
            push(x0, 0.5f, z0, x0, z0)
        }
        return GlMesh(toBuffer(verts), toBuffer(norms), segments * 6)
    }

    fun buildDisc(segments: Int = 24): GlMesh {
        val verts = FloatArray(segments * 3 * 3)
        val norms = FloatArray(segments * 3 * 3)
        var vi = 0
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            verts[vi] = 0f; verts[vi + 1] = 0f; verts[vi + 2] = 0f
            norms[vi] = 0f; norms[vi + 1] = 1f; norms[vi + 2] = 0f
            vi += 3
            verts[vi] = cos(a0); verts[vi + 1] = 0f; verts[vi + 2] = sin(a0)
            norms[vi] = 0f; norms[vi + 1] = 1f; norms[vi + 2] = 0f
            vi += 3
            verts[vi] = cos(a1); verts[vi + 1] = 0f; verts[vi + 2] = sin(a1)
            norms[vi] = 0f; norms[vi + 1] = 1f; norms[vi + 2] = 0f
            vi += 3
        }
        return GlMesh(toBuffer(verts), toBuffer(norms), segments * 3)
    }
}

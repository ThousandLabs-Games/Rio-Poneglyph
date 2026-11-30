package com.thousandlabs.rioponeglyph.lecteur

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.Effect
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.Contrast
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram

/**
 * Amélioration de l'image pendant la lecture, calculée par la puce graphique :
 * renforcement des contours (masque flou 3 × 3) et léger contraste.
 * Le fichier n'est jamais modifié : on peut l'activer ou la désactiver à tout moment.
 */
@UnstableApi
object AmeliorationVideo {

    /** Effets à appliquer ; la force du renforcement s'adapte à la définition de la vidéo (plus forte en 360p qu'en 1080p). */
    fun effets(): List<Effect> = listOf(Nettete(), Contrast(0.06f))

    private fun forcePour(definition: Int): Float = when {
        definition <= 400 -> 0.9f
        definition <= 600 -> 0.7f
        definition <= 800 -> 0.5f
        else -> 0.35f
    }

    private class Nettete : GlEffect {
        override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram = ProgrammeNettete(useHdr)
    }

    private class ProgrammeNettete(useHdr: Boolean) : BaseGlShaderProgram(useHdr, 1) {
        private var force = 0.5f
        private val programme: GlProgram
        private var largeur = 1
        private var hauteur = 1

        init {
            programme = try {
                GlProgram(VERTEX, FRAGMENT)
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e)
            }
            programme.setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
        }

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            largeur = inputWidth.coerceAtLeast(1)
            hauteur = inputHeight.coerceAtLeast(1)
            // Définition : le plus petit côté (une vidéo verticale 720 × 1280 est une vidéo « 720p »).
            force = forcePour(minOf(largeur, hauteur))
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                programme.use()
                programme.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
                programme.setFloatsUniform("uTexel", floatArrayOf(1f / largeur, 1f / hauteur))
                programme.setFloatUniform("uForce", force)
                programme.bindAttributesAndUniforms()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e, presentationTimeUs)
            }
        }

        override fun release() {
            super.release()
            try {
                programme.delete()
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e)
            }
        }
    }

    private const val VERTEX = """
attribute vec4 aFramePosition;
varying vec2 vTexCoord;
void main() {
  gl_Position = aFramePosition;
  vTexCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
}
"""

    private const val FRAGMENT = """
precision mediump float;
uniform sampler2D uTexSampler;
uniform vec2 uTexel;
uniform float uForce;
varying vec2 vTexCoord;
void main() {
  vec4 c = texture2D(uTexSampler, vTexCoord);
  vec3 s = c.rgb;
  s += texture2D(uTexSampler, vTexCoord + vec2(-uTexel.x, -uTexel.y)).rgb;
  s += texture2D(uTexSampler, vTexCoord + vec2(0.0, -uTexel.y)).rgb;
  s += texture2D(uTexSampler, vTexCoord + vec2(uTexel.x, -uTexel.y)).rgb;
  s += texture2D(uTexSampler, vTexCoord + vec2(-uTexel.x, 0.0)).rgb;
  s += texture2D(uTexSampler, vTexCoord + vec2(uTexel.x, 0.0)).rgb;
  s += texture2D(uTexSampler, vTexCoord + vec2(-uTexel.x, uTexel.y)).rgb;
  s += texture2D(uTexSampler, vTexCoord + vec2(0.0, uTexel.y)).rgb;
  s += texture2D(uTexSampler, vTexCoord + vec2(uTexel.x, uTexel.y)).rgb;
  vec3 flou = s / 9.0;
  vec3 r = c.rgb + uForce * (c.rgb - flou);
  gl_FragColor = vec4(clamp(r, 0.0, 1.0), c.a);
}
"""
}

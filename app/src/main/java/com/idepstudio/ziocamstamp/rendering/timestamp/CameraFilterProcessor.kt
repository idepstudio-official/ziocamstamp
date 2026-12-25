package com.idepstudio.ziocamstamp.rendering.timestamp

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import com.idepstudio.ziocamstamp.domain.model.CameraFilterOption
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Full-HD crisp photo filter & natural selfie beauty processor.
 * - BEAUTY: Ultra-subtle micro-blemish skin smoothing (strictly low-contrast skin pixels only,
 *   never blurring eyes, hair, eyelashes, or overall photo sharpness) + clean warm radiance.
 * - CLEAN_BRIGHT: Crisp bright clarity boost (zero blur!).
 * - WARM_FILM: Editorial warm color grade.
 * - MONO: High-contrast Leica-style monochrome.
 */
@Singleton
class CameraFilterProcessor @Inject constructor() {

    fun applyInPlace(bitmap: Bitmap, filter: CameraFilterOption) {
        when (filter) {
            CameraFilterOption.NONE -> return
            CameraFilterOption.BEAUTY -> applyCrispNaturalBeauty(bitmap)
            CameraFilterOption.CLEAN_BRIGHT -> applyColorMatrix(bitmap, cleanBrightMatrix())
            CameraFilterOption.WARM_FILM -> applyColorMatrix(bitmap, warmFilmMatrix())
            CameraFilterOption.MONO -> applyColorMatrix(bitmap, monoMatrix())
        }
    }

    private fun applyColorMatrix(target: Bitmap, matrix: ColorMatrix) {
        val copy = target.copy(Bitmap.Config.ARGB_8888, false)
        try {
            val canvas = Canvas(target)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(matrix)
            }
            canvas.drawBitmap(copy, 0f, 0f, paint)
        } finally {
            copy.recycle()
        }
    }

    /**
     * High-detail skin retouch:
     * Uses a tight radius low-frequency pass (w/40) and blends at most 26% ONLY where local
     * luminance variance is small (skin pores/minor blemishes), preserving 100% of sharp edges.
     */
    private fun applyCrispNaturalBeauty(target: Bitmap) {
        val w = target.width
        val h = target.height
        val downW = (w / 42).coerceAtLeast(48)
        val downH = (h / 42).coerceAtLeast(48)

        val tiny = Bitmap.createScaledBitmap(target, downW, downH, true)
        val soft = Bitmap.createScaledBitmap(tiny, w, h, true)
        tiny.recycle()

        try {
            val rowOrig = IntArray(w)
            val rowSoft = IntArray(w)
            for (y in 0 until h) {
                target.getPixels(rowOrig, 0, w, 0, y, w, 1)
                soft.getPixels(rowSoft, 0, w, 0, y, w, 1)
                for (x in 0 until w) {
                    val p = rowOrig[x]
                    val r = (p shr 16) and 0xFF
                    val g = (p shr 8) and 0xFF
                    val b = p and 0xFF

                    val isSkin = r > 80 && g > 42 && b > 26 &&
                        r > g && r > b &&
                        (r - b) > 15 && (r - g) > 6

                    if (isSkin) {
                        val sp = rowSoft[x]
                        val sr = (sp shr 16) and 0xFF
                        val sg = (sp shr 8) and 0xFF
                        val sb = sp and 0xFF

                        val diff = (abs(r - sr) + abs(g - sg) + abs(b - sb)) / 3
                        val blend = when {
                            diff < 14 -> 0.26f
                            diff < 24 -> 0.14f
                            else -> 0.0f
                        }

                        val nr = ((r * (1f - blend) + sr * blend) * 1.03f + 3f).toInt().coerceIn(0, 255)
                        val ng = ((g * (1f - blend) + sg * blend) * 1.025f + 2f).toInt().coerceIn(0, 255)
                        val nb = ((b * (1f - blend) + sb * blend) * 1.02f + 2f).toInt().coerceIn(0, 255)
                        rowOrig[x] = Color.argb(255, nr, ng, nb)
                    }
                }
                target.setPixels(rowOrig, 0, w, 0, y, w, 1)
            }
        } finally {
            soft.recycle()
        }
    }

    private fun cleanBrightMatrix(): ColorMatrix = ColorMatrix(
        floatArrayOf(
            1.05f, 0f, 0f, 0f, 6f,
            0f, 1.05f, 0f, 0f, 6f,
            0f, 0f, 1.06f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f
        )
    )

    private fun warmFilmMatrix(): ColorMatrix = ColorMatrix(
        floatArrayOf(
            1.08f, 0.02f, 0f, 0f, 5f,
            0f, 1.03f, 0f, 0f, 2f,
            0f, 0f, 0.92f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f
        )
    )

    private fun monoMatrix(): ColorMatrix = ColorMatrix().apply {
        setSaturation(0f)
        val contrast = ColorMatrix(
            floatArrayOf(
                1.12f, 0f, 0f, 0f, -10f,
                0f, 1.12f, 0f, 0f, -10f,
                0f, 0f, 1.12f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        postConcat(contrast)
    }

    companion object {
        fun colorMatrixValuesForLivePreview(filter: CameraFilterOption): FloatArray? = when (filter) {
            CameraFilterOption.NONE -> null
            CameraFilterOption.BEAUTY -> floatArrayOf(
                1.03f, 0f, 0f, 0f, 5f,
                0f, 1.02f, 0f, 0f, 4f,
                0f, 0f, 1.01f, 0f, 3f,
                0f, 0f, 0f, 1f, 0f
            )
            CameraFilterOption.CLEAN_BRIGHT -> floatArrayOf(
                1.05f, 0f, 0f, 0f, 6f,
                0f, 1.05f, 0f, 0f, 6f,
                0f, 0f, 1.06f, 0f, 8f,
                0f, 0f, 0f, 1f, 0f
            )
            CameraFilterOption.WARM_FILM -> floatArrayOf(
                1.08f, 0.02f, 0f, 0f, 5f,
                0f, 1.03f, 0f, 0f, 2f,
                0f, 0f, 0.92f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f
            )
            CameraFilterOption.MONO -> floatArrayOf(
                0.33f, 0.59f, 0.11f, 0f, -8f,
                0.33f, 0.59f, 0.11f, 0f, -8f,
                0.33f, 0.59f, 0.11f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f
            )
        }
    }
}

package com.pico.tracepaper.graphics

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import com.pico.tracepaper.model.LineTint
import com.pico.tracepaper.model.TraceFilterMode
import kotlin.math.abs
import kotlin.math.sqrt

object TraceImageProcessor {
    private const val MAX_DIM = 1024

    fun normalizeBitmap(source: Bitmap, maxDim: Int = MAX_DIM): Bitmap {
        val w = source.width
        val h = source.height
        val maxSide = maxOf(w, h)
        if (maxSide <= maxDim && source.config == Bitmap.Config.ARGB_8888) {
            return source
        }
        val scale = if (maxSide > maxDim) maxDim.toFloat() / maxSide else 1f
        val nw = (w * scale).toInt().coerceAtLeast(1)
        val nh = (h * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, nw, nh, true)
        return if (scaled.config == Bitmap.Config.ARGB_8888) {
            scaled
        } else {
            scaled.copy(Bitmap.Config.ARGB_8888, false)
        }
    }

    fun process(
        source: Bitmap,
        filterMode: TraceFilterMode,
        edgeThreshold: Float,
        contrast: Float,
        lineTint: LineTint,
        transparentWhite: Boolean,
        mirrorH: Boolean,
        mirrorV: Boolean,
    ): Bitmap {
        val base = if (mirrorH || mirrorV) {
            val matrix = Matrix().apply {
                preScale(if (mirrorH) -1f else 1f, if (mirrorV) -1f else 1f)
            }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }

        val w = base.width
        val h = base.height
        val pixels = IntArray(w * h)
        base.getPixels(pixels, 0, w, 0, 0, w, h)

        val out = IntArray(w * h)
        val useTint = lineTint != LineTint.ORIGINAL
        val tintR = Color.red(lineTint.argb)
        val tintG = Color.green(lineTint.argb)
        val tintB = Color.blue(lineTint.argb)

        when (filterMode) {
            TraceFilterMode.ORIGINAL -> {
                for (i in pixels.indices) {
                    val p = pixels[i]
                    val a = Color.alpha(p)
                    val r = applyContrast(Color.red(p), contrast)
                    val g = applyContrast(Color.green(p), contrast)
                    val b = applyContrast(Color.blue(p), contrast)
                    if (transparentWhite) {
                        val lum = (0.299f * r + 0.587f * g + 0.114f * b)
                        if (lum > 235f) {
                            out[i] = Color.TRANSPARENT
                            continue
                        }
                    }
                    out[i] = Color.argb(a, r, g, b)
                }
            }

            TraceFilterMode.GRAYSCALE -> {
                for (i in pixels.indices) {
                    val p = pixels[i]
                    val a = Color.alpha(p)
                    val lum = luminance(p)
                    val v = applyContrast(lum.toInt(), contrast)
                    if (transparentWhite && v > 235) {
                        out[i] = Color.TRANSPARENT
                    } else if (useTint) {
                        val strength = 255 - v
                        out[i] = if (transparentWhite) {
                            Color.argb((strength * a) / 255, tintR, tintG, tintB)
                        } else {
                            Color.argb(a, blend(255, tintR, strength), blend(255, tintG, strength), blend(255, tintB, strength))
                        }
                    } else {
                        out[i] = Color.argb(a, v, v, v)
                    }
                }
            }

            TraceFilterMode.INVERT -> {
                for (i in pixels.indices) {
                    val p = pixels[i]
                    val a = Color.alpha(p)
                    val r = 255 - applyContrast(Color.red(p), contrast)
                    val g = 255 - applyContrast(Color.green(p), contrast)
                    val b = 255 - applyContrast(Color.blue(p), contrast)
                    if (transparentWhite) {
                        val lum = (0.299f * r + 0.587f * g + 0.114f * b)
                        if (lum < 25f) {
                            out[i] = Color.TRANSPARENT
                            continue
                        }
                    }
                    if (useTint) {
                        val strength = (0.299f * r + 0.587f * g + 0.114f * b).toInt().coerceIn(0, 255)
                        out[i] = Color.argb(if (transparentWhite) (strength * a) / 255 else a, tintR, tintG, tintB)
                    } else {
                        out[i] = Color.argb(a, r, g, b)
                    }
                }
            }

            TraceFilterMode.INK_BW -> {
                val threshold = (edgeThreshold * 255f).toInt().coerceIn(15, 240)
                val cutoff = (255 - threshold).coerceIn(20, 235)
                for (i in pixels.indices) {
                    val p = pixels[i]
                    val a = Color.alpha(p)
                    val v = applyContrast(luminance(p).toInt(), contrast)
                    val isInk = v < cutoff
                    out[i] = when {
                        isInk && useTint -> Color.argb(a, tintR, tintG, tintB)
                        isInk -> Color.argb(a, 15, 18, 24)
                        transparentWhite -> Color.TRANSPARENT
                        else -> Color.argb(a, 255, 255, 255)
                    }
                }
            }

            TraceFilterMode.LINE_ART -> {
                val gray = FloatArray(w * h)
                for (i in pixels.indices) {
                    gray[i] = applyContrast(luminance(pixels[i]).toInt(), contrast).toFloat()
                }
                // Sobel threshold mapped from user slider [0.05..0.60]
                val low = (edgeThreshold.coerceIn(0.05f, 0.70f) * 260f)
                val high = low + 75f

                for (y in 0 until h) {
                    val ym = (y - 1).coerceAtLeast(0) * w
                    val yc = y * w
                    val yp = (y + 1).coerceAtMost(h - 1) * w
                    for (x in 0 until w) {
                        val xm = (x - 1).coerceAtLeast(0)
                        val xp = (x + 1).coerceAtMost(w - 1)

                        val p00 = gray[ym + xm]
                        val p01 = gray[ym + x]
                        val p02 = gray[ym + xp]
                        val p10 = gray[yc + xm]
                        val p12 = gray[yc + xp]
                        val p20 = gray[yp + xm]
                        val p21 = gray[yp + x]
                        val p22 = gray[yp + xp]

                        val gx = -p00 + p02 - 2f * p10 + 2f * p12 - p20 + p22
                        val gy = -p00 - 2f * p01 - p02 + p20 + 2f * p21 + p22
                        val mag = sqrt(gx * gx + gy * gy)

                        // Also keep very crisp dark strokes from pre-drawn line-art templates
                        val darkInk = (255f - gray[yc + x]) * 0.85f
                        val combined = maxOf(mag, if (darkInk > 155f) darkInk else 0f)

                        val edgeAlpha = when {
                            combined <= low -> 0f
                            combined >= high -> 1f
                            else -> (combined - low) / (high - low)
                        }

                        val idx = yc + x
                        if (edgeAlpha <= 0.02f) {
                            out[idx] = if (transparentWhite) Color.TRANSPARENT else Color.WHITE
                        } else {
                            val r = if (useTint) tintR else 16
                            val g = if (useTint) tintG else 20
                            val b = if (useTint) tintB else 28
                            if (transparentWhite) {
                                out[idx] = Color.argb((edgeAlpha * 255f).toInt().coerceIn(0, 255), r, g, b)
                            } else {
                                val k = (edgeAlpha * 255f).toInt().coerceIn(0, 255)
                                out[idx] = Color.argb(
                                    255,
                                    blend(255, r, k),
                                    blend(255, g, k),
                                    blend(255, b, k),
                                )
                            }
                        }
                    }
                }
            }
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(out, 0, w, 0, 0, w, h)
        if (base !== source) {
            base.recycle()
        }
        return result
    }

    private fun luminance(color: Int): Float {
        return 0.299f * Color.red(color) + 0.587f * Color.green(color) + 0.114f * Color.blue(color)
    }

    private fun applyContrast(channel: Int, contrast: Float): Int {
        return (((channel - 128) * contrast) + 128f).toInt().coerceIn(0, 255)
    }

    private fun blend(bg: Int, fg: Int, strength0to255: Int): Int {
        val t = abs(strength0to255).coerceIn(0, 255)
        return (bg * (255 - t) + fg * t) / 255
    }
}

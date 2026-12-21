package com.pico.tracepaper.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.pico.tracepaper.model.TraceTemplate
import kotlin.math.cos
import kotlin.math.sin

object TraceTemplates {
    val all: List<TraceTemplate> = listOf(
        TraceTemplate(id = "shiba", name = "柴犬线稿", category = "动物"),
        TraceTemplate(id = "rose", name = "玫瑰枝叶", category = "植物"),
        TraceTemplate(id = "sakura", name = "樱花折枝", category = "植物"),
        TraceTemplate(id = "butterfly", name = "凤蝶标本", category = "自然"),
        TraceTemplate(id = "pavilion", name = "古典拱门", category = "建筑"),
        TraceTemplate(id = "latte", name = "咖啡拉花", category = "静物"),
        TraceTemplate(id = "still_life", name = "几何静物", category = "素描"),
        TraceTemplate(id = "portrait", name = "人物比例", category = "结构"),
    )

    fun render(templateId: String): Bitmap {
        val size = 900
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 22, 28)
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fine = Paint(ink).apply { strokeWidth = 3f; color = Color.rgb(65, 75, 88) }
        val guide = Paint(ink).apply {
            strokeWidth = 2.5f
            color = Color.rgb(130, 145, 165)
            pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
        }
        val fillInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 22, 28)
            style = Paint.Style.FILL
        }

        when (templateId) {
            "shiba" -> drawShiba(canvas, size.toFloat(), ink, fine, fillInk)
            "rose" -> drawRose(canvas, size.toFloat(), ink, fine)
            "sakura" -> drawSakura(canvas, size.toFloat(), ink, fine)
            "butterfly" -> drawButterfly(canvas, size.toFloat(), ink, fine)
            "pavilion" -> drawPavilion(canvas, size.toFloat(), ink, fine)
            "latte" -> drawLatte(canvas, size.toFloat(), ink, fine)
            "still_life" -> drawStillLife(canvas, size.toFloat(), ink, fine, guide)
            "portrait" -> drawPortraitGuide(canvas, size.toFloat(), ink, fine, guide)
            else -> drawShiba(canvas, size.toFloat(), ink, fine, fillInk)
        }
        return bmp
    }

    private fun drawShiba(c: Canvas, s: Float, ink: Paint, fine: Paint, fill: Paint) {
        val cx = s * 0.5f
        val cy = s * 0.53f
        // Left & right ears
        val leftEar = Path().apply {
            moveTo(cx - 175f, cy - 115f)
            quadTo(cx - 210f, cy - 280f, cx - 125f, cy - 295f)
            quadTo(cx - 65f, cy - 245f, cx - 60f, cy - 175f)
        }
        val rightEar = Path().apply {
            moveTo(cx + 175f, cy - 115f)
            quadTo(cx + 210f, cy - 280f, cx + 125f, cy - 295f)
            quadTo(cx + 65f, cy - 245f, cx + 60f, cy - 175f)
        }
        c.drawPath(leftEar, ink)
        c.drawPath(rightEar, ink)

        // Inner ears
        c.drawPath(Path().apply {
            moveTo(cx - 150f, cy - 140f)
            quadTo(cx - 172f, cy - 235f, cx - 125f, cy - 250f)
            quadTo(cx - 90f, cy - 215f, cx - 86f, cy - 165f)
        }, fine)
        c.drawPath(Path().apply {
            moveTo(cx + 150f, cy - 140f)
            quadTo(cx + 172f, cy - 235f, cx + 125f, cy - 250f)
            quadTo(cx + 90f, cy - 215f, cx + 86f, cy - 165f)
        }, fine)

        // Head contour (fluffy cheeks)
        val head = Path().apply {
            moveTo(cx - 65f, cy - 175f)
            quadTo(cx, cy - 195f, cx + 65f, cy - 175f)
            moveTo(cx - 175f, cy - 115f)
            cubicTo(cx - 240f, cy - 20f, cx - 265f, cy + 70f, cx - 180f, cy + 130f)
            quadTo(cx - 90f, cy + 185f, cx, cy + 185f)
            quadTo(cx + 90f, cy + 185f, cx + 180f, cy + 130f)
            cubicTo(cx + 265f, cy + 70f, cx + 240f, cy - 20f, cx + 175f, cy - 115f)
        }
        c.drawPath(head, ink)

        // Fur markings (urajiro cheeks)
        c.drawPath(Path().apply {
            moveTo(cx - 175f, cy + 120f)
            quadTo(cx - 125f, cy + 45f, cx - 65f, cy + 15f)
            quadTo(cx, cy - 5f, cx + 65f, cy + 15f)
            quadTo(cx + 125f, cy + 45f, cx + 175f, cy + 120f)
        }, fine)

        // Eyebrow beans
        c.drawOval(RectF(cx - 102f, cy - 92f, cx - 58f, cy - 66f), fine)
        c.drawOval(RectF(cx + 58f, cy - 92f, cx + 102f, cy - 66f), fine)

        // Eyes
        c.drawCircle(cx - 88f, cy - 16f, 20f, fill)
        c.drawCircle(cx + 88f, cy - 16f, 20f, fill)
        val white = Paint(fill).apply { color = Color.WHITE }
        c.drawCircle(cx - 94f, cy - 22f, 6f, white)
        c.drawCircle(cx + 82f, cy - 22f, 6f, white)

        // Snout & nose
        c.drawOval(RectF(cx - 34f, cy + 20f, cx + 34f, cy + 62f), fill)
        c.drawOval(RectF(cx - 16f, cy + 26f, cx + 2f, cy + 36f), white)
        // Mouth
        c.drawLine(cx, cy + 60f, cx, cy + 92f, ink)
        c.drawPath(Path().apply {
            moveTo(cx - 58f, cy + 88f)
            quadTo(cx - 28f, cy + 125f, cx, cy + 92f)
            quadTo(cx + 28f, cy + 125f, cx + 58f, cy + 88f)
        }, ink)

        // Collar & bell
        c.drawPath(Path().apply {
            moveTo(cx - 140f, cy + 165f)
            quadTo(cx, cy + 235f, cx + 140f, cy + 165f)
        }, ink)
        c.drawPath(Path().apply {
            moveTo(cx - 125f, cy + 205f)
            quadTo(cx, cy + 265f, cx + 125f, cy + 205f)
        }, ink)
        c.drawCircle(cx, cy + 255f, 28f, ink)
        c.drawLine(cx - 24f, cy + 255f, cx + 24f, cy + 255f, fine)
        c.drawCircle(cx, cy + 268f, 6f, fill)

        // Shoulders
        c.drawPath(Path().apply {
            moveTo(cx - 140f, cy + 195f)
            quadTo(cx - 195f, cy + 265f, cx - 210f, cy + 335f)
            moveTo(cx + 140f, cy + 195f)
            quadTo(cx + 195f, cy + 265f, cx + 210f, cy + 335f)
        }, ink)
    }

    private fun drawRose(c: Canvas, s: Float, ink: Paint, fine: Paint) {
        val cx = s * 0.50f
        val cy = s * 0.34f
        // Spiral center
        val spiral = Path().apply {
            moveTo(cx, cy)
            for (i in 1..60) {
                val t = i * 0.28f
                val r = i * 1.15f
                lineTo(cx + cos(t) * r, cy + sin(t) * r * 0.9f)
            }
        }
        c.drawPath(spiral, ink)

        // Outer petals (layered arcs)
        val petalAngles = listOf(0f, 72f, 144f, 216f, 288f)
        for (layer in 0..2) {
            val baseR = 80f + layer * 48f
            val offset = layer * 36f
            for (a in petalAngles) {
                val rad = Math.toRadians((a + offset).toDouble()).toFloat()
                val p1x = cx + cos(rad - 0.55f) * baseR
                val p1y = cy + sin(rad - 0.55f) * baseR * 0.88f
                val c1x = cx + cos(rad) * (baseR + 58f)
                val c1y = cy + sin(rad) * (baseR + 58f) * 0.88f
                val p2x = cx + cos(rad + 0.55f) * baseR
                val p2y = cy + sin(rad + 0.55f) * baseR * 0.88f
                val p = Path().apply {
                    moveTo(p1x, p1y)
                    quadTo(c1x, c1y, p2x, p2y)
                }
                c.drawPath(p, if (layer == 2) ink else fine)
            }
        }

        // Stem
        c.drawPath(Path().apply {
            moveTo(cx - 10f, cy + 165f)
            cubicTo(cx - 35f, s * 0.62f, cx + 25f, s * 0.72f, cx - 20f, s * 0.92f)
            moveTo(cx + 12f, cy + 165f)
            cubicTo(cx - 12f, s * 0.62f, cx + 48f, s * 0.72f, cx + 5f, s * 0.92f)
        }, ink)

        // Left leaf
        drawLeaf(c, cx - 25f, s * 0.64f, cx - 230f, s * 0.56f, -1f, ink, fine)
        drawLeaf(c, cx - 10f, s * 0.78f, cx - 180f, s * 0.76f, -1f, ink, fine)
        // Right leaf
        drawLeaf(c, cx + 20f, s * 0.70f, cx + 235f, s * 0.62f, 1f, ink, fine)
    }

    private fun drawLeaf(
        c: Canvas,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        dir: Float,
        ink: Paint,
        fine: Paint,
    ) {
        val mx = (x0 + x1) * 0.5f
        val my = (y0 + y1) * 0.5f
        val leaf = Path().apply {
            moveTo(x0, y0)
            quadTo(mx, my - 70f, x1, y1)
            quadTo(mx, my + 70f, x0, y0)
        }
        c.drawPath(leaf, ink)
        c.drawLine(x0, y0, x1, y1, fine)
        for (i in 1..4) {
            val t = i / 5f
            val vx = x0 + (x1 - x0) * t
            val vy = y0 + (y1 - y0) * t
            c.drawLine(vx, vy, vx + dir * 24f, vy - 28f, fine)
            c.drawLine(vx, vy, vx + dir * 22f, vy + 26f, fine)
        }
    }

    private fun drawSakura(c: Canvas, s: Float, ink: Paint, fine: Paint) {
        // Diagonal branch
        c.drawPath(Path().apply {
            moveTo(s * 0.06f, s * 0.78f)
            cubicTo(s * 0.30f, s * 0.56f, s * 0.62f, s * 0.44f, s * 0.94f, s * 0.18f)
        }, ink)
        c.drawPath(Path().apply {
            moveTo(s * 0.34f, s * 0.55f)
            quadTo(s * 0.44f, s * 0.32f, s * 0.58f, s * 0.14f)
        }, ink)
        c.drawPath(Path().apply {
            moveTo(s * 0.56f, s * 0.46f)
            quadTo(s * 0.72f, s * 0.60f, s * 0.86f, s * 0.66f)
        }, fine)

        drawBlossom(c, s * 0.36f, s * 0.52f, 88f, ink, fine)
        drawBlossom(c, s * 0.56f, s * 0.25f, 70f, ink, fine)
        drawBlossom(c, s * 0.72f, s * 0.42f, 96f, ink, fine)
        drawBlossom(c, s * 0.79f, s * 0.62f, 58f, ink, fine)
        drawBlossom(c, s * 0.20f, s * 0.68f, 54f, ink, fine)

        // Falling petals
        for ((px, py, rot) in listOf(
            Triple(s * 0.22f, s * 0.26f, 25f),
            Triple(s * 0.80f, s * 0.20f, -40f),
            Triple(s * 0.44f, s * 0.80f, 15f),
        )) {
            c.save()
            c.translate(px, py)
            c.rotate(rot)
            c.drawPath(Path().apply {
                moveTo(0f, -26f)
                quadTo(20f, -2f, 0f, 24f)
                quadTo(-20f, -2f, 0f, -26f)
            }, fine)
            c.restore()
        }
    }

    private fun drawBlossom(c: Canvas, cx: Float, cy: Float, r: Float, ink: Paint, fine: Paint) {
        for (i in 0 until 5) {
            c.save()
            c.translate(cx, cy)
            c.rotate(i * 72f - 18f)
            val p = Path().apply {
                moveTo(0f, -r * 0.14f)
                cubicTo(-r * 0.44f, -r * 0.46f, -r * 0.34f, -r, -r * 0.08f, -r * 0.94f)
                lineTo(0f, -r * 0.80f)
                lineTo(r * 0.08f, -r * 0.94f)
                cubicTo(r * 0.34f, -r, r * 0.44f, -r * 0.46f, 0f, -r * 0.14f)
            }
            c.drawPath(p, ink)
            c.restore()
        }
        c.drawCircle(cx, cy, r * 0.14f, fine)
        for (i in 0 until 8) {
            val a = i * (Math.PI * 2 / 8)
            c.drawLine(
                cx,
                cy,
                cx + (cos(a) * r * 0.34f).toFloat(),
                cy + (sin(a) * r * 0.34f).toFloat(),
                fine,
            )
            c.drawCircle(
                cx + (cos(a) * r * 0.36f).toFloat(),
                cy + (sin(a) * r * 0.36f).toFloat(),
                3.5f,
                fine,
            )
        }
    }

    private fun drawButterfly(c: Canvas, s: Float, ink: Paint, fine: Paint) {
        val cx = s * 0.5f
        val cy = s * 0.48f
        // Body
        c.drawOval(RectF(cx - 14f, cy - 120f, cx + 14f, cy + 165f), ink)
        c.drawCircle(cx, cy - 142f, 20f, ink)
        // Antennae
        c.drawPath(Path().apply {
            moveTo(cx - 8f, cy - 160f)
            quadTo(cx - 58f, cy - 265f, cx - 108f, cy - 270f)
            moveTo(cx + 8f, cy - 160f)
            quadTo(cx + 58f, cy - 265f, cx + 108f, cy - 270f)
        }, ink)

        for (dir in listOf(-1f, 1f)) {
            // Upper wing
            val upper = Path().apply {
                moveTo(cx + dir * 14f, cy - 60f)
                cubicTo(
                    cx + dir * 150f,
                    cy - 280f,
                    cx + dir * 365f,
                    cy - 255f,
                    cx + dir * 340f,
                    cy - 70f,
                )
                cubicTo(
                    cx + dir * 315f,
                    cy + 28f,
                    cx + dir * 140f,
                    cy + 40f,
                    cx + dir * 14f,
                    cy + 12f,
                )
            }
            c.drawPath(upper, ink)
            // Wing veins
            c.drawLine(cx + dir * 14f, cy - 35f, cx + dir * 270f, cy - 150f, fine)
            c.drawLine(cx + dir * 14f, cy - 20f, cx + dir * 300f, cy - 65f, fine)
            c.drawLine(cx + dir * 14f, cy - 5f, cx + dir * 250f, cy + 2f, fine)
            // Wing spots
            c.drawCircle(cx + dir * 265f, cy - 115f, 16f, fine)
            c.drawCircle(cx + dir * 225f, cy - 165f, 12f, fine)

            // Lower wing
            val lower = Path().apply {
                moveTo(cx + dir * 14f, cy + 16f)
                cubicTo(
                    cx + dir * 195f,
                    cy + 25f,
                    cx + dir * 265f,
                    cy + 135f,
                    cx + dir * 170f,
                    cy + 240f,
                )
                lineTo(cx + dir * 185f, cy + 315f)
                lineTo(cx + dir * 125f, cy + 258f)
                cubicTo(
                    cx + dir * 70f,
                    cy + 270f,
                    cx + dir * 20f,
                    cy + 200f,
                    cx + dir * 14f,
                    cy + 115f,
                )
            }
            c.drawPath(lower, ink)
            c.drawCircle(cx + dir * 130f, cy + 150f, 22f, fine)
        }
    }

    private fun drawPavilion(c: Canvas, s: Float, ink: Paint, fine: Paint) {
        val cx = s * 0.5f
        // Ground & steps
        c.drawRect(s * 0.12f, s * 0.78f, s * 0.88f, s * 0.83f, ink)
        c.drawRect(s * 0.16f, s * 0.73f, s * 0.84f, s * 0.78f, ink)
        // Outer facade
        c.drawRect(s * 0.20f, s * 0.22f, s * 0.80f, s * 0.73f, ink)
        // Pediment roof
        c.drawPath(Path().apply {
            moveTo(s * 0.14f, s * 0.22f)
            lineTo(cx, s * 0.08f)
            lineTo(s * 0.86f, s * 0.22f)
            close()
        }, ink)
        c.drawPath(Path().apply {
            moveTo(s * 0.22f, s * 0.20f)
            lineTo(cx, s * 0.115f)
            lineTo(s * 0.78f, s * 0.20f)
            close()
        }, fine)

        // Central arch
        val archRect = RectF(s * 0.34f, s * 0.32f, s * 0.66f, s * 0.64f)
        c.drawArc(archRect, 180f, 180f, false, ink)
        c.drawLine(s * 0.34f, s * 0.48f, s * 0.34f, s * 0.73f, ink)
        c.drawLine(s * 0.66f, s * 0.48f, s * 0.66f, s * 0.73f, ink)
        // Inner arch
        val inner = RectF(s * 0.37f, s * 0.35f, s * 0.63f, s * 0.61f)
        c.drawArc(inner, 180f, 180f, false, fine)
        c.drawLine(s * 0.37f, s * 0.48f, s * 0.37f, s * 0.73f, fine)
        c.drawLine(s * 0.63f, s * 0.48f, s * 0.63f, s * 0.73f, fine)
        // Keystone
        c.drawRect(cx - 18f, s * 0.29f, cx + 18f, s * 0.36f, ink)

        // Side columns
        for (x in listOf(s * 0.24f, s * 0.70f)) {
            c.drawRect(x, s * 0.26f, x + s * 0.06f, s * 0.73f, ink)
            c.drawLine(x + s * 0.02f, s * 0.28f, x + s * 0.02f, s * 0.71f, fine)
            c.drawLine(x + s * 0.04f, s * 0.28f, x + s * 0.04f, s * 0.71f, fine)
            c.drawRect(x - 10f, s * 0.24f, x + s * 0.06f + 10f, s * 0.265f, ink)
        }
    }

    private fun drawLatte(c: Canvas, s: Float, ink: Paint, fine: Paint) {
        val cx = s * 0.48f
        val cy = s * 0.56f
        // Saucer
        c.drawOval(RectF(cx - 260f, cy + 120f, cx + 260f, cy + 225f), ink)
        c.drawOval(RectF(cx - 165f, cy + 140f, cx + 165f, cy + 195f), fine)
        // Cup body
        c.drawPath(Path().apply {
            moveTo(cx - 185f, cy - 80f)
            cubicTo(cx - 185f, cy + 125f, cx - 100f, cy + 175f, cx, cy + 175f)
            cubicTo(cx + 100f, cy + 175f, cx + 185f, cy + 125f, cx + 185f, cy - 80f)
        }, ink)
        // Handle
        c.drawPath(Path().apply {
            moveTo(cx + 180f, cy - 35f)
            cubicTo(cx + 295f, cy - 45f, cx + 295f, cy + 100f, cx + 150f, cy + 105f)
        }, ink)
        c.drawPath(Path().apply {
            moveTo(cx + 175f, cy - 5f)
            cubicTo(cx + 250f, cy - 10f, cx + 250f, cy + 72f, cx + 162f, cy + 75f)
        }, fine)
        // Rim
        c.drawOval(RectF(cx - 185f, cy - 135f, cx + 185f, cy - 25f), ink)
        c.drawOval(RectF(cx - 165f, cy - 122f, cx + 165f, cy - 38f), fine)
        // Latte art heart
        c.drawPath(Path().apply {
            moveTo(cx, cy - 52f)
            cubicTo(cx - 65f, cy - 80f, cx - 52f, cy - 114f, cx, cy - 92f)
            cubicTo(cx + 52f, cy - 114f, cx + 65f, cy - 80f, cx, cy - 52f)
        }, fine)
        // Steam curls
        for (dx in listOf(-75f, 0f, 75f)) {
            c.drawPath(Path().apply {
                moveTo(cx + dx, cy - 175f)
                cubicTo(cx + dx - 38f, cy - 235f, cx + dx + 38f, cy - 290f, cx + dx, cy - 355f)
            }, fine)
        }
    }

    private fun drawStillLife(c: Canvas, s: Float, ink: Paint, fine: Paint, guide: Paint) {
        // Horizon line
        c.drawLine(s * 0.08f, s * 0.62f, s * 0.92f, s * 0.62f, guide)
        // Cylinder
        c.drawOval(RectF(s * 0.16f, s * 0.22f, s * 0.42f, s * 0.30f), ink)
        c.drawLine(s * 0.16f, s * 0.26f, s * 0.16f, s * 0.68f, ink)
        c.drawLine(s * 0.42f, s * 0.26f, s * 0.42f, s * 0.68f, ink)
        c.drawArc(RectF(s * 0.16f, s * 0.64f, s * 0.42f, s * 0.72f), 0f, 180f, false, ink)
        c.drawArc(RectF(s * 0.16f, s * 0.64f, s * 0.42f, s * 0.72f), 180f, 180f, false, guide)

        // Cube
        val cube = Path().apply {
            moveTo(s * 0.46f, s * 0.42f)
            lineTo(s * 0.68f, s * 0.34f)
            lineTo(s * 0.84f, s * 0.44f)
            lineTo(s * 0.62f, s * 0.53f)
            close()
        }
        c.drawPath(cube, ink)
        c.drawLine(s * 0.46f, s * 0.42f, s * 0.46f, s * 0.68f, ink)
        c.drawLine(s * 0.62f, s * 0.53f, s * 0.62f, s * 0.79f, ink)
        c.drawLine(s * 0.84f, s * 0.44f, s * 0.84f, s * 0.69f, ink)
        c.drawLine(s * 0.46f, s * 0.68f, s * 0.62f, s * 0.79f, ink)
        c.drawLine(s * 0.62f, s * 0.79f, s * 0.84f, s * 0.69f, ink)

        // Sphere
        val spCx = s * 0.44f
        val spCy = s * 0.70f
        val spR = s * 0.135f
        c.drawCircle(spCx, spCy, spR, ink)
        // Terminator ellipse
        c.drawArc(RectF(spCx - spR * 0.5f, spCy - spR, spCx + spR * 0.7f, spCy + spR), -70f, 160f, false, guide)
        // Shadow ellipse
        c.drawOval(RectF(spCx + 20f, spCy + spR - 26f, spCx + spR + 130f, spCy + spR + 24f), fine)
        // Light arrow
        c.drawLine(s * 0.14f, s * 0.12f, s * 0.25f, s * 0.20f, fine)
        c.drawLine(s * 0.25f, s * 0.20f, s * 0.22f, s * 0.15f, fine)
        c.drawLine(s * 0.25f, s * 0.20f, s * 0.20f, s * 0.20f, fine)
    }

    private fun drawPortraitGuide(c: Canvas, s: Float, ink: Paint, fine: Paint, guide: Paint) {
        val cx = s * 0.5f
        val cy = s * 0.42f
        val r = s * 0.24f
        // Cranium sphere
        c.drawCircle(cx, cy, r, ink)
        // Side planes
        c.drawOval(RectF(cx - r * 0.72f, cy - r * 0.72f, cx + r * 0.72f, cy + r * 0.72f), guide)
        // Vertical centerline
        c.drawLine(cx, cy - r - 40f, cx, cy + r * 1.65f, guide)
        // Horizontal thirds: hairline, brow, nose, chin
        val hairline = cy - r * 0.65f
        val brow = cy
        val nose = cy + r * 0.65f
        val chin = cy + r * 1.32f
        for (y in listOf(hairline, brow, nose, chin)) {
            c.drawLine(cx - r * 1.15f, y, cx + r * 1.15f, y, guide)
        }
        // Jawline
        c.drawPath(Path().apply {
            moveTo(cx - r * 0.96f, cy + r * 0.18f)
            lineTo(cx - r * 0.80f, nose + r * 0.18f)
            quadTo(cx - r * 0.48f, chin - r * 0.04f, cx, chin)
            quadTo(cx + r * 0.48f, chin - r * 0.04f, cx + r * 0.80f, nose + r * 0.18f)
            lineTo(cx + r * 0.96f, cy + r * 0.18f)
        }, ink)
        // Eyes guide
        c.drawOval(RectF(cx - 108f, brow + 26f, cx - 36f, brow + 54f), fine)
        c.drawOval(RectF(cx + 36f, brow + 26f, cx + 108f, brow + 54f), fine)
        // Nose wedge
        c.drawLine(cx, brow + 18f, cx - 18f, nose, fine)
        c.drawLine(cx, brow + 18f, cx + 18f, nose, fine)
        c.drawLine(cx - 28f, nose, cx + 28f, nose, fine)
        // Mouth
        val mouthY = nose + (chin - nose) * 0.38f
        c.drawLine(cx - 52f, mouthY, cx + 52f, mouthY, fine)
        // Ears
        c.drawArc(RectF(cx - r - 28f, brow, cx - r + 18f, nose), 90f, 180f, false, ink)
        c.drawArc(RectF(cx + r - 18f, brow, cx + r + 28f, nose), -90f, 180f, false, ink)
        // Neck
        c.drawLine(cx - r * 0.48f, chin - 48f, cx - r * 0.56f, s * 0.92f, ink)
        c.drawLine(cx + r * 0.48f, chin - 48f, cx + r * 0.56f, s * 0.92f, ink)
    }
}

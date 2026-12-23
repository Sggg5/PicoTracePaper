package com.pico.tracepaper.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import com.pico.tracepaper.model.CopybookRenderMode
import com.pico.tracepaper.model.CopybookStyle
import com.pico.tracepaper.model.CoupletColorScheme
import com.pico.tracepaper.model.CoupletPart
import com.pico.tracepaper.model.CoupletPreset

object CoupletRenderer {
    val presets: List<CoupletPreset> = listOf(
        CoupletPreset("spring_return", "春回大地", "春回大地千山秀", "日暖神州万物荣", "春回大地"),
        CoupletPreset("wish_true", "万事如意", "天增岁月人增寿", "春满乾坤福满门", "万事如意"),
        CoupletPreset("peace_year", "岁岁平安", "一帆风顺吉星照", "万事如意福临门", "岁岁平安"),
        CoupletPreset("new_year", "吉星高照", "瑞雪迎春辞旧岁", "金风送暖贺新年", "吉星高照"),
        CoupletPreset("harmony", "阖家欢乐", "和顺一门有百福", "平安二字值千金", "阖家欢乐"),
        CoupletPreset("bright_future", "前程似锦", "山河壮丽春光好", "岁月峥嵘气象新", "前程似锦"),
    )

    fun render(
        part: CoupletPart,
        upperText: String,
        lowerText: String,
        horizontalText: String,
        colorScheme: CoupletColorScheme,
        fontStyle: CopybookStyle,
        renderMode: CopybookRenderMode,
        showGrid: Boolean,
        fuInverted: Boolean,
    ): Bitmap {
        val typeface = CopybookRenderer.getTypeface(fontStyle)
        val isRedBg = colorScheme == CoupletColorScheme.RED_GOLD
        val strokeColor = when (colorScheme) {
            CoupletColorScheme.TRANSPARENT_GOLD, CoupletColorScheme.RED_GOLD -> Color.rgb(250, 204, 21)
            CoupletColorScheme.TRANSPARENT_BLACK -> Color.rgb(20, 20, 24)
            CoupletColorScheme.TRANSPARENT_WHITE -> Color.WHITE
        }
        val gridColor = when (colorScheme) {
            CoupletColorScheme.TRANSPARENT_GOLD, CoupletColorScheme.RED_GOLD -> Color.argb(140, 250, 204, 21)
            CoupletColorScheme.TRANSPARENT_BLACK -> Color.argb(120, 30, 35, 42)
            CoupletColorScheme.TRANSPARENT_WHITE -> Color.argb(140, 255, 255, 255)
        }
        val borderColor = Color.argb(215, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor))

        return when (part) {
            CoupletPart.UPPER -> renderVerticalStrip(upperText.ifBlank { "春回大地千山秀" }, isRedBg, strokeColor, gridColor, borderColor, typeface, renderMode, showGrid)
            CoupletPart.LOWER -> renderVerticalStrip(lowerText.ifBlank { "日暖神州万物荣" }, isRedBg, strokeColor, gridColor, borderColor, typeface, renderMode, showGrid)
            CoupletPart.HORIZONTAL -> renderHorizontalBanner(horizontalText.ifBlank { "春回大地" }, isRedBg, strokeColor, gridColor, borderColor, typeface, renderMode, showGrid)
            CoupletPart.FU -> renderFuDoufang(isRedBg, strokeColor, gridColor, borderColor, typeface, renderMode, showGrid, fuInverted)
            CoupletPart.FULL_SET -> renderFullSet(
                upperText.ifBlank { "春回大地千山秀" },
                lowerText.ifBlank { "日暖神州万物荣" },
                horizontalText.ifBlank { "春回大地" },
                isRedBg,
                strokeColor,
                gridColor,
                borderColor,
                typeface,
                renderMode,
                showGrid,
            )
        }
    }

    private fun renderVerticalStrip(
        text: String,
        isRedBg: Boolean,
        strokeColor: Int,
        gridColor: Int,
        borderColor: Int,
        typeface: android.graphics.Typeface,
        renderMode: CopybookRenderMode,
        showGrid: Boolean,
    ): Bitmap {
        val chars = text.replace("\n", "").trim().toList().ifEmpty { listOf('福') }
        val w = 420
        val h = 1680
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (isRedBg) c.drawColor(Color.rgb(168, 22, 24))

        val padX = 48f
        val padY = 64f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        c.drawRect(20f, 20f, w - 20f, h - 20f, borderPaint)

        val cellH = (h - padY * 2f) / chars.size
        val cellW = w - padX * 2f
        val cellSize = minOf(cellW, cellH)
        val charPaint = makeCharPaint(cellSize * 0.78f, strokeColor, typeface, renderMode)
        val baselineOffset = -(charPaint.fontMetrics.ascent + charPaint.fontMetrics.descent) * 0.5f

        chars.forEachIndexed { idx, ch ->
            val cx = w * 0.5f
            val cy = padY + cellH * idx + cellH * 0.5f
            if (showGrid) {
                drawMiZiGe(c, cx - cellSize * 0.48f, cy - cellSize * 0.48f, cx + cellSize * 0.48f, cy + cellSize * 0.48f, gridColor)
            }
            c.drawText(ch.toString(), cx, cy + baselineOffset, charPaint)
        }
        return bmp
    }

    private fun renderHorizontalBanner(
        text: String,
        isRedBg: Boolean,
        strokeColor: Int,
        gridColor: Int,
        borderColor: Int,
        typeface: android.graphics.Typeface,
        renderMode: CopybookRenderMode,
        showGrid: Boolean,
    ): Bitmap {
        // Traditional horizontal banner reads right-to-left
        val chars = text.replace("\n", "").trim().toList().reversed().ifEmpty { listOf('福') }
        val w = 1480
        val h = 420
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (isRedBg) c.drawColor(Color.rgb(168, 22, 24))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        c.drawRect(20f, 20f, w - 20f, h - 20f, borderPaint)

        val padX = 76f
        val padY = 48f
        val cellW = (w - padX * 2f) / chars.size
        val cellH = h - padY * 2f
        val cellSize = minOf(cellW, cellH)
        val charPaint = makeCharPaint(cellSize * 0.78f, strokeColor, typeface, renderMode)
        val baselineOffset = -(charPaint.fontMetrics.ascent + charPaint.fontMetrics.descent) * 0.5f

        chars.forEachIndexed { idx, ch ->
            val cx = padX + cellW * idx + cellW * 0.5f
            val cy = h * 0.5f
            if (showGrid) {
                drawMiZiGe(c, cx - cellSize * 0.48f, cy - cellSize * 0.48f, cx + cellSize * 0.48f, cy + cellSize * 0.48f, gridColor)
            }
            c.drawText(ch.toString(), cx, cy + baselineOffset, charPaint)
        }
        return bmp
    }

    private fun renderFuDoufang(
        isRedBg: Boolean,
        strokeColor: Int,
        gridColor: Int,
        borderColor: Int,
        typeface: android.graphics.Typeface,
        renderMode: CopybookRenderMode,
        showGrid: Boolean,
        inverted: Boolean,
    ): Bitmap {
        val size = 1000
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        c.save()
        c.translate(size * 0.5f, size * 0.5f)
        c.rotate(45f)
        val side = 620f
        if (isRedBg) {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(168, 22, 24) }
            c.drawRect(-side / 2f, -side / 2f, side / 2f, side / 2f, fill)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        c.drawRect(-side / 2f, -side / 2f, side / 2f, side / 2f, borderPaint)
        c.drawRect(-side / 2f + 22f, -side / 2f + 22f, side / 2f - 22f, side / 2f - 22f, Paint(borderPaint).apply { strokeWidth = 3f })
        c.restore()

        val box = 480f
        if (showGrid) {
            drawMiZiGe(c, size * 0.5f - box * 0.5f, size * 0.5f - box * 0.5f, size * 0.5f + box * 0.5f, size * 0.5f + box * 0.5f, gridColor)
        }

        val charPaint = makeCharPaint(420f, strokeColor, typeface, renderMode)
        val baselineOffset = -(charPaint.fontMetrics.ascent + charPaint.fontMetrics.descent) * 0.5f
        c.save()
        c.translate(size * 0.5f, size * 0.5f)
        if (inverted) c.rotate(180f)
        c.drawText("福", 0f, baselineOffset, charPaint)
        c.restore()
        return bmp
    }

    private fun renderFullSet(
        upper: String,
        lower: String,
        horizontal: String,
        isRedBg: Boolean,
        strokeColor: Int,
        gridColor: Int,
        borderColor: Int,
        typeface: android.graphics.Typeface,
        renderMode: CopybookRenderMode,
        showGrid: Boolean,
    ): Bitmap {
        val w = 1120
        val h = 1320
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val banner = renderHorizontalBanner(horizontal, isRedBg, strokeColor, gridColor, borderColor, typeface, renderMode, showGrid)
        val bannerW = 760f
        val bannerH = bannerW * (banner.height.toFloat() / banner.width)
        c.drawBitmap(banner, null, android.graphics.RectF((w - bannerW) / 2f, 40f, (w + bannerW) / 2f, 40f + bannerH), null)
        banner.recycle()

        val stripH = 980f
        val stripW = 245f
        val topY = 40f + bannerH + 44f
        val lowerBmp = renderVerticalStrip(lower, isRedBg, strokeColor, gridColor, borderColor, typeface, renderMode, showGrid)
        val upperBmp = renderVerticalStrip(upper, isRedBg, strokeColor, gridColor, borderColor, typeface, renderMode, showGrid)
        // Traditional layout: Upper on RIGHT, Lower on LEFT
        c.drawBitmap(lowerBmp, null, android.graphics.RectF(140f, topY, 140f + stripW, topY + stripH), null)
        c.drawBitmap(upperBmp, null, android.graphics.RectF(w - 140f - stripW, topY, w - 140f, topY + stripH), null)
        lowerBmp.recycle()
        upperBmp.recycle()

        // Center small 福 diamond
        val fu = renderFuDoufang(isRedBg, strokeColor, gridColor, borderColor, typeface, renderMode, showGrid = false, inverted = false)
        val fuSize = 300f
        c.drawBitmap(fu, null, android.graphics.RectF((w - fuSize) / 2f, topY + 260f, (w + fuSize) / 2f, topY + 260f + fuSize), null)
        fu.recycle()

        return bmp
    }

    private fun makeCharPaint(
        textSize: Float,
        color: Int,
        typeface: android.graphics.Typeface,
        renderMode: CopybookRenderMode,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        this.textSize = textSize
        textAlign = Paint.Align.CENTER
        when (renderMode) {
            CopybookRenderMode.TRACE_SOLID -> {
                style = Paint.Style.FILL
                this.color = Color.argb(215, Color.red(color), Color.green(color), Color.blue(color))
            }
            CopybookRenderMode.OUTLINE -> {
                style = Paint.Style.STROKE
                strokeWidth = (textSize * 0.032f).coerceIn(2.5f, 7f)
                strokeJoin = Paint.Join.ROUND
                this.color = color
            }
        }
    }

    private fun drawMiZiGe(c: Canvas, left: Float, top: Float, right: Float, bottom: Float, color: Int) {
        val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val inner = Paint(outer).apply {
            strokeWidth = 1.4f
            pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        }
        val mx = (left + right) * 0.5f
        val my = (top + bottom) * 0.5f
        c.drawRect(left, top, right, bottom, outer)
        c.drawLine(mx, top, mx, bottom, inner)
        c.drawLine(left, my, right, my, inner)
        c.drawLine(left, top, right, bottom, inner)
        c.drawLine(right, top, left, bottom, inner)
    }
}

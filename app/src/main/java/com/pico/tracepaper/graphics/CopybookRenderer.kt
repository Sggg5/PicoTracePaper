package com.pico.tracepaper.graphics

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.core.graphics.PathParser
import com.pico.tracepaper.data.HanziStrokeData
import com.pico.tracepaper.model.CopybookGridType
import com.pico.tracepaper.model.CopybookPreset
import com.pico.tracepaper.model.CopybookRenderMode
import com.pico.tracepaper.model.CopybookStyle

object CopybookRenderer {
    @Volatile
    private var brushKaiTypeface: Typeface? = null

    @Volatile
    private var runningScriptTypeface: Typeface? = null

    fun initFonts(assets: AssetManager) {
        if (brushKaiTypeface == null) {
            brushKaiTypeface = runCatching {
                Typeface.createFromAsset(assets, "fonts/MaShanZheng-Regular.ttf")
            }.getOrNull()
        }
        if (runningScriptTypeface == null) {
            runningScriptTypeface = runCatching {
                Typeface.createFromAsset(assets, "fonts/ZhiMangXing-Regular.ttf")
            }.getOrNull()
        }
    }

    fun getTypeface(fontStyle: CopybookStyle): Typeface = when (fontStyle) {
        CopybookStyle.BRUSH_KAI -> brushKaiTypeface ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        CopybookStyle.RUNNING_SCRIPT -> runningScriptTypeface ?: Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        CopybookStyle.SERIF -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        CopybookStyle.STANDARD -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val presets: List<CopybookPreset> = listOf(
        CopybookPreset("yong", "永字八法", "单字满版", "永"),
        CopybookPreset("jingyesi", "静夜思", "古诗", "床前明月光，疑是地上霜。举头望明月，低头思故乡。"),
        CopybookPreset("lanting", "兰亭序", "书法名篇", "永和九年，岁在癸丑，暮春之初，会于会稽山阴之兰亭。"),
        CopybookPreset("strokes", "基本笔画", "基础练习", "一丨丿丶乙横竖撇捺点提折钩"),
        CopybookPreset("radicals", "常用偏旁", "偏旁部首", "氵亻口木艹讠心扌女山日月"),
        CopybookPreset("blessing", "雅致短句", "硬笔日常", "平安喜乐，万事顺遂，未来可期，步步生花。"),
        CopybookPreset("english", "英文数字", "书写基础", "AaBbCcDdEeFfGg1234567890"),
    )

    fun render(
        rawText: String,
        gridType: CopybookGridType,
        fontStyle: CopybookStyle,
        renderMode: CopybookRenderMode,
        columns: Int,
        showGrid: Boolean,
        useRedGrid: Boolean,
        showStrokeOrder: Boolean = false,
        activeStrokeIndex: Int = -1,
        strokeDataMap: Map<Char, HanziStrokeData> = emptyMap(),
    ): Bitmap {
        val width = 1050
        val height = 1485 // A4 aspect ratio (210 : 297)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val cleaned = rawText
            .replace("\n", "")
            .replace("\r", "")
            .trim()
            .ifEmpty { "永" }

        val cols = columns.coerceIn(3, 10)
        val paddingX = 64f
        val paddingTop = 84f
        val paddingBottom = 72f
        val usableW = width - paddingX * 2f
        val usableH = height - paddingTop - paddingBottom
        val gap = if (cols >= 8) 6f else 10f
        val cellSize = ((usableW - gap * (cols - 1)) / cols).coerceAtLeast(48f)
        val rows = ((usableH + gap) / (cellSize + gap)).toInt().coerceAtLeast(1)
        val totalCells = cols * rows

        // Single-character input fills the entire sheet automatically for stroke drilling
        val chars: List<Char> = if (cleaned.length == 1) {
            List(totalCells) { cleaned[0] }
        } else {
            cleaned.toList().take(totalCells)
        }

        val gridColor = if (useRedGrid) Color.rgb(201, 74, 74) else Color.rgb(0, 180, 216)
        val outerGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gridColor
            style = Paint.Style.STROKE
            strokeWidth = (cellSize * 0.018f).coerceIn(1.6f, 3.2f)
        }
        val innerGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, Color.red(gridColor), Color.green(gridColor), Color.blue(gridColor))
            style = Paint.Style.STROKE
            strokeWidth = (cellSize * 0.011f).coerceIn(1f, 2f)
            pathEffect = DashPathEffect(floatArrayOf(cellSize * 0.06f, cellSize * 0.05f), 0f)
        }

        val typeface = when (fontStyle) {
            CopybookStyle.BRUSH_KAI -> brushKaiTypeface ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            CopybookStyle.RUNNING_SCRIPT -> runningScriptTypeface ?: Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            CopybookStyle.SERIF -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            CopybookStyle.STANDARD -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val charPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            textSize = cellSize * 0.72f
            when (renderMode) {
                CopybookRenderMode.TRACE_SOLID -> {
                    this.style = Paint.Style.FILL
                    color = if (useRedGrid) Color.argb(155, 198, 52, 52) else Color.argb(175, 22, 32, 46)
                }
                CopybookRenderMode.OUTLINE -> {
                    this.style = Paint.Style.STROKE
                    strokeWidth = (cellSize * 0.024f).coerceIn(2f, 4.2f)
                    strokeJoin = Paint.Join.ROUND
                    color = if (useRedGrid) Color.rgb(185, 42, 42) else Color.rgb(18, 24, 34)
                }
            }
        }

        val fontMetrics = charPaint.fontMetrics
        val baselineOffset = -(fontMetrics.ascent + fontMetrics.descent) * 0.5f

        // Subtle top label
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, Color.red(gridColor), Color.green(gridColor), Color.blue(gridColor))
            textSize = 26f
            textAlign = Paint.Align.LEFT
            this.typeface = typeface
        }
        canvas.drawText(fontStyle.label, paddingX, 54f, titlePaint)

        // Draw cells and characters
        for (r in 0 until rows) {
            for (col in 0 until cols) {
                val index = r * cols + col
                val left = paddingX + col * (cellSize + gap)
                val top = paddingTop + r * (cellSize + gap)
                val right = left + cellSize
                val bottom = top + cellSize

                if (showGrid && gridType != CopybookGridType.NONE) {
                    drawCellGrid(canvas, left, top, right, bottom, gridType, outerGridPaint, innerGridPaint)
                }

                if (index < chars.size) {
                    val ch = chars[index]
                    val strokeData = if (showStrokeOrder) strokeDataMap[ch] else null
                    if (strokeData != null) {
                        drawStrokeOrderGlyph(
                            canvas = canvas,
                            data = strokeData,
                            left = left,
                            top = top,
                            cellSize = cellSize,
                            useRedGrid = useRedGrid,
                            activeStrokeIndex = activeStrokeIndex,
                        )
                    } else {
                        val cx = (left + right) * 0.5f
                        val cy = (top + bottom) * 0.5f + baselineOffset
                        canvas.drawText(ch.toString(), cx, cy, charPaint)
                    }
                }
            }
        }

        return bmp
    }

    private fun drawStrokeOrderGlyph(
        canvas: Canvas,
        data: HanziStrokeData,
        left: Float,
        top: Float,
        cellSize: Float,
        useRedGrid: Boolean,
        activeStrokeIndex: Int,
    ) {
        // Inner padding so strokes sit comfortably inside the grid cell
        val pad = cellSize * 0.08f
        val innerSize = cellSize - pad * 2f
        val scale = innerSize / 1024f
        val originLeft = left + pad
        val originTop = top + pad

        // hanzi-writer-data uses Y-up coordinates (y: -124..900)
        // Map (x, y) -> (originLeft + x * scale, originTop + (900 - y) * scale)
        val matrix = Matrix().apply {
            postScale(scale, -scale)
            postTranslate(originLeft, originTop + 900f * scale)
        }

        val highlightColor = if (useRedGrid) Color.rgb(225, 29, 72) else Color.rgb(2, 132, 199)
        val baseFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(65, 30, 41, 59)
        }
        val baseOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (cellSize * 0.012f).coerceIn(1f, 2f)
            color = Color.argb(135, 30, 41, 59)
        }
        val activeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(225, Color.red(highlightColor), Color.green(highlightColor), Color.blue(highlightColor))
        }
        val doneFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(120, 51, 65, 85)
        }
        val medianPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (cellSize * 0.022f).coerceIn(2f, 4f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.argb(235, 250, 204, 21)
            pathEffect = DashPathEffect(floatArrayOf(cellSize * 0.04f, cellSize * 0.03f), 0f)
        }

        val parsedPaths = data.strokes.mapNotNull { svg ->
            runCatching {
                PathParser.createPathFromPathData(svg)?.apply { transform(matrix) }
            }.getOrNull()
        }

        val hasActive = activeStrokeIndex in parsedPaths.indices

        // 1) Draw base/previous/upcoming strokes
        parsedPaths.forEachIndexed { idx, path ->
            when {
                hasActive && idx == activeStrokeIndex -> Unit // drawn on top in step 2
                hasActive && idx < activeStrokeIndex -> canvas.drawPath(path, doneFillPaint)
                else -> {
                    canvas.drawPath(path, baseFillPaint)
                    canvas.drawPath(path, baseOutlinePaint)
                }
            }
        }

        // 2) Draw active highlighted stroke + median direction guide
        if (hasActive) {
            canvas.drawPath(parsedPaths[activeStrokeIndex], activeFillPaint)
            val pts = data.medians.getOrNull(activeStrokeIndex)
            if (!pts.isNullOrEmpty() && pts.size >= 2) {
                val mp = Path()
                val first = pts[0]
                mp.moveTo(originLeft + first.first * scale, originTop + (900f - first.second) * scale)
                for (k in 1 until pts.size) {
                    val p = pts[k]
                    mp.lineTo(originLeft + p.first * scale, originTop + (900f - p.second) * scale)
                }
                canvas.drawPath(mp, medianPaint)
            }
        }

        // 3) Draw circular stroke-order number badges at medians[i][0]
        val badgeRadius = (cellSize * 0.075f).coerceIn(7f, 16f)
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            color = Color.WHITE
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = badgeRadius * 1.25f
            isFakeBoldText = true
        }
        val numOffsetY = -(numPaint.fontMetrics.ascent + numPaint.fontMetrics.descent) * 0.5f

        data.medians.forEachIndexed { idx, pts ->
            val start = pts.firstOrNull() ?: return@forEachIndexed
            val bx = originLeft + start.first * scale
            val by = originTop + (900f - start.second) * scale
            val isActive = hasActive && idx == activeStrokeIndex
            val r = if (isActive) badgeRadius * 1.22f else badgeRadius
            badgeBgPaint.color = when {
                isActive -> highlightColor
                hasActive -> Color.argb(150, 71, 85, 105)
                else -> Color.argb(215, Color.red(highlightColor), Color.green(highlightColor), Color.blue(highlightColor))
            }
            canvas.drawCircle(bx, by, r, badgeBgPaint)
            canvas.drawCircle(bx, by, r, badgeStrokePaint)
            canvas.drawText((idx + 1).toString(), bx, by + numOffsetY, numPaint)
        }
    }

    private fun drawCellGrid(
        c: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        type: CopybookGridType,
        outer: Paint,
        inner: Paint,
    ) {
        val w = right - left
        val h = bottom - top
        val mx = left + w * 0.5f
        val my = top + h * 0.5f

        if (type == CopybookGridType.LINED) {
            c.drawLine(left, top + h * 0.25f, right, top + h * 0.25f, inner)
            c.drawLine(left, my, right, my, outer)
            c.drawLine(left, top + h * 0.75f, right, top + h * 0.75f, inner)
            c.drawLine(left, bottom, right, bottom, outer)
            return
        }

        c.drawRect(left, top, right, bottom, outer)
        when (type) {
            CopybookGridType.TIAN -> {
                c.drawLine(mx, top, mx, bottom, inner)
                c.drawLine(left, my, right, my, inner)
            }
            CopybookGridType.MI -> {
                c.drawLine(mx, top, mx, bottom, inner)
                c.drawLine(left, my, right, my, inner)
                c.drawLine(left, top, right, bottom, inner)
                c.drawLine(right, top, left, bottom, inner)
            }
            CopybookGridType.JIU -> {
                c.drawLine(left + w / 3f, top, left + w / 3f, bottom, inner)
                c.drawLine(left + w * 2f / 3f, top, left + w * 2f / 3f, bottom, inner)
                c.drawLine(left, top + h / 3f, right, top + h / 3f, inner)
                c.drawLine(left, top + h * 2f / 3f, right, top + h * 2f / 3f, inner)
            }
            CopybookGridType.HUI -> {
                val insetX = w * 0.18f
                val insetY = h * 0.18f
                c.drawRect(left + insetX, top + insetY, right - insetX, bottom - insetY, inner)
                c.drawLine(mx, top, mx, bottom, inner)
                c.drawLine(left, my, right, my, inner)
            }
            else -> Unit
        }
    }
}

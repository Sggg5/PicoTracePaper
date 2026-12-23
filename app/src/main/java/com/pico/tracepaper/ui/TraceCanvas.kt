package com.pico.tracepaper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.pico.tracepaper.model.GridMode
import com.pico.tracepaper.model.TraceUiState
import kotlin.math.min

@Composable
fun TraceCanvas(
    state: TraceUiState,
    onTransform: (panX: Float, panY: Float, zoom: Float, rotation: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = remember(state.processedBitmap) {
        state.processedBitmap?.asImageBitmap()
    }
    val surfaceBg = if (state.isGhostMode || state.isLocked) {
        Color.Transparent
    } else {
        Color(0x1F0F172A)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceBg, RoundedCornerShape(24.dp))
            .let { base ->
                if (!state.isGhostMode && !state.isLocked) {
                    base.border(1.dp, Color(0x4438BDF8), RoundedCornerShape(24.dp))
                } else {
                    base
                }
            }
            .clip(RoundedCornerShape(24.dp))
            .let { base ->
                if (!state.isLocked) {
                    base.pointerInput(state.isLocked) {
                        detectTransformGestures { _, pan, zoom, rotation ->
                            onTransform(pan.x, pan.y, zoom, rotation)
                        }
                    }
                } else {
                    base
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val paddingPx = with(density) { 40.dp.toPx() }
        val availW = (maxW - paddingPx * 2f).coerceAtLeast(100f)
        val availH = (maxH - paddingPx * 2f).coerceAtLeast(100f)

        val ratio = state.paperPreset.aspectRatio
        val (frameWpx, frameHpx) = if (ratio == null) {
            availW to availH
        } else {
            val wByH = availH * ratio
            if (wByH <= availW) wByH to availH else availW to (availW / ratio)
        }
        val frameWdp = with(density) { frameWpx.toDp() }
        val frameHdp = with(density) { frameHpx.toDp() }

        Box(
            modifier = Modifier
                .size(frameWdp, frameHdp)
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            // Tracing reference image
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "描图参考图",
                    contentScale = ContentScale.Fit,
                    alpha = state.opacity,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .graphicsLayer {
                            translationX = state.offsetX
                            translationY = state.offsetY
                            scaleX = state.scale
                            scaleY = state.scale
                            rotationZ = state.rotationDeg
                        },
                )
            }

            // Grid overlay (proportion guide)
            if (state.gridMode != GridMode.NONE) {
                GridOverlay(
                    divisions = state.gridMode.divisions,
                    color = if (state.isGhostMode) Color(0x6600E5FF) else Color(0x5538BDF8),
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Paper registration corner marks
            if (state.showPaperFrame) {
                PaperCornerMarks(
                    color = when {
                        state.isLocked -> Color(0x5534D399)
                        state.isGhostMode -> Color(0x88FFFFFF)
                        else -> Color(0xCC38BDF8)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (!state.isGhostMode && !state.isLocked) {
                    Text(
                        text = "${state.paperPreset.label} · ${state.paperPreset.dimensionText}",
                        color = Color(0xCCFFFFFF),
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .background(Color(0x880B1120), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GridOverlay(
    divisions: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.2.dp.toPx()
        for (i in 1 until divisions) {
            val x = w * (i.toFloat() / divisions)
            val y = h * (i.toFloat() / divisions)
            drawLine(color, Offset(x, 0f), Offset(x, h), strokeWidth = stroke)
            drawLine(color, Offset(0f, y), Offset(w, y), strokeWidth = stroke)
        }
        // Subtle center crosshair
        val cx = w * 0.5f
        val cy = h * 0.5f
        val cross = min(w, h) * 0.03f
        val crossColor = color.copy(alpha = (color.alpha * 1.4f).coerceAtMost(1f))
        drawLine(crossColor, Offset(cx - cross, cy), Offset(cx + cross, cy), strokeWidth = stroke * 1.5f)
        drawLine(crossColor, Offset(cx, cy - cross), Offset(cx, cy + cross), strokeWidth = stroke * 1.5f)
    }
}

@Composable
private fun PaperCornerMarks(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val len = 26.dp.toPx()
        val stroke = 2.5.dp.toPx()
        val pad = 2.dp.toPx()

        // Outer hairline border
        drawRect(
            color = color.copy(alpha = color.alpha * 0.28f),
            topLeft = Offset(pad, pad),
            size = androidx.compose.ui.geometry.Size(w - pad * 2, h - pad * 2),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
        )

        // Four corner L-brackets + circular alignment handles
        val handleR = 6.dp.toPx()
        // Top-left
        drawLine(color, Offset(pad, pad), Offset(pad + len, pad), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(pad, pad), Offset(pad, pad + len), stroke, cap = StrokeCap.Round)
        drawCircle(color, handleR, Offset(pad, pad))
        // Top-right
        drawLine(color, Offset(w - pad, pad), Offset(w - pad - len, pad), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(w - pad, pad), Offset(w - pad, pad + len), stroke, cap = StrokeCap.Round)
        drawCircle(color, handleR, Offset(w - pad, pad))
        // Bottom-left
        drawLine(color, Offset(pad, h - pad), Offset(pad + len, h - pad), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(pad, h - pad), Offset(pad, h - pad - len), stroke, cap = StrokeCap.Round)
        drawCircle(color, handleR, Offset(pad, h - pad))
        // Bottom-right
        drawLine(color, Offset(w - pad, h - pad), Offset(w - pad - len, h - pad), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(w - pad, h - pad), Offset(w - pad, h - pad - len), stroke, cap = StrokeCap.Round)
        drawCircle(color, handleR, Offset(w - pad, h - pad))
    }
}

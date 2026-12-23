package com.pico.tracepaper.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleButton
import com.pico.tracepaper.model.LineTint
import com.pico.tracepaper.model.TraceFilterMode
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.state.TraceStateStore
import com.pico.tracepaper.ui.components.DockColors
import com.pico.tracepaper.ui.components.GlassSection
import com.pico.tracepaper.ui.components.LabeledSlider
import com.pico.tracepaper.ui.components.LabeledSwitch
import kotlin.math.roundToInt

@Composable
fun FilterTabContent(state: TraceUiState) {
    GlassSection("模式") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TraceFilterMode.entries.take(3).forEach { mode ->
                ToggleButton(
                    checked = state.filterMode == mode,
                    onCheckedChange = { if (it) TraceStateStore.setFilterMode(mode) },
                    modifier = Modifier.weight(1f),
                ) { Text(mode.label, fontSize = 12.sp) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TraceFilterMode.entries.drop(3).forEach { mode ->
                ToggleButton(
                    checked = state.filterMode == mode,
                    onCheckedChange = { if (it) TraceStateStore.setFilterMode(mode) },
                    modifier = Modifier.weight(1f),
                ) { Text(mode.label, fontSize = 12.sp) }
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }

    GlassSection("调节") {
        LabeledSwitch("透明白底", state.transparentWhite) { TraceStateStore.setTransparentWhite(it) }
        if (state.filterMode == TraceFilterMode.LINE_ART || state.filterMode == TraceFilterMode.INK_BW) {
            LabeledSlider(
                label = "阈值",
                valueText = "${(state.edgeThreshold * 100).roundToInt()}%",
                value = state.edgeThreshold,
                range = 0.05f..0.70f,
                onValueChange = { TraceStateStore.setEdgeThreshold(it) },
            )
        }
        LabeledSlider(
            label = "对比度",
            valueText = String.format("%.2fx", state.contrast),
            value = state.contrast,
            range = 0.5f..2.5f,
            onValueChange = { TraceStateStore.setContrast(it) },
        )
    }

    GlassSection("线条色") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            LineTint.entries.forEach { tint ->
                val selected = state.lineTint == tint
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable { TraceStateStore.setLineTint(tint) },
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (tint == LineTint.ORIGINAL) Color(0xFF475569) else Color(tint.argb),
                            )
                            .border(
                                if (selected) 2.5.dp else 1.dp,
                                if (selected) DockColors.AccentCyan else DockColors.SubtleStroke,
                                CircleShape,
                            ),
                    )
                    Text(
                        text = tint.label,
                        color = if (selected) DockColors.InkPrimary else DockColors.InkSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

package com.pico.tracepaper.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleButton
import com.pico.tracepaper.graphics.CoupletRenderer
import com.pico.tracepaper.model.CopybookRenderMode
import com.pico.tracepaper.model.CopybookStyle
import com.pico.tracepaper.model.CoupletColorScheme
import com.pico.tracepaper.model.CoupletPart
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.state.TraceStateStore
import com.pico.tracepaper.ui.components.DockColors
import com.pico.tracepaper.ui.components.GlassSection
import com.pico.tracepaper.ui.components.LabeledSwitch

@Composable
fun CoupletTabContent(
    state: TraceUiState,
    onOpenWallStage: () -> Unit = {},
) {
    var upperDraft by remember(state.coupletUpper) { mutableStateOf(state.coupletUpper) }
    var lowerDraft by remember(state.coupletLower) { mutableStateOf(state.coupletLower) }
    var horizontalDraft by remember(state.coupletHorizontal) { mutableStateOf(state.coupletHorizontal) }

    GlassSection("部位") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CoupletPart.entries.take(3).forEach { part ->
                ToggleButton(
                    checked = state.coupletPart == part,
                    onCheckedChange = { if (it) TraceStateStore.setCoupletPart(part) },
                    modifier = Modifier.weight(1f),
                ) { Text(part.label, fontSize = 12.sp) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CoupletPart.entries.drop(3).forEach { part ->
                ToggleButton(
                    checked = state.coupletPart == part,
                    onCheckedChange = { if (it) TraceStateStore.setCoupletPart(part) },
                    modifier = Modifier.weight(1f),
                ) { Text(part.label, fontSize = 12.sp) }
            }
            Spacer(modifier = Modifier.weight(1f))
        }
        if (state.coupletPart == CoupletPart.FU) {
            LabeledSwitch("倒贴福字", state.coupletFuInverted) { TraceStateStore.setCoupletFuInverted(it) }
        }
        Button(
            onClick = {
                TraceStateStore.prepareCoupletOnWall()
                if (!state.isStageOpen) onOpenWallStage()
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (state.isStageOpen && state.projectionTargetMode == com.pico.tracepaper.model.ProjectionTargetMode.WALL_MURAL) "重新吸附到墙面" else "吸附到墙面", fontSize = 12.sp) }
    }

    GlassSection("配色") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CoupletColorScheme.entries.take(2).forEach { scheme ->
                ToggleButton(
                    checked = state.coupletColorScheme == scheme,
                    onCheckedChange = { if (it) TraceStateStore.setCoupletColorScheme(scheme) },
                    modifier = Modifier.weight(1f),
                ) { Text(scheme.label, fontSize = 11.sp) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CoupletColorScheme.entries.drop(2).forEach { scheme ->
                ToggleButton(
                    checked = state.coupletColorScheme == scheme,
                    onCheckedChange = { if (it) TraceStateStore.setCoupletColorScheme(scheme) },
                    modifier = Modifier.weight(1f),
                ) { Text(scheme.label, fontSize = 11.sp) }
            }
        }
    }

    GlassSection("内置春联") {
        val rows = CoupletRenderer.presets.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { preset ->
                    val selected = state.isCoupletMode && state.coupletPresetId == preset.id
                    ToggleButton(
                        checked = selected,
                        onCheckedChange = { TraceStateStore.selectCoupletPreset(preset.id) },
                        modifier = Modifier.weight(1f),
                    ) { Text(preset.title, fontSize = 12.sp) }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }

    GlassSection("自定义") {
        CoupletInputRow("上联", upperDraft) { upperDraft = it }
        CoupletInputRow("下联", lowerDraft) { lowerDraft = it }
        CoupletInputRow("横批", horizontalDraft) { horizontalDraft = it }
        Button(
            onClick = { TraceStateStore.setCoupletTexts(upperDraft, lowerDraft, horizontalDraft) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("生成春联", fontSize = 12.sp) }
    }

    GlassSection("字体与辅助") {
        LabeledSwitch("米字格线", state.coupletShowGrid) { TraceStateStore.setCoupletShowGrid(it) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CopybookRenderMode.entries.forEach { mode ->
                ToggleButton(
                    checked = state.coupletRenderMode == mode,
                    onCheckedChange = { if (it) TraceStateStore.setCoupletRenderMode(mode) },
                    modifier = Modifier.weight(1f),
                ) { Text(mode.label, fontSize = 11.sp) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(CopybookStyle.BRUSH_KAI, CopybookStyle.RUNNING_SCRIPT).forEach { style ->
                ToggleButton(
                    checked = state.coupletFontStyle == style,
                    onCheckedChange = { if (it) TraceStateStore.setCoupletFontStyle(style) },
                    modifier = Modifier.weight(1f),
                ) { Text(style.label, fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun CoupletInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = label, color = DockColors.InkSecondary, fontSize = 11.sp, modifier = Modifier.width(28.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = DockColors.InkPrimary, fontSize = 13.sp),
            cursorBrush = SolidColor(DockColors.AccentCyan),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x55FFFFFF))
                .border(1.dp, DockColors.SubtleStroke, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}

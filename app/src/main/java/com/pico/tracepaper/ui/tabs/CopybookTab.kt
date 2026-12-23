package com.pico.tracepaper.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleButton
import com.pico.tracepaper.graphics.CopybookRenderer
import com.pico.tracepaper.model.CopybookGridType
import com.pico.tracepaper.model.CopybookRenderMode
import com.pico.tracepaper.model.CopybookStyle
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.state.TraceStateStore
import com.pico.tracepaper.ui.components.DockColors
import com.pico.tracepaper.ui.components.GlassSection
import com.pico.tracepaper.ui.components.LabeledSlider
import com.pico.tracepaper.ui.components.LabeledSwitch
import kotlin.math.roundToInt

@Composable
fun CopybookTabContent(state: TraceUiState) {
    var draftText by remember(state.copybookText) { mutableStateOf(state.copybookText) }

    GlassSection("文字内容") {
        BasicTextField(
            value = draftText,
            onValueChange = { draftText = it },
            textStyle = TextStyle(
                color = Color(0xFF0F172A),
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
            cursorBrush = SolidColor(DockColors.AccentCyan),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x55FFFFFF))
                .border(1.dp, DockColors.SubtleStroke, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { TraceStateStore.setCopybookText(draftText) },
                modifier = Modifier.weight(1f),
            ) {
                Text("生成字帖", fontSize = 12.sp)
            }
            ToggleButton(
                checked = false,
                onCheckedChange = { draftText = "" },
            ) {
                Text("清空", fontSize = 12.sp)
            }
        }
    }

    GlassSection("范本") {
        val rows = CopybookRenderer.presets.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { preset ->
                    val selected = state.isCopybookMode && state.copybookPresetId == preset.id
                    ToggleButton(
                        checked = selected,
                        onCheckedChange = { TraceStateStore.selectCopybookPreset(preset.id) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(preset.title, fontSize = 12.sp)
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    GlassSection("字体与描红") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CopybookRenderMode.entries.forEach { mode ->
                ToggleButton(
                    checked = state.copybookRenderMode == mode,
                    onCheckedChange = { if (it) TraceStateStore.setCopybookRenderMode(mode) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(mode.label, fontSize = 12.sp)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CopybookStyle.entries.take(2).forEach { s ->
                ToggleButton(
                    checked = state.copybookStyle == s,
                    onCheckedChange = { if (it) TraceStateStore.setCopybookStyle(s) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(s.label, fontSize = 12.sp)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CopybookStyle.entries.drop(2).forEach { s ->
                ToggleButton(
                    checked = state.copybookStyle == s,
                    onCheckedChange = { if (it) TraceStateStore.setCopybookStyle(s) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(s.label, fontSize = 12.sp)
                }
            }
        }
    }

    GlassSection("字格") {
        LabeledSwitch("显示格线", state.copybookShowGrid) { TraceStateStore.setCopybookShowGrid(it) }
        LabeledSwitch("朱红格线", state.copybookGridColorRed) { TraceStateStore.setCopybookGridColorRed(it) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CopybookGridType.entries.take(3).forEach { g ->
                ToggleButton(
                    checked = state.copybookGridType == g,
                    onCheckedChange = { if (it) TraceStateStore.setCopybookGridType(g) },
                    modifier = Modifier.weight(1f),
                ) { Text(g.label, fontSize = 11.sp) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CopybookGridType.entries.drop(3).forEach { g ->
                ToggleButton(
                    checked = state.copybookGridType == g,
                    onCheckedChange = { if (it) TraceStateStore.setCopybookGridType(g) },
                    modifier = Modifier.weight(1f),
                ) { Text(g.label, fontSize = 11.sp) }
            }
        }
        LabeledSlider(
            label = "每行字数",
            valueText = "${state.copybookColumns}",
            value = state.copybookColumns.toFloat(),
            range = 3f..10f,
            onValueChange = { TraceStateStore.setCopybookColumns(it.roundToInt()) },
        )
    }

    GlassSection("笔顺引导") {
        LabeledSwitch("显示笔顺编号", state.copybookShowStrokeOrder) {
            TraceStateStore.setCopybookShowStrokeOrder(it)
        }
        if (state.copybookShowStrokeOrder) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val statusText = when {
                    state.copybookStrokeLoading -> "加载中"
                    state.copybookStrokeTotalCount <= 0 -> "无数据"
                    state.copybookActiveStrokeIndex < 0 -> "全部 (${state.copybookStrokeTotalCount} 笔)"
                    else -> "第 ${state.copybookActiveStrokeIndex + 1} / ${state.copybookStrokeTotalCount} 笔"
                }
                Text(text = "当前笔画", color = DockColors.InkSecondary, fontSize = 11.sp)
                Text(text = statusText, color = DockColors.InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ToggleButton(
                    checked = false,
                    onCheckedChange = { TraceStateStore.prevCopybookStroke() },
                    modifier = Modifier.weight(1f),
                ) { Text("上一笔", fontSize = 11.sp) }
                ToggleButton(
                    checked = false,
                    onCheckedChange = { TraceStateStore.nextCopybookStroke() },
                    modifier = Modifier.weight(1f),
                ) { Text("下一笔", fontSize = 11.sp) }
                ToggleButton(
                    checked = state.copybookActiveStrokeIndex < 0,
                    onCheckedChange = { TraceStateStore.showAllCopybookStrokes() },
                    modifier = Modifier.weight(1f),
                ) { Text("全部", fontSize = 11.sp) }
            }
        }
    }
}

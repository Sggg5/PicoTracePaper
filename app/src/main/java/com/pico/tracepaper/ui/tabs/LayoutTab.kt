package com.pico.tracepaper.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleButton
import com.pico.tracepaper.model.GridMode
import com.pico.tracepaper.model.PaperPreset
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.state.TraceStateStore
import com.pico.tracepaper.ui.components.GlassSection
import com.pico.tracepaper.ui.components.LabeledSlider
import com.pico.tracepaper.ui.components.LabeledSwitch
import kotlin.math.roundToInt

@Composable
fun LayoutTabContent(state: TraceUiState) {
    GlassSection("变换") {
        LabeledSlider(
            label = "透明度",
            valueText = "${(state.opacity * 100).roundToInt()}%",
            value = state.opacity,
            range = 0.05f..1.0f,
            onValueChange = { TraceStateStore.setOpacity(it) },
        )
        LabeledSlider(
            label = "缩放",
            valueText = String.format("%.2fx", state.scale),
            value = state.scale,
            range = 0.3f..3.0f,
            onValueChange = { TraceStateStore.setScale(it) },
        )
        LabeledSlider(
            label = "旋转",
            valueText = "${state.rotationDeg.roundToInt()}°",
            value = state.rotationDeg,
            range = -180f..180f,
            onValueChange = { TraceStateStore.setRotation(it) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToggleButton(checked = false, onCheckedChange = { TraceStateStore.nudgeRotation(-1f) }, modifier = Modifier.weight(1f)) { Text("-1°", fontSize = 11.sp) }
            ToggleButton(checked = false, onCheckedChange = { TraceStateStore.nudgeRotation(1f) }, modifier = Modifier.weight(1f)) { Text("+1°", fontSize = 11.sp) }
            ToggleButton(checked = false, onCheckedChange = { TraceStateStore.nudgeRotation(90f) }, modifier = Modifier.weight(1f)) { Text("90°", fontSize = 11.sp) }
            ToggleButton(checked = false, onCheckedChange = { TraceStateStore.resetTransform() }, modifier = Modifier.weight(1f)) { Text("重置", fontSize = 11.sp) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToggleButton(checked = state.mirrorH, onCheckedChange = { TraceStateStore.toggleMirrorH() }, modifier = Modifier.weight(1f)) { Text("水平翻转", fontSize = 12.sp) }
            ToggleButton(checked = state.mirrorV, onCheckedChange = { TraceStateStore.toggleMirrorV() }, modifier = Modifier.weight(1f)) { Text("垂直翻转", fontSize = 12.sp) }
        }
    }

    GlassSection("画幅与网格") {
        LabeledSwitch("纸张角标", state.showPaperFrame) { TraceStateStore.setShowPaperFrame(it) }
        LabeledSlider(
            label = "预览框大小",
            valueText = "${(state.previewFrameScale * 100f).roundToInt()}%",
            value = state.previewFrameScale,
            range = 0.40f..1.00f,
            onValueChange = { TraceStateStore.setPreviewFrameScale(it) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PaperPreset.entries.take(3).forEach { preset ->
                ToggleButton(
                    checked = state.paperPreset == preset,
                    onCheckedChange = { if (it) TraceStateStore.setPaperPreset(preset) },
                    modifier = Modifier.weight(1f),
                ) { Text(preset.label, fontSize = 11.sp) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PaperPreset.entries.drop(3).forEach { preset ->
                ToggleButton(
                    checked = state.paperPreset == preset,
                    onCheckedChange = { if (it) TraceStateStore.setPaperPreset(preset) },
                    modifier = Modifier.weight(1f),
                ) { Text(preset.label, fontSize = 11.sp) }
            }
            Spacer(modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GridMode.entries.forEach { grid ->
                ToggleButton(
                    checked = state.gridMode == grid,
                    onCheckedChange = { if (it) TraceStateStore.setGridMode(grid) },
                    modifier = Modifier.weight(1f),
                ) { Text(grid.label, fontSize = 10.sp) }
            }
        }
    }
}

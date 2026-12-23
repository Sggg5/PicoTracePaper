package com.pico.tracepaper.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleButton
import com.pico.tracepaper.model.LineTint
import com.pico.tracepaper.model.ProjectionTargetMode
import com.pico.tracepaper.model.TraceFilterMode
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.state.TraceStateStore
import com.pico.tracepaper.ui.components.DockColors
import com.pico.tracepaper.ui.components.GlassSection
import com.pico.tracepaper.ui.components.LabeledSlider
import com.pico.tracepaper.ui.components.LabeledSwitch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun StageTabContent(
    state: TraceUiState,
    onToggleStage: () -> Unit,
) {
    val isWall = state.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
    val context = LocalContext.current

    GlassSection("投射目标") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProjectionTargetMode.entries.forEach { mode ->
                ToggleButton(
                    checked = state.projectionTargetMode == mode,
                    onCheckedChange = { if (it) TraceStateStore.setProjectionTargetMode(mode) },
                    modifier = Modifier.weight(1f),
                ) { Text(mode.label, fontSize = 12.sp) }
            }
        }
    }

    GlassSection(if (isWall) "墙面自动吸附" else "桌面自动吸附") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "状态", color = DockColors.InkSecondary, fontSize = 11.sp)
            Text(
                text = if (state.detectedTableCount > 0) "${state.deskSnapStatus} (${state.detectedTableCount})" else state.deskSnapStatus,
                color = if (state.isDeskSnapped) DockColors.AccentEmerald else DockColors.AccentCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Button(
            onClick = onToggleStage,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = if (state.isStageOpen) "退出投影" else "开启投影")
        }
        LabeledSwitch(if (isWall) "自动吸附墙面" else "自动吸附桌面", state.autoSnapDesk) {
            TraceStateStore.setAutoSnapDesk(it)
        }
        if (state.isStageOpen) {
            Button(
                onClick = { TraceStateStore.triggerResnapDesk() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isWall) 46.dp else 40.dp),
            ) {
                Text(if (isWall) "重新吸附墙面" else "重新吸附最近桌面")
            }
        }
        if (isWall) {
            Button(
                onClick = { TraceStateStore.toggleStageLocked() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Text(if (state.stageLocked) "解除锁定" else "锁定投影")
            }
        } else {
            LabeledSwitch("锁定姿态", state.stageLocked) { TraceStateStore.toggleStageLocked() }
        }
    }

    if (isWall) {
        GlassSection("内置壁画") {
            val selected = state.customImageName == "双龙戏珠 · 车马出行"
            ToggleButton(
                checked = selected,
                onCheckedChange = {
                    TraceStateStore.selectBundledMural(
                        context = context,
                        assetPath = "murals/twin_dragons_chariot.jpg",
                        title = "双龙戏珠 · 车马出行",
                        defaultWidthMeters = 3.5f,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("双龙戏珠 · 车马出行", fontSize = 12.sp) }
        }

        GlassSection("壁画尺寸与校准") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(1.5f to "1.5m", 2.5f to "2.5m", 4.0f to "4.0m").forEach { (w, label) ->
                    ToggleButton(
                        checked = abs(state.stageWidthMeters - w) < 0.05f,
                        onCheckedChange = { if (!state.stageLocked) TraceStateStore.setStageWidthMeters(w) },
                        modifier = Modifier.weight(1f),
                    ) { Text(label, fontSize = 12.sp) }
                }
            }
            LabeledSwitch("四角对齐与物理网格", state.showWallCalibrationMarks) {
                TraceStateStore.setShowWallCalibrationMarks(it)
            }
            if (state.showWallCalibrationMarks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(0.25f to "0.25m", 0.5f to "0.5m", 1.0f to "1m").forEach { (step, label) ->
                        ToggleButton(
                            checked = abs(state.wallGridStepMeters - step) < 0.02f,
                            onCheckedChange = { TraceStateStore.setWallGridStepMeters(step) },
                            modifier = Modifier.weight(1f),
                        ) { Text(label, fontSize = 11.sp) }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ToggleButton(
                    checked = state.lineTint == LineTint.CYAN && state.filterMode == TraceFilterMode.LINE_ART,
                    onCheckedChange = { TraceStateStore.applyHighContrastLine(LineTint.CYAN) },
                    modifier = Modifier.weight(1f),
                ) { Text("荧光青线", fontSize = 11.sp) }
                ToggleButton(
                    checked = state.lineTint == LineTint.WHITE && state.filterMode == TraceFilterMode.LINE_ART,
                    onCheckedChange = { TraceStateStore.applyHighContrastLine(LineTint.WHITE) },
                    modifier = Modifier.weight(1f),
                ) { Text("纯白线", fontSize = 11.sp) }
            }
        }
    }

    if (!isWall && (!state.autoSnapDesk || !state.isDeskSnapped)) {
        GlassSection("倾角") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ToggleButton(
                    checked = state.stageTiltDeg >= 85f,
                    onCheckedChange = { TraceStateStore.setStageTiltDeg(90f) },
                    modifier = Modifier.weight(1f),
                ) { Text("桌面", fontSize = 12.sp) }
                ToggleButton(
                    checked = state.stageTiltDeg in 20f..40f,
                    onCheckedChange = { TraceStateStore.setStageTiltDeg(30f) },
                    modifier = Modifier.weight(1f),
                ) { Text("画板", fontSize = 12.sp) }
                ToggleButton(
                    checked = state.stageTiltDeg <= 5f,
                    onCheckedChange = { TraceStateStore.setStageTiltDeg(0f) },
                    modifier = Modifier.weight(1f),
                ) { Text("墙面", fontSize = 12.sp) }
            }
        }
    }

    GlassSection(if (isWall) "墙面微调" else "桌面微调") {
        val disabled = state.stageLocked
        val minW = if (isWall) 0.18f else 0.12f
        val maxW = if (isWall) 5.00f else 0.90f
        val offsetBound = if (isWall) 2.00f else 0.45f
        val minD = if (isWall) 0.50f else 0.30f
        val maxD = if (isWall) 5.00f else 1.60f
        val heightBound = if (isWall) 2.00f else 0.70f

        LabeledSlider(
            label = "宽度",
            valueText = if (isWall) String.format("%.2f m", state.stageWidthMeters) else "${(state.stageWidthMeters * 100f).roundToInt()} cm",
            value = state.stageWidthMeters.coerceIn(minW, maxW),
            range = minW..maxW,
            onValueChange = { if (!disabled) TraceStateStore.setStageWidthMeters(it) },
        )
        LabeledSlider(
            label = "左右",
            valueText = if (isWall) String.format("%.2f m", state.deskOffsetX) else "${(state.deskOffsetX * 100f).roundToInt()} cm",
            value = state.deskOffsetX.coerceIn(-offsetBound, offsetBound),
            range = -offsetBound..offsetBound,
            onValueChange = { if (!disabled) TraceStateStore.setDeskOffsetX(it) },
        )
        LabeledSlider(
            label = if (isWall) "上下" else "前后",
            valueText = if (isWall) String.format("%.2f m", state.deskOffsetZ) else "${(state.deskOffsetZ * 100f).roundToInt()} cm",
            value = state.deskOffsetZ.coerceIn(-offsetBound, offsetBound),
            range = -offsetBound..offsetBound,
            onValueChange = { if (!disabled) TraceStateStore.setDeskOffsetZ(it) },
        )
        if (!state.autoSnapDesk || !state.isDeskSnapped) {
            LabeledSlider(
                label = "距离",
                valueText = String.format("%.2f m", state.stageDistance),
                value = state.stageDistance.coerceIn(minD, maxD),
                range = minD..maxD,
                onValueChange = { if (!disabled) TraceStateStore.setStageDistance(it) },
            )
            LabeledSlider(
                label = "高度",
                valueText = String.format("%.2f m", state.stageHeight),
                value = state.stageHeight.coerceIn(-heightBound, heightBound),
                range = -heightBound..heightBound,
                onValueChange = { if (!disabled) TraceStateStore.setStageHeight(it) },
            )
            LabeledSlider(
                label = "倾角",
                valueText = "${state.stageTiltDeg.roundToInt()}°",
                value = state.stageTiltDeg,
                range = 0f..90f,
                onValueChange = { if (!disabled) TraceStateStore.setStageTiltDeg(it) },
            )
        }
        LabeledSlider(
            label = "旋转",
            valueText = "${state.stageRollDeg.roundToInt()}°",
            value = state.stageRollDeg,
            range = -180f..180f,
            onValueChange = { if (!disabled) TraceStateStore.setStageRollDeg(it) },
        )
        Button(
            onClick = { if (!disabled) TraceStateStore.resetStagePose() },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("恢复默认")
        }
    }
}

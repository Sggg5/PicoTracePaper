package com.pico.tracepaper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleButton
import com.pico.tracepaper.graphics.CopybookRenderer
import com.pico.tracepaper.graphics.TraceTemplates
import com.pico.tracepaper.model.CopybookGridType
import com.pico.tracepaper.model.CopybookRenderMode
import com.pico.tracepaper.model.CopybookStyle
import com.pico.tracepaper.model.GridMode
import com.pico.tracepaper.model.InspectorTab
import com.pico.tracepaper.model.LineTint
import com.pico.tracepaper.model.PaperPreset
import com.pico.tracepaper.model.TraceFilterMode
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.state.TraceStateStore
import kotlin.math.roundToInt

private val DockBg = Color(0xD90B1220)
private val CardBg = Color(0x661E293B)
private val BorderSoft = Color(0x4464748B)
private val AccentCyan = Color(0xFF00E5FF)
private val AccentEmerald = Color(0xFF34D399)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextSecondary = Color(0xFF94A3B8)

@Composable
fun TopActionBar(
    state: TraceUiState,
    onPickImage: () -> Unit,
    onToggleStage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLocked) {
        Row(
            modifier = modifier
                .background(Color(0xB8064E3B), RoundedCornerShape(999.dp))
                .border(1.dp, AccentEmerald.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                .clickable { TraceStateStore.toggleLocked() }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(AccentEmerald, CircleShape),
            )
            Text(
                text = "已锁定 · 点击解锁",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        return
    }

    Row(
        modifier = modifier
            .background(DockBg, RoundedCornerShape(999.dp))
            .border(1.dp, BorderSoft, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Brand pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(AccentCyan, CircleShape),
            )
            Text(
                text = "灵绘描图",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        PillButton(text = "导入图片", onClick = onPickImage)

        PillButton(
            text = "字帖描红",
            active = state.isCopybookMode,
            accentColor = Color(0xFFF87171),
            onClick = { TraceStateStore.activateCopybook() },
        )

        PillButton(
            text = if (state.isGhostMode) "显示边框" else "纯净透视",
            active = state.isGhostMode,
            onClick = { TraceStateStore.toggleGhostMode() },
        )

        PillButton(
            text = if (state.isStageOpen) "退出桌面投影" else "3D 桌面投影",
            active = state.isStageOpen,
            accentColor = AccentCyan,
            onClick = onToggleStage,
        )

        PillButton(
            text = "锁定描图",
            onClick = { TraceStateStore.toggleLocked() },
        )

        PillButton(
            text = if (state.isPanelExpanded) "收起工具" else "展开工具",
            active = state.isPanelExpanded,
            onClick = { TraceStateStore.togglePanelExpanded() },
        )
    }
}

@Composable
fun InspectorPanel(
    state: TraceUiState,
    onPickImage: () -> Unit,
    onToggleStage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(380.dp)
            .background(DockBg, RoundedCornerShape(22.dp))
            .border(1.dp, BorderSoft, RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Tab selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            InspectorTab.entries.forEach { tab ->
                val selected = state.activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) AccentCyan.copy(alpha = 0.22f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (selected) AccentCyan else Color.Transparent,
                            RoundedCornerShape(10.dp),
                        )
                        .clickable { TraceStateStore.setActiveTab(tab) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) AccentCyan else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (state.activeTab) {
                InspectorTab.IMAGE -> ImageTabContent(state, onPickImage)
                InspectorTab.COPYBOOK -> CopybookTabContent(state)
                InspectorTab.FILTER -> FilterTabContent(state)
                InspectorTab.LAYOUT -> LayoutTabContent(state)
                InspectorTab.STAGE -> StageTabContent(state, onToggleStage)
            }
        }
    }
}

@Composable
private fun ImageTabContent(
    state: TraceUiState,
    onPickImage: () -> Unit,
) {
    SectionCard("本地图片") {
        Button(
            onClick = onPickImage,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "从相册 / 文件导入图片")
        }
        state.customImageName?.let { name ->
            Text(
                text = "当前图片：$name",
                color = AccentCyan,
                fontSize = 11.sp,
            )
        }
        state.errorMessage?.let { err ->
            Text(
                text = err,
                color = Color(0xFFFCA5A5),
                fontSize = 11.sp,
            )
        }
    }

    SectionCard("内置线稿模板") {
        val rows = TraceTemplates.all.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { tpl ->
                    val selected = state.selectedTemplateId == tpl.id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AccentCyan.copy(alpha = 0.2f) else Color(0x550F172A))
                            .border(
                                1.dp,
                                if (selected) AccentCyan else BorderSoft,
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { TraceStateStore.selectTemplate(tpl.id) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = tpl.name,
                            color = if (selected) TextPrimary else Color(0xFFE2E8F0),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = tpl.category,
                            color = if (selected) AccentCyan else TextSecondary,
                            fontSize = 11.sp,
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    SectionCard("描图提示") {
        Text(
            text = "1. 将头显对准真实纸张，把画框对齐纸角\n2. 建议开启「线稿 + 透明底」仅保留轮廓\n3. 点击右上角「锁定描图」防止误触\n4. 需平铺桌面？切换「桌面投影」进入 MR",
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun CopybookTabContent(state: TraceUiState) {
    var draftText by remember(state.copybookText) { mutableStateOf(state.copybookText) }

    SectionCard("自定义练字内容") {
        BasicTextField(
            value = draftText,
            onValueChange = { draftText = it },
            textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, lineHeight = 19.sp),
            cursorBrush = SolidColor(AccentCyan),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(Color(0x880F172A), RoundedCornerShape(10.dp))
                .border(1.dp, BorderSoft, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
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
            SmallChip("清空") { draftText = "" }
        }
        Text(
            text = "提示：输入单个汉字（如「永」）将自动填满整页练习。",
            color = TextSecondary,
            fontSize = 10.sp,
        )
    }

    SectionCard("内置字帖范本") {
        val rows = CopybookRenderer.presets.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { preset ->
                    val selected = state.isCopybookMode && state.copybookPresetId == preset.id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color(0x33F87171) else Color(0x550F172A))
                            .border(
                                1.dp,
                                if (selected) Color(0xFFF87171) else BorderSoft,
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { TraceStateStore.selectCopybookPreset(preset.id) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = preset.title,
                            color = if (selected) TextPrimary else Color(0xFFE2E8F0),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = preset.category,
                            color = if (selected) Color(0xFFFCA5A5) else TextSecondary,
                            fontSize = 10.sp,
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    SectionCard("描红样式与字体") {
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
                    Text(mode.label, fontSize = 11.sp)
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
                    Text(s.label, fontSize = 11.sp)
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
                    Text(s.label, fontSize = 11.sp)
                }
            }
        }
    }

    SectionCard("字格与排版") {
        LabeledSwitch(
            label = "显示练字格线",
            checked = state.copybookShowGrid,
            onCheckedChange = { TraceStateStore.setCopybookShowGrid(it) },
        )
        LabeledSwitch(
            label = "传统朱红格（关闭为荧光青）",
            checked = state.copybookGridColorRed,
            onCheckedChange = { TraceStateStore.setCopybookGridColorRed(it) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CopybookGridType.entries.take(3).forEach { g ->
                ToggleButton(
                    checked = state.copybookGridType == g,
                    onCheckedChange = { if (it) TraceStateStore.setCopybookGridType(g) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(g.label, fontSize = 11.sp)
                }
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
                ) {
                    Text(g.label, fontSize = 11.sp)
                }
            }
        }
        LabeledSlider(
            label = "每行字数",
            valueText = "${state.copybookColumns} 字/行",
            value = state.copybookColumns.toFloat(),
            range = 3f..10f,
            onValueChange = { TraceStateStore.setCopybookColumns(it.roundToInt()) },
        )
    }
}

@Composable
private fun FilterTabContent(state: TraceUiState) {
    SectionCard("渲染模式") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TraceFilterMode.entries.take(3).forEach { mode ->
                ToggleButton(
                    checked = state.filterMode == mode,
                    onCheckedChange = { if (it) TraceStateStore.setFilterMode(mode) },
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
            TraceFilterMode.entries.drop(3).forEach { mode ->
                ToggleButton(
                    checked = state.filterMode == mode,
                    onCheckedChange = { if (it) TraceStateStore.setFilterMode(mode) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(mode.label, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }

    SectionCard("参数调节") {
        LabeledSwitch(
            label = "白色背景透明（仅保留线条）",
            checked = state.transparentWhite,
            onCheckedChange = { TraceStateStore.setTransparentWhite(it) },
        )
        if (state.filterMode == TraceFilterMode.LINE_ART || state.filterMode == TraceFilterMode.INK_BW) {
            LabeledSlider(
                label = if (state.filterMode == TraceFilterMode.LINE_ART) "线条阈值" else "二值阈值",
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

    SectionCard("线条颜色") {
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
                                if (tint == LineTint.ORIGINAL) Color(0xFF334155) else Color(tint.argb),
                            )
                            .border(
                                if (selected) 2.5.dp else 1.dp,
                                if (selected) AccentCyan else BorderSoft,
                                CircleShape,
                            ),
                    )
                    Text(
                        text = tint.label,
                        color = if (selected) AccentCyan else TextSecondary,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutTabContent(state: TraceUiState) {
    SectionCard("透明度与变换") {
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
            SmallChip("-1°") { TraceStateStore.nudgeRotation(-1f) }
            SmallChip("+1°") { TraceStateStore.nudgeRotation(1f) }
            SmallChip("90°") { TraceStateStore.nudgeRotation(90f) }
            SmallChip("重置") { TraceStateStore.resetTransform() }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToggleButton(
                checked = state.mirrorH,
                onCheckedChange = { TraceStateStore.toggleMirrorH() },
                modifier = Modifier.weight(1f),
            ) { Text("水平翻转", fontSize = 12.sp) }
            ToggleButton(
                checked = state.mirrorV,
                onCheckedChange = { TraceStateStore.toggleMirrorV() },
                modifier = Modifier.weight(1f),
            ) { Text("垂直翻转", fontSize = 12.sp) }
        }
    }

    SectionCard("纸张与参考网格") {
        LabeledSwitch(
            label = "显示纸张对齐角标",
            checked = state.showPaperFrame,
            onCheckedChange = { TraceStateStore.setShowPaperFrame(it) },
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
        Spacer(modifier = Modifier.height(2.dp))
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

@Composable
private fun StageTabContent(
    state: TraceUiState,
    onToggleStage: () -> Unit,
) {
    SectionCard("MR 3D 桌面投射（Mixed 透视）") {
        Text(
            text = "将描图作为真实物理尺寸平面投射到现实空间中，可完全平铺在桌面白纸上或贴合画板倾斜角。",
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        Button(
            onClick = onToggleStage,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = if (state.isStageOpen) "退出 3D 桌面投射" else "开启 3D 桌面投射")
        }
        LabeledSwitch(
            label = "锁定 3D 投影位置",
            checked = state.stageLocked,
            onCheckedChange = { TraceStateStore.toggleStageLocked() },
        )
    }

    SectionCard("快捷倾角预设") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SmallChip("平铺桌面 90°") { TraceStateStore.setStageTiltDeg(90f) }
            SmallChip("画板 30°") { TraceStateStore.setStageTiltDeg(30f) }
            SmallChip("墙面 0°") { TraceStateStore.setStageTiltDeg(0f) }
        }
    }

    SectionCard("真实尺寸与姿态微调") {
        val disabled = state.stageLocked
        if (disabled) {
            Text("当前已锁定投影姿态，关闭锁定后可调整。", color = AccentEmerald, fontSize = 11.sp)
        }
        LabeledSlider(
            label = "纸面宽度 (真实米)",
            valueText = "${(state.stageWidthMeters * 100f).roundToInt()} cm",
            value = state.stageWidthMeters,
            range = 0.12f..0.90f,
            onValueChange = { if (!disabled) TraceStateStore.setStageWidthMeters(it) },
        )
        LabeledSlider(
            label = "前方距离",
            valueText = String.format("%.2f m", state.stageDistance),
            value = state.stageDistance,
            range = 0.30f..1.60f,
            onValueChange = { if (!disabled) TraceStateStore.setStageDistance(it) },
        )
        LabeledSlider(
            label = "高度偏移",
            valueText = String.format("%.2f m", state.stageHeight),
            value = state.stageHeight,
            range = -0.70f..0.50f,
            onValueChange = { if (!disabled) TraceStateStore.setStageHeight(it) },
        )
        LabeledSlider(
            label = "俯仰倾角",
            valueText = "${state.stageTiltDeg.roundToInt()}°",
            value = state.stageTiltDeg,
            range = 0f..90f,
            onValueChange = { if (!disabled) TraceStateStore.setStageTiltDeg(it) },
        )
        LabeledSlider(
            label = "水平偏航",
            valueText = "${state.stageYawDeg.roundToInt()}°",
            value = state.stageYawDeg,
            range = -180f..180f,
            onValueChange = { if (!disabled) TraceStateStore.setStageYawDeg(it) },
        )
        LabeledSlider(
            label = "平面旋转",
            valueText = "${state.stageRollDeg.roundToInt()}°",
            value = state.stageRollDeg,
            range = -180f..180f,
            onValueChange = { if (!disabled) TraceStateStore.setStageRollDeg(it) },
        )
        Button(
            onClick = { if (!disabled) TraceStateStore.resetStagePose() },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("恢复默认 A4 桌面位置")
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg, RoundedCornerShape(14.dp))
            .border(1.dp, BorderSoft.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        content()
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, color = TextSecondary, fontSize = 11.sp)
            Text(text = valueText, color = AccentCyan, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LabeledSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PillButton(
    text: String,
    active: Boolean = false,
    accentColor: Color = AccentCyan,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) accentColor.copy(alpha = 0.24f) else Color(0x551E293B))
            .border(
                1.dp,
                if (active) accentColor else BorderSoft,
                RoundedCornerShape(999.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (active) accentColor else TextPrimary,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun SmallChip(
    text: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x660F172A))
            .border(1.dp, BorderSoft, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = TextPrimary, fontSize = 11.sp)
    }
}

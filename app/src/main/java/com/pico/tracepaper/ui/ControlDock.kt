package com.pico.tracepaper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleButton
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.Material
import com.pico.tracepaper.model.InspectorTab
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.state.TraceStateStore
import com.pico.tracepaper.ui.components.DockColors
import com.pico.tracepaper.ui.tabs.CopybookTabContent
import com.pico.tracepaper.ui.tabs.CoupletTabContent
import com.pico.tracepaper.ui.tabs.FilterTabContent
import com.pico.tracepaper.ui.tabs.ImageTabContent
import com.pico.tracepaper.ui.tabs.LayoutTabContent
import com.pico.tracepaper.ui.tabs.StageTabContent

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
                .clip(RoundedCornerShape(999.dp))
                .backgroundMaterial(enable = true, style = Material.Regular)
                .clickable { TraceStateStore.toggleLocked() }
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(DockColors.AccentEmerald, CircleShape),
            )
            Text(
                text = "解锁",
                color = DockColors.InkPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        return
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .backgroundMaterial(enable = true, style = Material.Regular)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(DockColors.AccentCyan, CircleShape),
            )
            Text(
                text = "灵绘描图",
                color = DockColors.InkPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        ToggleButton(
            checked = false,
            onCheckedChange = { onPickImage() },
        ) { Text("导入", fontSize = 12.sp) }

        ToggleButton(
            checked = state.isCopybookMode,
            onCheckedChange = { TraceStateStore.activateCopybook() },
        ) { Text("字帖", fontSize = 12.sp) }

        ToggleButton(
            checked = state.isCoupletMode,
            onCheckedChange = { TraceStateStore.activateCouplet() },
        ) { Text("春联", fontSize = 12.sp) }

        ToggleButton(
            checked = state.projectionTargetMode == com.pico.tracepaper.model.ProjectionTargetMode.WALL_MURAL && state.activeTab == InspectorTab.STAGE,
            onCheckedChange = {
                TraceStateStore.setProjectionTargetMode(com.pico.tracepaper.model.ProjectionTargetMode.WALL_MURAL)
                TraceStateStore.setActiveTab(InspectorTab.STAGE)
                if (!state.isStageOpen) onToggleStage()
            },
        ) { Text("壁画", fontSize = 12.sp) }

        ToggleButton(
            checked = state.isGhostMode,
            onCheckedChange = { TraceStateStore.toggleGhostMode() },
        ) { Text("纯净", fontSize = 12.sp) }

        ToggleButton(
            checked = state.isStageOpen,
            onCheckedChange = { onToggleStage() },
        ) { Text("投影", fontSize = 12.sp) }

        ToggleButton(
            checked = false,
            onCheckedChange = { TraceStateStore.toggleLocked() },
        ) { Text("锁定", fontSize = 12.sp) }

        ToggleButton(
            checked = state.isPanelExpanded,
            onCheckedChange = { TraceStateStore.togglePanelExpanded() },
        ) { Text(if (state.isPanelExpanded) "收起" else "展开", fontSize = 12.sp) }
    }
}

@Composable
fun InspectorPanel(
    state: TraceUiState,
    onPickImage: () -> Unit,
    onToggleStage: () -> Unit,
    onDragHeader: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(420.dp)
            .clip(RoundedCornerShape(28.dp))
            .backgroundMaterial(enable = true, style = Material.Regular)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Sleek drag grip handle bar so user can freely drag this panel anywhere
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDragHeader(dragAmount.x, dragAmount.y)
                    }
                }
                .padding(top = 2.dp, bottom = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x440F172A)),
            )
        }
        // Flat translucent tab track inside the single outer glass panel (avoids nested material Z-fighting)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DockColors.TabTrackBg)
                .border(1.dp, DockColors.SubtleStroke, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            InspectorTab.entries.forEach { tab ->
                val selected = state.activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) Color(0xCCFFFFFF)
                            else Color.Transparent,
                        )
                        .clickable { TraceStateStore.setActiveTab(tab) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) DockColors.InkPrimary else DockColors.InkSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.activeTab) {
                InspectorTab.IMAGE -> ImageTabContent(state, onPickImage)
                InspectorTab.COPYBOOK -> CopybookTabContent(state)
                InspectorTab.COUPLET -> CoupletTabContent(state, onOpenWallStage = onToggleStage)
                InspectorTab.FILTER -> FilterTabContent(state)
                InspectorTab.LAYOUT -> LayoutTabContent(state)
                InspectorTab.STAGE -> StageTabContent(state, onToggleStage)
            }
        }
    }
}

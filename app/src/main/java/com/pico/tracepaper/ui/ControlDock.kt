package com.pico.tracepaper.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleButton
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.Material
import com.pico.tracepaper.graphics.CopybookRenderer
import com.pico.tracepaper.graphics.CoupletRenderer
import com.pico.tracepaper.graphics.TraceTemplates
import com.pico.tracepaper.model.CopybookGridType
import com.pico.tracepaper.model.CopybookRenderMode
import com.pico.tracepaper.model.CopybookStyle
import com.pico.tracepaper.model.CoupletColorScheme
import com.pico.tracepaper.model.CoupletPart
import com.pico.tracepaper.model.GridMode
import com.pico.tracepaper.model.InspectorTab
import com.pico.tracepaper.model.LineTint
import com.pico.tracepaper.model.PaperPreset
import com.pico.tracepaper.model.TraceFilterMode
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.network.ArticApiClient
import com.pico.tracepaper.network.ArticArtwork
import com.pico.tracepaper.state.TraceStateStore
import kotlin.math.roundToInt

private val AccentCyan = Color(0xFF0EA5E9)
private val AccentEmerald = Color(0xFF10B981)
private val AccentCoral = Color(0xFFEF4444)
private val SectionBg = Color(0x120F172A)
private val TabTrackBg = Color(0x140F172A)
private val SubtleStroke = Color(0x1E0F172A)
private val InkPrimary = Color(0xFF0F172A)
private val InkSecondary = Color(0xFF334155)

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
                    .background(AccentEmerald, CircleShape),
            )
            Text(
                text = "解锁",
                color = InkPrimary,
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
                    .background(AccentCyan, CircleShape),
            )
            Text(
                text = "灵绘描图",
                color = InkPrimary,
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
            checked = state.isGhostMode,
            onCheckedChange = { TraceStateStore.toggleGhostMode() },
        ) { Text("纯净", fontSize = 12.sp) }

        ToggleButton(
            checked = state.isStageOpen,
            onCheckedChange = { onToggleStage() },
        ) { Text("桌面投影", fontSize = 12.sp) }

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
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(420.dp)
            .clip(RoundedCornerShape(26.dp))
            .backgroundMaterial(enable = true, style = Material.Regular)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Flat translucent tab track inside the single outer glass panel (avoids nested material Z-fighting)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TabTrackBg)
                .border(1.dp, SubtleStroke, RoundedCornerShape(14.dp))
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
                        color = if (selected) InkPrimary else InkSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(488.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (state.activeTab) {
                InspectorTab.IMAGE -> ImageTabContent(state, onPickImage)
                InspectorTab.COPYBOOK -> CopybookTabContent(state)
                InspectorTab.COUPLET -> CoupletTabContent(state)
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
    GlassSection("本地图片") {
        Button(
            onClick = onPickImage,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "导入图片")
        }
        state.customImageName?.let { name ->
            Text(
                text = name,
                color = AccentCyan,
                fontSize = 11.sp,
            )
        }
        state.errorMessage?.let { err ->
            Text(
                text = err,
                color = AccentCoral,
                fontSize = 11.sp,
            )
        }
    }

    GlassSection("线稿图库") {
        val rows = TraceTemplates.all.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { tpl ->
                    val selected = !state.isCopybookMode && !state.isCoupletMode && state.selectedTemplateId == tpl.id
                    ToggleButton(
                        checked = selected,
                        onCheckedChange = { TraceStateStore.selectTemplate(tpl.id) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(tpl.name, fontSize = 12.sp)
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    OnlineGallerySection(state)
}

private val OnlineQuickKeywords = listOf("drawing", "flower", "bird", "portrait", "japanese print")

@Composable
private fun OnlineGallerySection(state: TraceUiState) {
    var queryDraft by remember(state.onlineSearchQuery) { mutableStateOf(state.onlineSearchQuery) }

    GlassSection("在线名画/素描图库") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BasicTextField(
                value = queryDraft,
                onValueChange = {
                    queryDraft = it
                    TraceStateStore.setOnlineSearchQuery(it)
                },
                singleLine = true,
                textStyle = TextStyle(color = InkPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(AccentCyan),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x55FFFFFF))
                    .border(1.dp, SubtleStroke, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
            Button(
                onClick = { TraceStateStore.searchOnlineArtworks(queryDraft) },
            ) {
                Text(text = if (state.isSearchingOnline) "搜索中" else "搜索", fontSize = 12.sp)
            }
        }

        // Quick keyword chips (2 compact rows)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OnlineQuickKeywords.take(3).forEach { kw ->
                    ToggleButton(
                        checked = state.onlineSearchQuery.equals(kw, ignoreCase = true) && state.onlineHasSearched,
                        onCheckedChange = {
                            queryDraft = kw
                            TraceStateStore.searchOnlineArtworks(kw)
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(kw, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OnlineQuickKeywords.drop(3).forEach { kw ->
                    ToggleButton(
                        checked = state.onlineSearchQuery.equals(kw, ignoreCase = true) && state.onlineHasSearched,
                        onCheckedChange = {
                            queryDraft = kw
                            TraceStateStore.searchOnlineArtworks(kw)
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(kw, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }

        state.onlineSearchError?.let { msg ->
            Text(
                text = msg,
                color = if (msg.startsWith("未找到")) InkSecondary else AccentCoral,
                fontSize = 11.sp,
            )
        }

        if (state.onlineResults.isNotEmpty()) {
            val rows = state.onlineResults.chunked(2)
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { artwork ->
                        OnlineArtworkCard(
                            artwork = artwork,
                            isImporting = state.importingArtworkId == artwork.id,
                            onClick = { TraceStateStore.importOnlineArtwork(artwork) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineArtworkCard(
    artwork: ArticArtwork,
    isImporting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumb by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = artwork.thumbnailUrl) {
        value = ArticApiClient.loadThumbnail(artwork.thumbnailUrl)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x44FFFFFF))
            .border(1.dp, if (isImporting) AccentCyan else SubtleStroke, RoundedCornerShape(10.dp))
            .clickable(enabled = !isImporting, onClick = onClick)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0x180F172A)),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = thumb
            if (bmp != null) {
                Image(
                    bitmap = remember(bmp) { bmp.asImageBitmap() },
                    contentDescription = artwork.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(text = "···", color = InkSecondary, fontSize = 12.sp)
            }
            if (isImporting) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x990F172A)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "导入中", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        Text(
            text = artwork.title,
            color = InkPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (artwork.artistDisplay.isNotEmpty()) {
            Text(
                text = artwork.artistDisplay,
                color = InkSecondary,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CopybookTabContent(state: TraceUiState) {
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
            cursorBrush = SolidColor(AccentCyan),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x55FFFFFF))
                .border(1.dp, SubtleStroke, RoundedCornerShape(12.dp))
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
                Text(text = "当前笔画", color = InkSecondary, fontSize = 11.sp)
                Text(text = statusText, color = InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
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

@Composable
private fun CoupletTabContent(state: TraceUiState) {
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
        Text(text = label, color = InkSecondary, fontSize = 11.sp, modifier = Modifier.width(28.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = InkPrimary, fontSize = 13.sp),
            cursorBrush = SolidColor(AccentCyan),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x55FFFFFF))
                .border(1.dp, SubtleStroke, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun FilterTabContent(state: TraceUiState) {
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
                                if (selected) AccentCyan else SubtleStroke,
                                CircleShape,
                            ),
                    )
                    Text(
                        text = tint.label,
                        color = if (selected) InkPrimary else InkSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutTabContent(state: TraceUiState) {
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

@Composable
private fun StageTabContent(
    state: TraceUiState,
    onToggleStage: () -> Unit,
) {
    GlassSection("桌面自动吸附") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "状态", color = InkSecondary, fontSize = 11.sp)
            Text(
                text = if (state.detectedTableCount > 0) "${state.deskSnapStatus} (${state.detectedTableCount})" else state.deskSnapStatus,
                color = if (state.isDeskSnapped) AccentEmerald else AccentCyan,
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
        LabeledSwitch("自动吸附桌面", state.autoSnapDesk) { TraceStateStore.setAutoSnapDesk(it) }
        if (state.isStageOpen) {
            Button(
                onClick = { TraceStateStore.triggerResnapDesk() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("重新吸附最近桌面")
            }
        }
        LabeledSwitch("锁定姿态", state.stageLocked) { TraceStateStore.toggleStageLocked() }
    }

    if (!state.autoSnapDesk || !state.isDeskSnapped) {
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

    GlassSection("桌面微调") {
        val disabled = state.stageLocked
        LabeledSlider(
            label = "宽度",
            valueText = "${(state.stageWidthMeters * 100f).roundToInt()} cm",
            value = state.stageWidthMeters,
            range = 0.12f..0.90f,
            onValueChange = { if (!disabled) TraceStateStore.setStageWidthMeters(it) },
        )
        LabeledSlider(
            label = "左右",
            valueText = "${(state.deskOffsetX * 100f).roundToInt()} cm",
            value = state.deskOffsetX,
            range = -0.45f..0.45f,
            onValueChange = { if (!disabled) TraceStateStore.setDeskOffsetX(it) },
        )
        LabeledSlider(
            label = "前后",
            valueText = "${(state.deskOffsetZ * 100f).roundToInt()} cm",
            value = state.deskOffsetZ,
            range = -0.45f..0.45f,
            onValueChange = { if (!disabled) TraceStateStore.setDeskOffsetZ(it) },
        )
        if (!state.autoSnapDesk || !state.isDeskSnapped) {
            LabeledSlider(
                label = "距离",
                valueText = String.format("%.2f m", state.stageDistance),
                value = state.stageDistance,
                range = 0.30f..1.60f,
                onValueChange = { if (!disabled) TraceStateStore.setStageDistance(it) },
            )
            LabeledSlider(
                label = "高度",
                valueText = String.format("%.2f m", state.stageHeight),
                value = state.stageHeight,
                range = -0.70f..0.50f,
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

@Composable
private fun GlassSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SectionBg)
            .border(1.dp, SubtleStroke, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            color = InkPrimary,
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
            Text(text = label, color = InkSecondary, fontSize = 11.sp)
            Text(text = valueText, color = InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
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
        Text(
            text = label,
            color = InkSecondary,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

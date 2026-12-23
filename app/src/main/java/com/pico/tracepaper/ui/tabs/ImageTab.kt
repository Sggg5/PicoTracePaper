package com.pico.tracepaper.ui.tabs

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleButton
import com.pico.tracepaper.graphics.TraceTemplates
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.network.ArticApiClient
import com.pico.tracepaper.network.ArticArtwork
import com.pico.tracepaper.state.TraceStateStore
import com.pico.tracepaper.ui.components.DockColors
import com.pico.tracepaper.ui.components.GlassSection

private val OnlineQuickKeywords = listOf("drawing", "flower", "bird", "portrait", "japanese print")

@Composable
fun ImageTabContent(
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
                color = DockColors.AccentCyan,
                fontSize = 11.sp,
            )
        }
        state.errorMessage?.let { err ->
            Text(
                text = err,
                color = DockColors.AccentCoral,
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
                textStyle = TextStyle(color = DockColors.InkPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(DockColors.AccentCyan),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x55FFFFFF))
                    .border(1.dp, DockColors.SubtleStroke, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
            Button(
                onClick = { TraceStateStore.searchOnlineArtworks(queryDraft) },
            ) {
                Text(text = if (state.isSearchingOnline) "搜索中" else "搜索", fontSize = 12.sp)
            }
        }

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
                color = if (msg.startsWith("未找到")) DockColors.InkSecondary else DockColors.AccentCoral,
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
    val thumb by produceState<Bitmap?>(initialValue = null, key1 = artwork.thumbnailUrl) {
        value = ArticApiClient.loadThumbnail(artwork.thumbnailUrl)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x44FFFFFF))
            .border(1.dp, if (isImporting) DockColors.AccentCyan else DockColors.SubtleStroke, RoundedCornerShape(10.dp))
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
                Text(text = "···", color = DockColors.InkSecondary, fontSize = 12.sp)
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
            color = DockColors.InkPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (artwork.artistDisplay.isNotEmpty()) {
            Text(
                text = artwork.artistDisplay,
                color = DockColors.InkSecondary,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

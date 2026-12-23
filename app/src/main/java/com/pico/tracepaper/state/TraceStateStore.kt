package com.pico.tracepaper.state

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import com.pico.tracepaper.data.HanziStrokeRepository
import com.pico.tracepaper.graphics.CopybookRenderer
import com.pico.tracepaper.graphics.CoupletRenderer
import com.pico.tracepaper.graphics.TraceImageProcessor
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
import com.pico.tracepaper.model.ProjectionTargetMode
import com.pico.tracepaper.model.TraceFilterMode
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.network.ArticApiClient
import com.pico.tracepaper.network.ArticArtwork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object TraceStateStore {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var processJob: Job? = null
    private var onlineSearchJob: Job? = null
    private var strokeFetchJob: Job? = null

    private val _state = MutableStateFlow(TraceUiState())
    val state: StateFlow<TraceUiState> = _state.asStateFlow()

    init {
        selectTemplate("shiba")
    }

    fun selectTemplate(templateId: String) {
        scope.launch {
            _state.update {
                it.copy(
                    isCopybookMode = false,
                    isCoupletMode = false,
                    selectedTemplateId = templateId,
                    customImageName = null,
                    isProcessing = true,
                    errorMessage = null,
                    offsetX = 0f,
                    offsetY = 0f,
                    rotationDeg = 0f,
                    scale = 1f,
                )
            }
            val raw = withContext(Dispatchers.Default) {
                TraceTemplates.render(templateId)
            }
            _state.update { it.copy(sourceBitmap = raw) }
            reprocess()
        }
    }

    fun activateCopybook() {
        _state.update {
            it.copy(
                isCopybookMode = true,
                isCoupletMode = false,
                selectedTemplateId = "",
                customImageName = null,
                paperPreset = PaperPreset.A4_PORTRAIT,
                filterMode = TraceFilterMode.ORIGINAL,
                lineTint = LineTint.ORIGINAL,
                gridMode = GridMode.NONE,
                offsetX = 0f,
                offsetY = 0f,
                rotationDeg = 0f,
                scale = 1f,
                activeTab = InspectorTab.COPYBOOK,
                isPanelExpanded = true,
            )
        }
        renderCopybook()
    }

    fun selectCopybookPreset(presetId: String) {
        val preset = CopybookRenderer.presets.find { it.id == presetId } ?: return
        _state.update {
            it.copy(
                isCopybookMode = true,
                isCoupletMode = false,
                selectedTemplateId = "",
                customImageName = null,
                copybookPresetId = preset.id,
                copybookText = preset.text,
                paperPreset = PaperPreset.A4_PORTRAIT,
                filterMode = TraceFilterMode.ORIGINAL,
                lineTint = LineTint.ORIGINAL,
                gridMode = GridMode.NONE,
                offsetX = 0f,
                offsetY = 0f,
                rotationDeg = 0f,
                scale = 1f,
            )
        }
        renderCopybook()
    }

    fun setCopybookText(text: String) {
        _state.update {
            it.copy(
                isCopybookMode = true,
                copybookPresetId = "",
                copybookText = text,
                filterMode = TraceFilterMode.ORIGINAL,
                lineTint = LineTint.ORIGINAL,
                gridMode = GridMode.NONE,
            )
        }
        renderCopybook()
    }

    fun setCopybookGridType(type: CopybookGridType) {
        _state.update { it.copy(copybookGridType = type, isCopybookMode = true) }
        renderCopybook()
    }

    fun setCopybookStyle(style: CopybookStyle) {
        _state.update { it.copy(copybookStyle = style, isCopybookMode = true) }
        renderCopybook()
    }

    fun setCopybookRenderMode(mode: CopybookRenderMode) {
        _state.update { it.copy(copybookRenderMode = mode, isCopybookMode = true) }
        renderCopybook()
    }

    fun setCopybookColumns(columns: Int) {
        _state.update { it.copy(copybookColumns = columns.coerceIn(3, 10), isCopybookMode = true) }
        renderCopybook()
    }

    fun setCopybookShowGrid(show: Boolean) {
        _state.update { it.copy(copybookShowGrid = show, isCopybookMode = true) }
        renderCopybook()
    }

    fun setCopybookGridColorRed(useRed: Boolean) {
        _state.update { it.copy(copybookGridColorRed = useRed, isCopybookMode = true) }
        renderCopybook()
    }

    fun setCopybookShowStrokeOrder(enabled: Boolean) {
        _state.update {
            it.copy(
                copybookShowStrokeOrder = enabled,
                copybookActiveStrokeIndex = if (enabled) it.copybookActiveStrokeIndex else -1,
                isCopybookMode = true,
            )
        }
        if (enabled) {
            fetchMissingStrokesAndRender()
        } else {
            renderCopybook()
        }
    }

    fun prevCopybookStroke() {
        val total = _state.value.copybookStrokeTotalCount
        if (total <= 0) return
        _state.update {
            val cur = it.copybookActiveStrokeIndex
            val next = if (cur <= 0) total - 1 else cur - 1
            it.copy(copybookActiveStrokeIndex = next)
        }
        renderCopybook()
    }

    fun nextCopybookStroke() {
        val total = _state.value.copybookStrokeTotalCount
        if (total <= 0) return
        _state.update {
            val cur = it.copybookActiveStrokeIndex
            val next = if (cur < 0 || cur >= total - 1) 0 else cur + 1
            it.copy(copybookActiveStrokeIndex = next)
        }
        renderCopybook()
    }

    fun showAllCopybookStrokes() {
        _state.update { it.copy(copybookActiveStrokeIndex = -1) }
        renderCopybook()
    }

    private fun fetchMissingStrokesAndRender() {
        strokeFetchJob?.cancel()
        val snap = _state.value
        strokeFetchJob = scope.launch {
            _state.update { it.copy(copybookStrokeLoading = true) }
            val fetched = HanziStrokeRepository.fetchForText(snap.copybookText)
            val merged = _state.value.copybookStrokeDataMap + fetched
            val firstCjk = _state.value.copybookText.firstOrNull { HanziStrokeRepository.isCjkIdeograph(it) }
            val totalStrokes = firstCjk?.let { merged[it]?.strokes?.size } ?: 0
            _state.update {
                it.copy(
                    copybookStrokeDataMap = merged,
                    copybookStrokeTotalCount = totalStrokes,
                    copybookStrokeLoading = false,
                    copybookActiveStrokeIndex = if (it.copybookActiveStrokeIndex >= totalStrokes) -1 else it.copybookActiveStrokeIndex,
                )
            }
            renderCopybook()
        }
    }

    private fun renderCopybook() {
        val snap = _state.value
        val firstCjk = snap.copybookText.firstOrNull { HanziStrokeRepository.isCjkIdeograph(it) }
        val totalStrokes = firstCjk?.let { snap.copybookStrokeDataMap[it]?.strokes?.size } ?: 0
        if (snap.copybookStrokeTotalCount != totalStrokes) {
            _state.update { it.copy(copybookStrokeTotalCount = totalStrokes) }
        }
        if (snap.copybookShowStrokeOrder) {
            val missingAny = snap.copybookText.any {
                HanziStrokeRepository.isCjkIdeograph(it) && !snap.copybookStrokeDataMap.containsKey(it)
            }
            if (missingAny && !snap.copybookStrokeLoading) {
                fetchMissingStrokesAndRender()
            }
        }
        scope.launch {
            _state.update { it.copy(isProcessing = true, errorMessage = null) }
            val sheet = withContext(Dispatchers.Default) {
                CopybookRenderer.render(
                    rawText = snap.copybookText,
                    gridType = snap.copybookGridType,
                    fontStyle = snap.copybookStyle,
                    renderMode = snap.copybookRenderMode,
                    columns = snap.copybookColumns,
                    showGrid = snap.copybookShowGrid,
                    useRedGrid = snap.copybookGridColorRed,
                    showStrokeOrder = snap.copybookShowStrokeOrder,
                    activeStrokeIndex = snap.copybookActiveStrokeIndex,
                    strokeDataMap = snap.copybookStrokeDataMap,
                )
            }
            _state.update { it.copy(sourceBitmap = sheet) }
            reprocess()
        }
    }

    fun activateCouplet() {
        _state.update {
            it.copy(
                isCoupletMode = true,
                isCopybookMode = false,
                selectedTemplateId = "",
                customImageName = null,
                paperPreset = PaperPreset.FREE,
                filterMode = TraceFilterMode.ORIGINAL,
                lineTint = LineTint.ORIGINAL,
                gridMode = GridMode.NONE,
                offsetX = 0f,
                offsetY = 0f,
                rotationDeg = 0f,
                scale = 1f,
                activeTab = InspectorTab.COUPLET,
                isPanelExpanded = true,
            )
        }
        renderCouplet()
    }

    fun selectCoupletPreset(presetId: String) {
        val preset = CoupletRenderer.presets.find { it.id == presetId } ?: return
        _state.update {
            it.copy(
                isCoupletMode = true,
                isCopybookMode = false,
                coupletPresetId = preset.id,
                coupletUpper = preset.upper,
                coupletLower = preset.lower,
                coupletHorizontal = preset.horizontal,
                paperPreset = PaperPreset.FREE,
                filterMode = TraceFilterMode.ORIGINAL,
                lineTint = LineTint.ORIGINAL,
                gridMode = GridMode.NONE,
            )
        }
        renderCouplet()
    }

    fun setCoupletPart(part: CoupletPart) {
        _state.update {
            it.copy(
                isCoupletMode = true,
                isCopybookMode = false,
                coupletPart = part,
                paperPreset = PaperPreset.FREE,
                filterMode = TraceFilterMode.ORIGINAL,
                lineTint = LineTint.ORIGINAL,
                gridMode = GridMode.NONE,
                offsetX = 0f,
                offsetY = 0f,
                rotationDeg = 0f,
                scale = 1f,
            )
        }
        renderCouplet()
    }

    fun setCoupletTexts(upper: String, lower: String, horizontal: String) {
        _state.update {
            it.copy(
                isCoupletMode = true,
                isCopybookMode = false,
                coupletPresetId = "",
                coupletUpper = upper,
                coupletLower = lower,
                coupletHorizontal = horizontal,
                filterMode = TraceFilterMode.ORIGINAL,
                lineTint = LineTint.ORIGINAL,
                gridMode = GridMode.NONE,
            )
        }
        renderCouplet()
    }

    fun setCoupletColorScheme(scheme: CoupletColorScheme) {
        _state.update { it.copy(coupletColorScheme = scheme, isCoupletMode = true, isCopybookMode = false) }
        renderCouplet()
    }

    fun setCoupletFontStyle(style: CopybookStyle) {
        _state.update { it.copy(coupletFontStyle = style, isCoupletMode = true, isCopybookMode = false) }
        renderCouplet()
    }

    fun setCoupletRenderMode(mode: CopybookRenderMode) {
        _state.update { it.copy(coupletRenderMode = mode, isCoupletMode = true, isCopybookMode = false) }
        renderCouplet()
    }

    fun setCoupletShowGrid(show: Boolean) {
        _state.update { it.copy(coupletShowGrid = show, isCoupletMode = true, isCopybookMode = false) }
        renderCouplet()
    }

    fun setCoupletFuInverted(inverted: Boolean) {
        _state.update { it.copy(coupletFuInverted = inverted, isCoupletMode = true, isCopybookMode = false) }
        renderCouplet()
    }

    fun prepareCoupletOnWall() = _state.update {
        val defaultWidth = when (it.coupletPart) {
            CoupletPart.UPPER, CoupletPart.LOWER -> 0.24f
            CoupletPart.HORIZONTAL -> 0.85f
            CoupletPart.FU -> 0.36f
            CoupletPart.FULL_SET -> 1.25f
        }
        it.copy(
            isCoupletMode = true,
            isCopybookMode = false,
            projectionTargetMode = ProjectionTargetMode.WALL_MURAL,
            stageWidthMeters = defaultWidth,
            stageDistance = 1.60f,
            stageHeight = 0.0f,
            stageTiltDeg = 0f,
            autoSnapDesk = true,
            showWallCalibrationMarks = false,
            resnapCounter = it.resnapCounter + 1,
        )
    }

    private fun renderCouplet() {
        val snap = _state.value
        scope.launch {
            _state.update { it.copy(isProcessing = true, errorMessage = null) }
            val sheet = withContext(Dispatchers.Default) {
                CoupletRenderer.render(
                    part = snap.coupletPart,
                    upperText = snap.coupletUpper,
                    lowerText = snap.coupletLower,
                    horizontalText = snap.coupletHorizontal,
                    colorScheme = snap.coupletColorScheme,
                    fontStyle = snap.coupletFontStyle,
                    renderMode = snap.coupletRenderMode,
                    showGrid = snap.coupletShowGrid,
                    fuInverted = snap.coupletFuInverted,
                )
            }
            _state.update { it.copy(sourceBitmap = sheet, processedBitmap = sheet, isProcessing = false) }
        }
    }

    fun loadFromUri(context: Context, uri: Uri) {
        scope.launch {
            _state.update { it.copy(isProcessing = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    val decoded = ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                    val normalized = TraceImageProcessor.normalizeBitmap(decoded)
                    val displayName = queryDisplayName(context, uri) ?: "已导入图片"
                    normalized to displayName
                }
            }
            result.onSuccess { (bmp, name) ->
                _state.update {
                    it.copy(
                        isCopybookMode = false,
                        isCoupletMode = false,
                        selectedTemplateId = "",
                        customImageName = name,
                        sourceBitmap = bmp,
                        filterMode = TraceFilterMode.LINE_ART,
                        transparentWhite = true,
                        lineTint = if (it.lineTint == LineTint.ORIGINAL) LineTint.CYAN else it.lineTint,
                        opacity = 0.85f,
                        offsetX = 0f,
                        offsetY = 0f,
                        rotationDeg = 0f,
                        scale = 1f,
                    )
                }
                reprocess()
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage = "导入图片失败：${err.message ?: "无法读取文件"}",
                    )
                }
            }
        }
    }

    fun loadFromRemoteBitmap(name: String, bitmap: Bitmap) {
        val maxDim = if (_state.value.projectionTargetMode == ProjectionTargetMode.WALL_MURAL) 2400 else 1024
        val normalized = TraceImageProcessor.normalizeBitmap(bitmap, maxDim = maxDim)
        _state.update {
            it.copy(
                isCopybookMode = false,
                isCoupletMode = false,
                selectedTemplateId = "",
                customImageName = name,
                sourceBitmap = normalized,
                filterMode = TraceFilterMode.LINE_ART,
                transparentWhite = true,
                lineTint = if (it.lineTint == LineTint.ORIGINAL) LineTint.CYAN else it.lineTint,
                opacity = 0.85f,
                offsetX = 0f,
                offsetY = 0f,
                rotationDeg = 0f,
                scale = 1f,
                errorMessage = null,
                importingArtworkId = null,
            )
        }
        reprocess()
    }

    fun setOnlineSearchQuery(query: String) {
        _state.update { it.copy(onlineSearchQuery = query) }
    }

    fun searchOnlineArtworks(query: String = _state.value.onlineSearchQuery) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        onlineSearchJob?.cancel()
        onlineSearchJob = scope.launch {
            _state.update {
                it.copy(
                    onlineSearchQuery = trimmed,
                    isSearchingOnline = true,
                    onlineSearchError = null,
                    onlineHasSearched = true,
                )
            }
            val result = ArticApiClient.searchArtworks(trimmed)
            result.onSuccess { items ->
                _state.update {
                    it.copy(
                        isSearchingOnline = false,
                        onlineResults = items,
                        onlineSearchError = if (items.isEmpty()) "未找到相关作品" else null,
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isSearchingOnline = false,
                        onlineResults = emptyList(),
                        onlineSearchError = "搜索失败：${err.message ?: "网络异常"}",
                    )
                }
            }
        }
    }

    fun importOnlineArtwork(artwork: ArticArtwork) {
        if (_state.value.importingArtworkId != null) return
        scope.launch {
            _state.update {
                it.copy(
                    importingArtworkId = artwork.id,
                    onlineSearchError = null,
                )
            }
            val isMural = _state.value.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
            val result = if (isMural) {
                // Prefer 2400px mural image when projecting onto walls; fallback cleanly to 1200px
                ArticApiClient.downloadBitmap(artwork.muralImageUrl).recoverCatching {
                    ArticApiClient.downloadBitmap(artwork.fullImageUrl).getOrThrow()
                }
            } else {
                ArticApiClient.downloadBitmap(artwork.fullImageUrl)
            }
            result.onSuccess { bmp ->
                loadFromRemoteBitmap(artwork.title, bmp)
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        importingArtworkId = null,
                        onlineSearchError = "导入失败：${err.message ?: "网络异常"}",
                    )
                }
            }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun reprocess() {
        processJob?.cancel()
        val snap = _state.value
        val src = snap.sourceBitmap ?: return
        processJob = scope.launch {
            _state.update { it.copy(isProcessing = true) }
            val processed: Bitmap = withContext(Dispatchers.Default) {
                TraceImageProcessor.process(
                    source = src,
                    filterMode = snap.filterMode,
                    edgeThreshold = snap.edgeThreshold,
                    contrast = snap.contrast,
                    lineTint = snap.lineTint,
                    transparentWhite = snap.transparentWhite,
                    mirrorH = snap.mirrorH,
                    mirrorV = snap.mirrorV,
                )
            }
            _state.update { it.copy(processedBitmap = processed, isProcessing = false) }
        }
    }

    fun setFilterMode(mode: TraceFilterMode) {
        _state.update { it.copy(filterMode = mode) }
        reprocess()
    }

    fun setEdgeThreshold(value: Float) {
        _state.update { it.copy(edgeThreshold = value.coerceIn(0.05f, 0.70f)) }
        reprocess()
    }

    fun setContrast(value: Float) {
        _state.update { it.copy(contrast = value.coerceIn(0.5f, 2.5f)) }
        reprocess()
    }

    fun setLineTint(tint: LineTint) {
        _state.update { it.copy(lineTint = tint) }
        reprocess()
    }

    fun setTransparentWhite(enabled: Boolean) {
        _state.update { it.copy(transparentWhite = enabled) }
        reprocess()
    }

    fun toggleMirrorH() {
        _state.update { it.copy(mirrorH = !it.mirrorH) }
        reprocess()
    }

    fun toggleMirrorV() {
        _state.update { it.copy(mirrorV = !it.mirrorV) }
        reprocess()
    }

    fun setOpacity(value: Float) = _state.update { it.copy(opacity = value.coerceIn(0.05f, 1.0f)) }
    fun setScale(value: Float) = _state.update {
        val s = value.coerceIn(0.3f, 3.0f)
        it.copy(scale = s)
    }

    fun setRotation(deg: Float) = _state.update {
        val wrapped = wrapAngle(deg)
        it.copy(rotationDeg = wrapped, stageRollDeg = wrapped)
    }

    fun nudgeRotation(delta: Float) = _state.update {
        val wrapped = wrapAngle(it.rotationDeg + delta)
        it.copy(rotationDeg = wrapped, stageRollDeg = wrapped)
    }

    fun applyTransformGesture(panX: Float, panY: Float, zoom: Float, rotationChange: Float) {
        _state.update {
            if (it.isLocked) {
                it
            } else {
                it.copy(
                    offsetX = it.offsetX + panX,
                    offsetY = it.offsetY + panY,
                    scale = (it.scale * zoom).coerceIn(0.3f, 3.0f),
                    rotationDeg = wrapAngle(it.rotationDeg + rotationChange),
                )
            }
        }
    }

    fun resetTransform() = _state.update {
        it.copy(scale = 1f, rotationDeg = 0f, offsetX = 0f, offsetY = 0f, mirrorH = false, mirrorV = false).also {
            reprocess()
        }
    }

    fun setGridMode(mode: GridMode) = _state.update { it.copy(gridMode = mode) }
    fun setPaperPreset(preset: PaperPreset) = _state.update { it.copy(paperPreset = preset) }
    fun setPreviewFrameScale(scale: Float) = _state.update { it.copy(previewFrameScale = scale.coerceIn(0.40f, 1.00f)) }
    fun setShowPaperFrame(show: Boolean) = _state.update { it.copy(showPaperFrame = show) }

    fun toggleLocked() = _state.update {
        val next = !it.isLocked
        it.copy(isLocked = next, isPanelExpanded = if (next) false else it.isPanelExpanded)
    }

    fun toggleGhostMode() = _state.update { it.copy(isGhostMode = !it.isGhostMode) }
    fun togglePanelExpanded() = _state.update { it.copy(isPanelExpanded = !it.isPanelExpanded) }
    fun setActiveTab(tab: InspectorTab) = _state.update { it.copy(activeTab = tab, isPanelExpanded = true) }

    fun setStageOpen(open: Boolean) = _state.update {
        val isWall = it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
        it.copy(
            isStageOpen = open,
            isDeskSnapped = if (!open) false else it.isDeskSnapped,
            deskSnapStatus = if (open) {
                when {
                    !it.autoSnapDesk -> "手动定位"
                    isWall -> "扫描墙面中"
                    else -> "扫描桌面中"
                }
            } else {
                "未开启"
            },
        )
    }

    fun setProjectionTargetMode(mode: ProjectionTargetMode) = _state.update {
        val isWall = mode == ProjectionTargetMode.WALL_MURAL
        val newWidth = if (isWall) {
            (if (it.stageWidthMeters < 0.50f) 2.50f else it.stageWidthMeters).coerceIn(0.50f, 5.00f)
        } else {
            (if (it.stageWidthMeters > 0.90f) 0.297f else it.stageWidthMeters).coerceIn(0.12f, 0.90f)
        }
        val newDist = if (isWall) {
            (if (it.stageDistance < 0.90f) 2.00f else it.stageDistance).coerceIn(0.50f, 5.00f)
        } else {
            (if (it.stageDistance > 1.60f) 0.52f else it.stageDistance).coerceIn(0.30f, 1.60f)
        }
        val offsetBound = if (isWall) 2.00f else 0.45f
        it.copy(
            projectionTargetMode = mode,
            stageWidthMeters = newWidth,
            stageDistance = newDist,
            stageHeight = if (isWall) 0.0f else -0.22f,
            stageTiltDeg = if (isWall) 0f else 90f,
            deskOffsetX = it.deskOffsetX.coerceIn(-offsetBound, offsetBound),
            deskOffsetZ = it.deskOffsetZ.coerceIn(-offsetBound, offsetBound),
            isDeskSnapped = false,
            deskSnapStatus = if (!it.isStageOpen) "未开启" else if (isWall) "扫描墙面中" else "扫描桌面中",
            showWallCalibrationMarks = if (isWall) true else it.showWallCalibrationMarks,
            resnapCounter = it.resnapCounter + 1,
        )
    }

    fun setAutoSnapDesk(enabled: Boolean) = _state.update {
        val isWall = it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
        it.copy(
            autoSnapDesk = enabled,
            deskSnapStatus = when {
                !enabled -> "手动定位"
                it.isDeskSnapped -> if (isWall) "已吸附墙面" else "已吸附桌面"
                else -> if (isWall) "扫描墙面中" else "扫描桌面中"
            },
        )
    }

    fun setDeskSnapState(snapped: Boolean, status: String, tableCount: Int) = _state.update {
        it.copy(
            isDeskSnapped = snapped,
            deskSnapStatus = status,
            detectedTableCount = tableCount,
        )
    }

    fun triggerResnapDesk() = _state.update {
        it.copy(
            autoSnapDesk = true,
            deskOffsetX = 0f,
            deskOffsetZ = 0f,
            resnapCounter = it.resnapCounter + 1,
        )
    }

    fun setDeskOffsetX(m: Float) = _state.update {
        val bound = if (it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL) 2.00f else 0.45f
        it.copy(deskOffsetX = m.coerceIn(-bound, bound))
    }

    fun setDeskOffsetZ(m: Float) = _state.update {
        val bound = if (it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL) 2.00f else 0.45f
        it.copy(deskOffsetZ = m.coerceIn(-bound, bound))
    }

    fun setStageDistance(m: Float) = _state.update {
        val minD = if (it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL) 0.50f else 0.30f
        val maxD = if (it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL) 5.00f else 1.60f
        it.copy(stageDistance = m.coerceIn(minD, maxD))
    }

    fun setStageHeight(m: Float) = _state.update {
        val bound = if (it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL) 2.00f else 0.70f
        it.copy(stageHeight = m.coerceIn(-bound, bound))
    }

    fun setStageWidthMeters(m: Float) = _state.update {
        val minW = if (it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL) 0.18f else 0.12f
        val maxW = if (it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL) 5.00f else 0.90f
        it.copy(stageWidthMeters = m.coerceIn(minW, maxW))
    }

    fun setShowWallCalibrationMarks(enabled: Boolean) = _state.update {
        it.copy(showWallCalibrationMarks = enabled)
    }

    fun setWallGridStepMeters(step: Float) = _state.update {
        it.copy(wallGridStepMeters = step.coerceIn(0.25f, 1.0f))
    }

    fun applyHighContrastLine(tint: LineTint) {
        _state.update {
            it.copy(
                filterMode = TraceFilterMode.LINE_ART,
                lineTint = tint,
                transparentWhite = true,
                opacity = 0.95f,
            )
        }
        reprocess()
    }

    fun selectBundledMural(
        context: Context,
        assetPath: String,
        title: String,
        defaultWidthMeters: Float = 3.5f,
    ) {
        scope.launch {
            _state.update { it.copy(isProcessing = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(assetPath).use { stream ->
                        BitmapFactory.decodeStream(stream)
                            ?: error("无法解码内置壁画")
                    }
                }.map { TraceImageProcessor.normalizeBitmap(it, maxDim = 2400) }
            }
            result.onSuccess { bmp ->
                _state.update {
                    it.copy(
                        isCopybookMode = false,
                        isCoupletMode = false,
                        selectedTemplateId = "",
                        customImageName = title,
                        sourceBitmap = bmp,
                        filterMode = TraceFilterMode.ORIGINAL,
                        lineTint = LineTint.ORIGINAL,
                        transparentWhite = false,
                        opacity = 0.85f,
                        projectionTargetMode = ProjectionTargetMode.WALL_MURAL,
                        stageWidthMeters = defaultWidthMeters.coerceIn(0.50f, 5.00f),
                        stageDistance = if (it.stageDistance < 1.2f) 2.2f else it.stageDistance.coerceIn(0.50f, 5.00f),
                        stageTiltDeg = 0f,
                        showWallCalibrationMarks = true,
                        offsetX = 0f,
                        offsetY = 0f,
                        rotationDeg = 0f,
                        scale = 1f,
                        resnapCounter = it.resnapCounter + 1,
                    )
                }
                reprocess()
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage = "加载壁画失败：${err.message ?: "未知错误"}",
                    )
                }
            }
        }
    }

    fun setStageTiltDeg(deg: Float) = _state.update { it.copy(stageTiltDeg = deg.coerceIn(0f, 90f)) }
    fun setStageYawDeg(deg: Float) = _state.update { it.copy(stageYawDeg = wrapAngle(deg)) }
    fun setStageRollDeg(deg: Float) = _state.update {
        val wrapped = wrapAngle(deg)
        it.copy(stageRollDeg = wrapped, rotationDeg = wrapped)
    }
    fun toggleStageLocked() = _state.update { it.copy(stageLocked = !it.stageLocked) }

    fun applyStageTransformGesture(
        deltaX: Float,
        deltaY: Float,
        deltaZ: Float,
        scaleMultiplier: Float,
        deltaRollDeg: Float,
    ) = _state.update {
        if (it.stageLocked || it.isLocked) return@update it
        val isWall = it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
        val offsetBound = if (isWall) 2.00f else 0.45f
        val yBound = if (isWall) 1.50f else 0.60f
        val minW = if (isWall) 0.18f else 0.12f
        val maxW = if (isWall) 5.00f else 0.90f
        it.copy(
            deskOffsetX = (it.deskOffsetX + deltaX).coerceIn(-offsetBound, offsetBound),
            deskOffsetY = (it.deskOffsetY + deltaY).coerceIn(-yBound, yBound),
            deskOffsetZ = (it.deskOffsetZ + deltaZ).coerceIn(-offsetBound, offsetBound),
            stageWidthMeters = (it.stageWidthMeters * scaleMultiplier).coerceIn(minW, maxW),
            stageRollDeg = wrapAngle(it.stageRollDeg + deltaRollDeg),
            rotationDeg = wrapAngle(it.stageRollDeg + deltaRollDeg),
        )
    }

    fun resetStagePose() = _state.update {
        val isWall = it.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
        it.copy(
            deskOffsetX = 0f,
            deskOffsetY = 0f,
            deskOffsetZ = 0f,
            stageDistance = if (isWall) 2.00f else 0.52f,
            stageHeight = if (isWall) 0.0f else -0.22f,
            stageWidthMeters = if (isWall) 2.50f else 0.297f,
            stageTiltDeg = if (isWall) 0f else 90f,
            stageYawDeg = 0f,
            stageRollDeg = 0f,
            resnapCounter = it.resnapCounter + 1,
        )
    }

    fun clearError() = _state.update { it.copy(errorMessage = null) }

    private fun wrapAngle(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }
}

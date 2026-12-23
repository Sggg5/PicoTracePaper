package com.pico.tracepaper.model

import android.graphics.Bitmap
import com.pico.tracepaper.data.HanziStrokeData
import com.pico.tracepaper.network.ArticArtwork

enum class TraceFilterMode(val label: String) {
    ORIGINAL("原图"),
    LINE_ART("线稿"),
    INK_BW("二值"),
    GRAYSCALE("灰度"),
    INVERT("反色"),
}

enum class PaperPreset(
    val label: String,
    val aspectRatio: Float?,
    val dimensionText: String,
) {
    FREE("自由", null, "自由画幅"),
    A4_PORTRAIT("A4 竖", 210f / 297f, "210 × 297 mm"),
    A4_LANDSCAPE("A4 横", 297f / 210f, "297 × 210 mm"),
    A5_PORTRAIT("A5 竖", 148f / 210f, "148 × 210 mm"),
    SQUARE("1:1", 1f, "正方形"),
}

enum class GridMode(val label: String, val divisions: Int) {
    NONE("无网格", 0),
    THIRDS("三分法", 3),
    GRID_4X4("4×4", 4),
    GRID_8X8("8×8", 8),
}

enum class LineTint(val label: String, val argb: Int) {
    ORIGINAL("原色", 0x00000000),
    BLACK("墨黑", 0xFF111318.toInt()),
    CHARCOAL("炭灰", 0xFF475569.toInt()),
    CYAN("荧光青", 0xFF00E5FF.toInt()),
    VERMILION("暖红", 0xFFFF5252.toInt()),
    WHITE("纯白", 0xFFFFFFFF.toInt()),
}

enum class CopybookGridType(val label: String) {
    NONE("无格"),
    TIAN("田字格"),
    MI("米字格"),
    JIU("九宫格"),
    HUI("回宫格"),
    LINED("横线格"),
}

enum class CopybookStyle(val label: String) {
    BRUSH_KAI("毛笔楷书"),
    RUNNING_SCRIPT("志莽行书"),
    SERIF("宋体"),
    STANDARD("黑体"),
}

enum class CopybookRenderMode(val label: String) {
    TRACE_SOLID("淡色描红"),
    OUTLINE("空心轮廓"),
}

data class CopybookPreset(
    val id: String,
    val title: String,
    val category: String,
    val text: String,
)

enum class CoupletPart(val label: String) {
    UPPER("上联"),
    LOWER("下联"),
    HORIZONTAL("横批"),
    FU("福字"),
    FULL_SET("全副"),
}

enum class CoupletColorScheme(val label: String) {
    TRANSPARENT_GOLD("透明描金"),
    TRANSPARENT_BLACK("透明墨黑"),
    TRANSPARENT_WHITE("透明纯白"),
    RED_GOLD("红底描金"),
}

data class CoupletPreset(
    val id: String,
    val title: String,
    val upper: String,
    val lower: String,
    val horizontal: String,
)

enum class ProjectionTargetMode(val label: String) {
    DESK("桌面描图"),
    WALL_MURAL("壁画涂鸦"),
}

enum class InspectorTab(val label: String) {
    IMAGE("图库"),
    COPYBOOK("字帖"),
    COUPLET("春联"),
    FILTER("滤镜"),
    LAYOUT("构图"),
    STAGE("投影"),
}

data class TraceTemplate(
    val id: String,
    val name: String,
    val category: String,
    val width: Int = 900,
    val height: Int = 900,
)

data class TraceUiState(
    val selectedTemplateId: String = "shiba",
    val customImageName: String? = null,
    val sourceBitmap: Bitmap? = null,
    val processedBitmap: Bitmap? = null,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null,

    // Online public-domain gallery (Art Institute of Chicago)
    val onlineSearchQuery: String = "drawing",
    val isSearchingOnline: Boolean = false,
    val onlineResults: List<ArticArtwork> = emptyList(),
    val onlineHasSearched: Boolean = false,
    val onlineSearchError: String? = null,
    val importingArtworkId: Int? = null,

    // Copybook (字帖) options
    val isCopybookMode: Boolean = false,
    val copybookPresetId: String = "jingyesi",
    val copybookText: String = "床前明月光，疑是地上霜。举头望明月，低头思故乡。",
    val copybookGridType: CopybookGridType = CopybookGridType.MI,
    val copybookStyle: CopybookStyle = CopybookStyle.BRUSH_KAI,
    val copybookRenderMode: CopybookRenderMode = CopybookRenderMode.OUTLINE,
    val copybookColumns: Int = 5,
    val copybookShowGrid: Boolean = true,
    val copybookGridColorRed: Boolean = true,
    val copybookShowStrokeOrder: Boolean = false,
    val copybookActiveStrokeIndex: Int = -1,
    val copybookStrokeTotalCount: Int = 0,
    val copybookStrokeLoading: Boolean = false,
    val copybookStrokeDataMap: Map<Char, HanziStrokeData> = emptyMap(),

    // Spring Festival Couplet (春联) options
    val isCoupletMode: Boolean = false,
    val coupletPresetId: String = "spring_return",
    val coupletUpper: String = "春回大地千山秀",
    val coupletLower: String = "日暖神州万物荣",
    val coupletHorizontal: String = "春回大地",
    val coupletPart: CoupletPart = CoupletPart.UPPER,
    val coupletColorScheme: CoupletColorScheme = CoupletColorScheme.TRANSPARENT_GOLD,
    val coupletFontStyle: CopybookStyle = CopybookStyle.BRUSH_KAI,
    val coupletRenderMode: CopybookRenderMode = CopybookRenderMode.OUTLINE,
    val coupletShowGrid: Boolean = true,
    val coupletFuInverted: Boolean = false,

    // Filter options
    val filterMode: TraceFilterMode = TraceFilterMode.LINE_ART,
    val edgeThreshold: Float = 0.22f,
    val contrast: Float = 1.25f,
    val lineTint: LineTint = LineTint.CYAN,
    val transparentWhite: Boolean = true,

    // Planar tracing transform
    val opacity: Float = 0.78f,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val mirrorH: Boolean = false,
    val mirrorV: Boolean = false,

    // Guides & chrome
    val gridMode: GridMode = GridMode.THIRDS,
    val paperPreset: PaperPreset = PaperPreset.A4_PORTRAIT,
    val previewFrameScale: Float = 1.0f,
    val showPaperFrame: Boolean = true,
    val isLocked: Boolean = false,
    val isGhostMode: Boolean = false,
    val isPanelExpanded: Boolean = true,
    val activeTab: InspectorTab = InspectorTab.IMAGE,

    // 3D Mixed MR Stage projection & automatic desk/wall snapping
    val isStageOpen: Boolean = false,
    val projectionTargetMode: ProjectionTargetMode = ProjectionTargetMode.DESK,
    val autoSnapDesk: Boolean = true,
    val isDeskSnapped: Boolean = false,
    val deskSnapStatus: String = "未开启",
    val detectedTableCount: Int = 0,
    val deskOffsetX: Float = 0f,
    val deskOffsetY: Float = 0f,
    val deskOffsetZ: Float = 0f,
    val resnapCounter: Int = 0,
    val stageDistance: Float = 0.52f,
    val stageHeight: Float = -0.22f,
    val stageWidthMeters: Float = 0.297f,
    val stageTiltDeg: Float = 90f,
    val stageYawDeg: Float = 0f,
    val stageRollDeg: Float = 0f,
    val stageLocked: Boolean = false,

    // Wall mural / graffiti calibration
    val showWallCalibrationMarks: Boolean = true,
    val wallGridStepMeters: Float = 0.5f,
)

package com.pico.tracepaper.content

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.OpenStageResult
import com.pico.spatial.ui.platform.containers.StageStyle
import com.pico.tracepaper.platform.ImagePickerBridge
import com.pico.tracepaper.stage.DESK_PROJECTION_STAGE_ID
import com.pico.tracepaper.state.TraceStateStore
import com.pico.tracepaper.ui.InspectorPanel
import com.pico.tracepaper.ui.TopActionBar
import com.pico.tracepaper.ui.TraceCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun HomePage() {
    val state by TraceStateStore.state.collectAsState()
    val context = LocalContext.current
    val navigator = LocalSpatialNavigator.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Free-floating drag offsets for the control bar and inspector panel
    var panelOffsetX by remember { mutableFloatStateOf(0f) }
    var panelOffsetY by remember { mutableFloatStateOf(0f) }
    var barOffsetX by remember { mutableFloatStateOf(0f) }
    var barOffsetY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY && TraceStateStore.state.value.isStageOpen) {
                coroutineScope.launch(Dispatchers.Main.immediate) {
                    navigator.closeStage()
                    TraceStateStore.setStageOpen(false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openImagePicker = {
        val ok = ImagePickerBridge.openPicker { uri ->
            TraceStateStore.loadFromUri(context, uri)
        }
        if (!ok) {
            TraceStateStore.clearError()
        }
    }

    val toggleStage = {
        coroutineScope.launch {
            if (state.isStageOpen) {
                navigator.closeStage()
                TraceStateStore.setStageOpen(false)
            } else {
                ImagePickerBridge.requestSpatialDataPermission { granted ->
                    coroutineScope.launch {
                        val res = navigator.openStage(DESK_PROJECTION_STAGE_ID, StageStyle.Mixed)
                        if (res is OpenStageResult.Allowed) {
                            TraceStateStore.setStageOpen(true)
                            if (!granted) {
                                TraceStateStore.setDeskSnapState(false, "无空间权限", 0)
                            }
                        }
                    }
                }
            }
        }
        Unit
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
    ) {
        // Show 2D Planar TraceCanvas only when 3D Stage projection is closed
        // (avoids showing a duplicate miniature box underneath the 3D desk/wall projection)
        if (!state.isStageOpen) {
            TraceCanvas(
                state = state,
                onTransform = { px, py, zoom, rot ->
                    TraceStateStore.applyTransformGesture(px, py, zoom, rot)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Freely draggable InspectorPanel (anchored below TopActionBar so they never overlap)
        if (state.isPanelExpanded && !state.isLocked) {
            InspectorPanel(
                state = state,
                onPickImage = openImagePicker,
                onToggleStage = toggleStage,
                onDragHeader = { dx, dy ->
                    panelOffsetX += dx
                    panelOffsetY += dy
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 72.dp, end = 8.dp, bottom = 12.dp)
                    .offset { IntOffset(panelOffsetX.roundToInt(), panelOffsetY.roundToInt()) },
            )
        }

        // Freely draggable floating TopActionBar (collapses to unlock pill when locked)
        Box(
            modifier = Modifier
                .align(if (state.isLocked) Alignment.TopEnd else Alignment.TopCenter)
                .offset {
                    if (state.isLocked) IntOffset.Zero
                    else IntOffset(barOffsetX.roundToInt(), barOffsetY.roundToInt())
                }
                .pointerInput(state.isLocked) {
                    if (!state.isLocked) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            barOffsetX += dragAmount.x
                            barOffsetY += dragAmount.y
                        }
                    }
                },
        ) {
            TopActionBar(
                state = state,
                onPickImage = openImagePicker,
                onToggleStage = toggleStage,
            )
        }
    }
}

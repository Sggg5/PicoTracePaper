package com.pico.tracepaper.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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

@Composable
fun HomePage() {
    val state by TraceStateStore.state.collectAsState()
    val context = LocalContext.current
    val navigator = LocalSpatialNavigator.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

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

    // Strict non-overlapping Column + Row layout:
    // - TopActionBar always sits cleanly above workspace with generous gap
    // - TraceCanvas and InspectorPanel never collide or clip outside window bounds
    // - When 3D Stage is open, TraceCanvas is hidden to avoid duplicate miniature box
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = if (state.isLocked) Alignment.CenterEnd else Alignment.Center,
        ) {
            TopActionBar(
                state = state,
                onPickImage = openImagePicker,
                onToggleStage = toggleStage,
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (!state.isStageOpen) {
                TraceCanvas(
                    state = state,
                    onTransform = { px, py, zoom, rot ->
                        TraceStateStore.applyTransformGesture(px, py, zoom, rot)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            if (state.isPanelExpanded && !state.isLocked) {
                InspectorPanel(
                    state = state,
                    onPickImage = openImagePicker,
                    onToggleStage = toggleStage,
                    modifier = Modifier.fillMaxHeight(),
                )
            }
        }
    }
}

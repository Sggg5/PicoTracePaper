package com.pico.tracepaper.stage

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialTextureParameter
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureCreateOption
import com.pico.spatial.core.ecs.resource.TextureEncoding
import com.pico.spatial.core.ecs.resource.TextureMipmapMode
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.sense.base.AnchorUpdate
import com.pico.spatial.sense.base.SemanticLabelType
import com.pico.spatial.sense.base.TrackingState
import com.pico.spatial.sense.plane.PlaneAnchor
import com.pico.spatial.sense.plane.PlaneOrientation
import com.pico.spatial.sense.plane.PlaneTrackingManager
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.tracepaper.model.GridMode
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.platform.ImagePickerBridge
import com.pico.tracepaper.state.TraceStateStore
import kotlinx.coroutines.CancellationException
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sqrt

const val DESK_PROJECTION_STAGE_ID = "DeskProjectionStage"

@Composable
fun DeskProjectionStage() {
    val state by TraceStateStore.state.collectAsState()
    val holder = remember { ProjectionEntityHolder() }

    DisposableEffect(holder) {
        holder.startPlaneTracking()
        onDispose { holder.close() }
    }

    LaunchedEffect(state.resnapCounter) {
        if (state.resnapCounter > 0) {
            holder.resnapToBestDesk()
        }
    }

    LaunchedEffect(
        state.processedBitmap,
        state.opacity,
        state.showPaperFrame,
        state.gridMode,
        state.autoSnapDesk,
        state.deskOffsetX,
        state.deskOffsetZ,
        state.stageWidthMeters,
        state.stageDistance,
        state.stageHeight,
        state.stageTiltDeg,
        state.stageYawDeg,
        state.stageRollDeg,
    ) {
        holder.update(state)
    }

    SpatialView(modifier = Modifier.fillMaxSize()) { content, _ ->
        content.addEntity(holder.root)
        holder.update(state)
    }
}

private class ProjectionEntityHolder : AutoCloseable {
    val root = Entity()
    private val planeEntity = Entity().also { root.addChild(it) }
    private var currentMesh: MeshResource? = null
    private var currentMaterial: UnlitMaterial? = null
    private var currentTexture: TextureResource? = null
    private var lastBitmapKey: Int = 0
    private var lastWidth: Float = -1f
    private var lastHeight: Float = -1f
    private var closed = false

    // Detected real-world plane anchors (for automatic desk snapping)
    private val anchors = LinkedHashMap<UUID, PlaneAnchor>()
    private var activeDeskAnchorId: UUID? = null
    private var trackingSubscription: AutoCloseable? = null
    private var trackingStarted = false

    fun startPlaneTracking() {
        if (!ImagePickerBridge.hasSpatialDataPermission()) {
            TraceStateStore.setDeskSnapState(false, "无空间权限", 0)
            return
        }
        runCatching {
            val sub = PlaneTrackingManager.subscribeAnchorUpdate { update ->
                if (closed) return@subscribeAnchorUpdate
                val anchor = update.anchor
                when (update.event) {
                    AnchorUpdate.Event.ADDED,
                    AnchorUpdate.Event.UPDATED -> {
                        if (isCandidateDesk(anchor)) {
                            synchronized(anchors) {
                                anchors[anchor.anchorUUID] = anchor
                            }
                            if (activeDeskAnchorId == null || activeDeskAnchorId == anchor.anchorUUID) {
                                resnapToBestDesk()
                            } else {
                                reportTableCount()
                            }
                        }
                    }
                    AnchorUpdate.Event.REMOVED -> {
                        val removed = synchronized(anchors) {
                            anchors.remove(anchor.anchorUUID) != null
                        }
                        if (removed && activeDeskAnchorId == anchor.anchorUUID) {
                            activeDeskAnchorId = null
                            resnapToBestDesk()
                        } else if (removed) {
                            reportTableCount()
                        }
                    }
                    else -> Unit
                }
            }
            trackingSubscription = AutoCloseable { runCatching { sub.cancel() } }
            PlaneTrackingManager.start()
            trackingStarted = true
            TraceStateStore.setDeskSnapState(false, "扫描桌面中", 0)
        }.onFailure { err ->
            if (err !is CancellationException) {
                TraceStateStore.setDeskSnapState(false, "平面检测不可用", 0)
            }
        }
    }

    private fun isCandidateDesk(anchor: PlaneAnchor): Boolean {
        val isTable = anchor.semantics == SemanticLabelType.TABLE
        val isHorizontalUp = anchor.planeOrientation == PlaneOrientation.HORIZONTAL_UPWARD
        val area = anchor.boundingBoxSize.x * anchor.boundingBoxSize.y
        return isTable || (isHorizontalUp && area >= 0.14f)
    }

    fun resnapToBestDesk() {
        val snapshot = synchronized(anchors) { anchors.values.toList() }
        if (snapshot.isEmpty()) {
            activeDeskAnchorId = null
            if (TraceStateStore.state.value.autoSnapDesk) {
                TraceStateStore.setDeskSnapState(false, "扫描桌面中", 0)
            }
            return
        }

        // Prioritize semantic TABLE planes first; tie-break by closest horizontal distance to origin
        val best = snapshot.sortedWith(
            compareByDescending<PlaneAnchor> { it.semantics == SemanticLabelType.TABLE }
                .thenBy { horizontalDist(it.transform.position) },
        ).first()

        activeDeskAnchorId = best.anchorUUID
        val label = if (best.semantics == SemanticLabelType.TABLE) "已吸附桌面" else "已吸附水平面"
        TraceStateStore.setDeskSnapState(true, label, snapshot.size)
        update(TraceStateStore.state.value)
    }

    private fun reportTableCount() {
        val count = synchronized(anchors) { anchors.size }
        val snapped = activeDeskAnchorId != null
        val cur = TraceStateStore.state.value.deskSnapStatus
        TraceStateStore.setDeskSnapState(snapped, if (snapped) cur else "扫描桌面中", count)
    }

    private fun horizontalDist(v: Vector3): Float = sqrt(v.x * v.x + v.z * v.z)

    fun update(state: TraceUiState) {
        if (closed) return

        val bmp = state.processedBitmap ?: return
        val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        val widthM = state.stageWidthMeters.coerceIn(0.12f, 0.90f)
        val heightM = (widthM / aspect).coerceIn(0.12f, 1.20f)

        // Update mesh only when physical dimensions change
        if (abs(widthM - lastWidth) > 0.002f || abs(heightM - lastHeight) > 0.002f) {
            val mesh = MeshResource.createPlane(widthM, heightM)
            currentMesh = mesh
            lastWidth = widthM
            lastHeight = heightM
        }

        // Update texture when image / frame / grid changes
        val texKey = arrayOf<Any>(
            bmp.hashCode(),
            state.showPaperFrame,
            state.gridMode.ordinal,
        ).contentHashCode()

        if (currentTexture == null || texKey != lastBitmapKey) {
            val composite = composeStageBitmap(bmp, state.showPaperFrame, state.gridMode)
            val texture = TextureResource.create(
                composite,
                TextureCreateOption().apply {
                    name = "trace_projection_tex"
                    textureEncoding = TextureEncoding.SRGB
                    mipmapMode = TextureMipmapMode.NONE
                },
            )
            currentTexture = texture
            lastBitmapKey = texKey
        }

        val mat = currentMaterial ?: UnlitMaterial.create().also { currentMaterial = it }
        mat.setBlendingMode(BlendingMode.TRANSPARENT)
        mat.setBaseColor(Color4(1f, 1f, 1f, state.opacity.coerceIn(0.05f, 1f)))
        currentTexture?.let { mat.setBaseColorTextureParameter(MaterialTextureParameter(it)) }

        currentMesh?.let { mesh ->
            planeEntity.components.set(ModelComponent(mesh, mat))
        }

        val transform = planeEntity.components[TransformComponent::class.java] ?: TransformComponent()
        val snappedAnchor = if (state.autoSnapDesk) {
            activeDeskAnchorId?.let { id -> synchronized(anchors) { anchors[id] } }
        } else {
            null
        }

        if (snappedAnchor != null) {
            // Snap flat onto detected tabletop with +4 mm hover to avoid Z-fighting
            val localAnchorPos = root.convertPositionFrom(snappedAnchor.transform.position, null)
            transform.setPosition(
                Vector3(
                    localAnchorPos.x + state.deskOffsetX,
                    localAnchorPos.y + 0.004f,
                    localAnchorPos.z + state.deskOffsetZ,
                ),
            )
            // Lay the vertical plane flat facing upward (+Y) and apply user roll/yaw adjustment
            val flatQuat = EulerAngles(
                pitch = -90f,
                yaw = state.stageYawDeg,
                roll = state.stageRollDeg,
            ).toQuat()
            transform.setQuaternion(flatQuat)
        } else {
            // Manual floating placement fallback
            transform.setPosition(
                Vector3(
                    state.deskOffsetX,
                    state.stageHeight,
                    -state.stageDistance + state.deskOffsetZ,
                ),
            )
            transform.setQuaternion(
                EulerAngles(
                    pitch = -state.stageTiltDeg,
                    yaw = state.stageYawDeg,
                    roll = state.stageRollDeg,
                ).toQuat(),
            )
        }
        planeEntity.components.set(transform)
    }

    private fun composeStageBitmap(
        source: Bitmap,
        showFrame: Boolean,
        gridMode: GridMode,
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()

        if (gridMode != GridMode.NONE) {
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(110, 0, 229, 255)
                strokeWidth = (minOf(w, h) * 0.0025f).coerceAtLeast(1.5f)
            }
            for (i in 1 until gridMode.divisions) {
                val x = w * (i.toFloat() / gridMode.divisions)
                val y = h * (i.toFloat() / gridMode.divisions)
                c.drawLine(x, 0f, x, h, gridPaint)
                c.drawLine(0f, y, w, y, gridPaint)
            }
        }

        if (showFrame) {
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(210, 0, 229, 255)
                strokeWidth = (minOf(w, h) * 0.007f).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
            }
            val len = minOf(w, h) * 0.07f
            val pad = framePaint.strokeWidth
            c.drawLine(pad, pad, pad + len, pad, framePaint)
            c.drawLine(pad, pad, pad, pad + len, framePaint)
            c.drawLine(w - pad, pad, w - pad - len, pad, framePaint)
            c.drawLine(w - pad, pad, w - pad, pad + len, framePaint)
            c.drawLine(pad, h - pad, pad + len, h - pad, framePaint)
            c.drawLine(pad, h - pad, pad, h - pad - len, framePaint)
            c.drawLine(w - pad, h - pad, w - pad - len, h - pad, framePaint)
            c.drawLine(w - pad, h - pad, w - pad, h - pad - len, framePaint)
        }
        return out
    }

    override fun close() {
        closed = true
        runCatching { trackingSubscription?.close() }
        trackingSubscription = null
        if (trackingStarted) {
            runCatching {
                if (PlaneTrackingManager.state == TrackingState.RUNNING) {
                    PlaneTrackingManager.stop()
                }
            }
            trackingStarted = false
        }
        synchronized(anchors) { anchors.clear() }
        activeDeskAnchorId = null
        currentTexture = null
        currentMaterial = null
        currentMesh = null
    }
}

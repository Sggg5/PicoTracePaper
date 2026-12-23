package com.pico.tracepaper.stage

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialTextureParameter
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.TextureCreateOption
import com.pico.spatial.core.ecs.resource.TextureEncoding
import com.pico.spatial.core.ecs.resource.TextureMipmapMode
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.sense.base.AnchorUpdate
import com.pico.spatial.sense.base.SemanticLabelType
import com.pico.spatial.sense.base.TrackingState
import com.pico.spatial.sense.plane.PlaneAnchor
import com.pico.spatial.sense.plane.PlaneOrientation
import com.pico.spatial.sense.plane.PlaneTrackingManager
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTransformGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import com.pico.tracepaper.model.GridMode
import com.pico.tracepaper.model.ProjectionTargetMode
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.platform.ImagePickerBridge
import com.pico.tracepaper.state.TraceStateStore
import kotlinx.coroutines.CancellationException
import java.util.UUID
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

const val DESK_PROJECTION_STAGE_ID = "DeskProjectionStage"

@Composable
fun DeskProjectionStage() {
    val state by TraceStateStore.state.collectAsState()
    val holder = remember { ProjectionEntityHolder() }
    val context = LocalContext.current
    val density = LocalDensity.current
    val lengthConverter = LocalPhysicalLengthConverter.current

    DisposableEffect(holder) {
        holder.startPlaneTracking()
        onDispose { holder.close() }
    }

    LaunchedEffect(state.resnapCounter, state.projectionTargetMode) {
        holder.resnapToBestTarget()
    }

    LaunchedEffect(
        state.processedBitmap,
        state.opacity,
        state.showPaperFrame,
        state.gridMode,
        state.projectionTargetMode,
        state.showWallCalibrationMarks,
        state.wallGridStepMeters,
        state.autoSnapDesk,
        state.deskOffsetX,
        state.deskOffsetY,
        state.deskOffsetZ,
        state.stageWidthMeters,
        state.stageDistance,
        state.stageHeight,
        state.stageTiltDeg,
        state.stageYawDeg,
        state.stageRollDeg,
        state.stageLocked,
        state.isLocked,
    ) {
        holder.update(state)
    }

    val isFrozen = state.stageLocked || state.isLocked

    // Native PICO OS 6 direct 3D manipulation:
    // - 1 hand pinch / 1 controller ray drag: slide smoothly across desk or wall
    // - 2 hands pinch / 2 controllers: simultaneously scale & twist-rotate
    SpatialView(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isFrozen, state.projectionTargetMode) {
                if (isFrozen) return@pointerInput
                detectSpatialTransformGesture(
                    context = context,
                    targetedToEntity = TargetEntity.any(),
                ) { value ->
                    val current = TraceStateStore.state.value
                    if (current.stageLocked || current.isLocked) return@detectSpatialTransformGesture

                    val pxToM = { px: Float ->
                        val dpVal = px / density.density
                        val meters = runCatching {
                            lengthConverter.dpToLength(dpVal.dp, LengthUnit.Meters)
                        }.getOrElse { dpVal * 0.0008f }
                        if (meters == 0f && px != 0f) dpVal * 0.0008f else meters
                    }

                    val dxMeters = pxToM(value.dragAmount.x)
                    val dyMeters = pxToM(value.dragAmount.y)
                    val dzMeters = pxToM(value.dragAmount.z)

                    val isWall = current.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
                    val deltaOffsetX = dxMeters
                    val deltaOffsetY = if (isWall) 0f else -dyMeters
                    val deltaOffsetZ = if (isWall) -dyMeters else dzMeters

                    val q = value.rotation.toQuaternion()
                    // Twist angle around the plane normal (approximate Z-axis roll in degrees)
                    val deltaRollRad = 2f * atan2(q.z, q.w)
                    val deltaRollDeg = Math.toDegrees(deltaRollRad.toDouble()).toFloat()

                    val safeScale = if (value.scaleValue.isFinite() && value.scaleValue > 0.01f) {
                        value.scaleValue
                    } else {
                        1f
                    }

                    TraceStateStore.applyStageTransformGesture(
                        deltaX = deltaOffsetX,
                        deltaY = deltaOffsetY,
                        deltaZ = deltaOffsetZ,
                        scaleMultiplier = safeScale,
                        deltaRollDeg = if (abs(deltaRollDeg) < 45f) deltaRollDeg else 0f,
                    )
                }
            },
    ) { content, _ ->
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
    private var lastLocked: Boolean? = null
    private var closed = false

    // Detected real-world plane anchors (tables & walls)
    private val anchors = LinkedHashMap<UUID, PlaneAnchor>()
    private var activeAnchorId: UUID? = null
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
                        if (isRelevantPlane(anchor)) {
                            synchronized(anchors) {
                                anchors[anchor.anchorUUID] = anchor
                            }
                            val state = TraceStateStore.state.value
                            if (!(state.stageLocked || state.isLocked) && (activeAnchorId == null || activeAnchorId == anchor.anchorUUID)) {
                                resnapToBestTarget()
                            } else {
                                reportPlaneCount()
                            }
                        }
                    }
                    AnchorUpdate.Event.REMOVED -> {
                        val removed = synchronized(anchors) {
                            anchors.remove(anchor.anchorUUID) != null
                        }
                        if (removed && !(TraceStateStore.state.value.stageLocked || TraceStateStore.state.value.isLocked) && activeAnchorId == anchor.anchorUUID) {
                            activeAnchorId = null
                            resnapToBestTarget()
                        } else if (removed) {
                            reportPlaneCount()
                        }
                    }
                    else -> Unit
                }
            }
            trackingSubscription = AutoCloseable { runCatching { sub.cancel() } }
            PlaneTrackingManager.start()
            trackingStarted = true
            val isWall = TraceStateStore.state.value.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
            TraceStateStore.setDeskSnapState(false, if (isWall) "扫描墙面中" else "扫描桌面中", 0)
        }.onFailure { err ->
            if (err !is CancellationException) {
                TraceStateStore.setDeskSnapState(false, "平面检测不可用", 0)
            }
        }
    }

    private fun isRelevantPlane(anchor: PlaneAnchor): Boolean =
        isCandidateDesk(anchor) || isCandidateWall(anchor)

    private fun isCandidateDesk(anchor: PlaneAnchor): Boolean {
        val isTable = anchor.semantics == SemanticLabelType.TABLE
        val isHorizontalUp = anchor.planeOrientation == PlaneOrientation.HORIZONTAL_UPWARD
        val area = anchor.boundingBoxSize.x * anchor.boundingBoxSize.y
        return isTable || (isHorizontalUp && area >= 0.14f)
    }

    private fun isCandidateWall(anchor: PlaneAnchor): Boolean {
        val isWall = anchor.semantics == SemanticLabelType.WALL
        val isVertical = anchor.planeOrientation == PlaneOrientation.VERTICAL
        val area = anchor.boundingBoxSize.x * anchor.boundingBoxSize.y
        return isWall || (isVertical && area >= 0.40f)
    }

    fun resnapToBestTarget() {
        val state = TraceStateStore.state.value
        if (state.stageLocked || state.isLocked) return

        val isWall = state.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
        val candidates = synchronized(anchors) {
            anchors.values.filter { if (isWall) isCandidateWall(it) else isCandidateDesk(it) }
        }

        if (candidates.isEmpty()) {
            activeAnchorId = null
            if (state.autoSnapDesk) {
                val msg = if (isWall) "未检测到墙面，使用手动定位" else "扫描桌面中"
                TraceStateStore.setDeskSnapState(false, msg, 0)
            }
            return
        }

        val best = if (isWall) {
            candidates.sortedWith(
                compareByDescending<PlaneAnchor> { it.semantics == SemanticLabelType.WALL }
                    .thenBy { horizontalDist(it.transform.position) },
            ).first()
        } else {
            candidates.sortedWith(
                compareByDescending<PlaneAnchor> { it.semantics == SemanticLabelType.TABLE }
                    .thenBy { horizontalDist(it.transform.position) },
            ).first()
        }

        activeAnchorId = best.anchorUUID
        val label = if (isWall) {
            if (best.semantics == SemanticLabelType.WALL) "已吸附墙面" else "已吸附垂直面"
        } else {
            if (best.semantics == SemanticLabelType.TABLE) "已吸附桌面" else "已吸附水平面"
        }
        TraceStateStore.setDeskSnapState(true, label, candidates.size)
        update(TraceStateStore.state.value)
    }

    private fun reportPlaneCount() {
        val state = TraceStateStore.state.value
        val isWall = state.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
        val count = synchronized(anchors) {
            anchors.values.count { if (isWall) isCandidateWall(it) else isCandidateDesk(it) }
        }
        val snapped = activeAnchorId != null
        val cur = state.deskSnapStatus
        TraceStateStore.setDeskSnapState(
            snapped,
            if (snapped) cur else if (isWall) "未检测到墙面，使用手动定位" else "扫描桌面中",
            count,
        )
    }

    private fun horizontalDist(v: Vector3): Float = sqrt(v.x * v.x + v.z * v.z)

    private fun computeWallFacingNormal(
        anchor: PlaneAnchor,
        wallRot: com.pico.spatial.core.math.Quat,
        localAnchorPos: Vector3,
    ): Vector3 {
        // 1) Derive true geometric normal from anchor polygon vertices when available
        val verts = anchor.vertices
        var rawNormal: Vector3? = null
        if (verts.size >= 3) {
            val v0 = verts[0]
            var bestLen = 0f
            for (i in 1 until verts.size) {
                val e1x = verts[i].x - v0.x
                val e1y = verts[i].y - v0.y
                val e1z = verts[i].z - v0.z
                for (j in i + 1 until verts.size) {
                    val e2x = verts[j].x - v0.x
                    val e2y = verts[j].y - v0.y
                    val e2z = verts[j].z - v0.z
                    val cx = e1y * e2z - e1z * e2y
                    val cy = e1z * e2x - e1x * e2z
                    val cz = e1x * e2y - e1y * e2x
                    val len = sqrt(cx * cx + cy * cy + cz * cz)
                    if (len > bestLen) {
                        bestLen = len
                        rawNormal = Vector3(cx / len, cy / len, cz / len)
                    }
                }
            }
        }

        val worldNormal = if (rawNormal != null) {
            rotateVec(wallRot, rawNormal!!)
        } else {
            // Fallback: pick whichever rotated basis axis is most horizontal (perpendicular to wall)
            val candidates = listOf(
                rotateVec(wallRot, Vector3(0f, 0f, 1f)),
                rotateVec(wallRot, Vector3(0f, 1f, 0f)),
                rotateVec(wallRot, Vector3(1f, 0f, 0f)),
            )
            candidates.minByOrNull { abs(it.y) } ?: Vector3(0f, 0f, 1f)
        }

        // Flatten to pure horizontal vector so the wall mural/couplet stays strictly plumb & upright
        val hLen = sqrt(worldNormal.x * worldNormal.x + worldNormal.z * worldNormal.z)
        val nx: Float
        val nz: Float
        if (hLen > 0.001f) {
            nx = worldNormal.x / hLen
            nz = worldNormal.z / hLen
        } else {
            nx = 0f
            nz = 1f
        }

        // Ensure the normal faces toward the user origin (0, y, 0)
        val dotTowardUser = nx * (-localAnchorPos.x) + nz * (-localAnchorPos.z)
        return if (dotTowardUser < 0f) Vector3(-nx, 0f, -nz) else Vector3(nx, 0f, nz)
    }

    private fun rotateVec(q: com.pico.spatial.core.math.Quat, v: Vector3): Vector3 {
        val uvx = q.y * v.z - q.z * v.y
        val uvy = q.z * v.x - q.x * v.z
        val uvz = q.x * v.y - q.y * v.x
        val uuvx = q.y * uvz - q.z * uvy
        val uuvy = q.z * uvx - q.x * uvz
        val uuvz = q.x * uvy - q.y * uvx
        return Vector3(
            v.x + 2f * (q.w * uvx + uuvx),
            v.y + 2f * (q.w * uvy + uuvy),
            v.z + 2f * (q.w * uvz + uuvz),
        )
    }

    private fun updateInteractionBox(widthM: Float, heightM: Float, locked: Boolean) {
        if (locked) {
            if (lastLocked != true) {
                planeEntity.components.remove(InteractableComponent::class.java)
                planeEntity.components.remove(CollisionComponent::class.java)
                lastLocked = true
            }
            return
        }
        val needsRebuild = lastLocked != false ||
            abs(widthM - lastWidth) > 0.02f ||
            abs(heightM - lastHeight) > 0.02f
        if (needsRebuild) {
            planeEntity.components.set(InteractableComponent())
            // Thin 5 cm collision slab makes hand-pinch & controller-ray grabbing effortless
            planeEntity.components.set(
                CollisionComponent(
                    collisionShape = listOf(
                        ShapeResource.createBox(Vector3(widthM.coerceAtLeast(0.15f), heightM.coerceAtLeast(0.15f), 0.05f)),
                    ),
                    physicsMaterial = PhysicsMaterialResource(),
                ),
            )
            lastLocked = false
        }
    }

    fun update(state: TraceUiState) {
        if (closed) return

        val bmp = state.processedBitmap ?: return
        val isWall = state.projectionTargetMode == ProjectionTargetMode.WALL_MURAL
        val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)

        val minW = if (isWall) 0.18f else 0.12f
        val maxW = if (isWall) 5.00f else 0.90f
        val maxH = if (isWall) 6.00f else 1.20f
        val widthM = state.stageWidthMeters.coerceIn(minW, maxW)
        val heightM = (widthM / aspect).coerceIn(0.12f, maxH)

        val isFrozen = state.stageLocked || state.isLocked

        // Rebuild mesh when size changes significantly (> 4mm) — keep smooth scale transform between updates
        val needsMeshRebuild = currentMesh == null ||
            (!isFrozen && (abs(widthM - lastWidth) > 0.004f || abs(heightM - lastHeight) > 0.004f))
        if (needsMeshRebuild) {
            val mesh = MeshResource.createPlane(widthM, heightM)
            currentMesh = mesh
            updateInteractionBox(widthM, heightM, isFrozen)
            lastWidth = widthM
            lastHeight = heightM
        } else if (lastLocked != isFrozen) {
            updateInteractionBox(lastWidth.coerceAtLeast(minW), lastHeight.coerceAtLeast(0.12f), isFrozen)
        }

        // Update texture when image / frame / grid / mural calibration settings change
        val texKey = arrayOf<Any>(
            bmp.hashCode(),
            state.showPaperFrame,
            state.gridMode.ordinal,
            isWall,
            state.showWallCalibrationMarks,
            state.wallGridStepMeters,
            (widthM * 20f).toInt(),
            (heightM * 20f).toInt(),
        ).contentHashCode()

        if (currentTexture == null || texKey != lastBitmapKey) {
            val composite = composeStageBitmap(
                source = bmp,
                showFrame = state.showPaperFrame,
                gridMode = state.gridMode,
                isWallMural = isWall,
                showWallCalibration = state.showWallCalibrationMarks,
                wallGridStepMeters = state.wallGridStepMeters,
                widthMeters = widthM,
                heightMeters = heightM,
            )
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

        // Freeze transform completely when locked (either top-bar lock or stage lock)
        if (isFrozen) return

        val transform = planeEntity.components[TransformComponent::class.java] ?: TransformComponent()
        val snappedAnchor = if (state.autoSnapDesk) {
            activeAnchorId?.let { id -> synchronized(anchors) { anchors[id] } }
        } else {
            null
        }

        if (snappedAnchor != null) {
            val localAnchorPos = root.convertPositionFrom(snappedAnchor.transform.position, null)
            if (isWall) {
                // Compute the true geometric wall normal directly from anchor vertices (fallback to rotated +Y/+Z).
                // This avoids any mismatch in PlaneAnchor local-axis conventions so the plane lies strictly flush on the wall.
                val wallRot = root.convertRotationFrom(snappedAnchor.transform.rotation.toQuat(), null)
                val facingNormal = computeWallFacingNormal(snappedAnchor, wallRot, localAnchorPos)
                val wallYawRad = atan2(facingNormal.x, facingNormal.z)
                val wallYawDeg = Math.toDegrees(wallYawRad.toDouble()).toFloat()

                // Right vector along the wall surface for horizontal left/right nudging
                val rightX = kotlin.math.cos(wallYawRad)
                val rightZ = -kotlin.math.sin(wallYawRad)

                // Hover +12 mm along the wall's outward normal toward the user (never behind the wall)
                transform.setPosition(
                    Vector3(
                        localAnchorPos.x + rightX * state.deskOffsetX + facingNormal.x * 0.012f,
                        localAnchorPos.y + state.deskOffsetZ,
                        localAnchorPos.z + rightZ * state.deskOffsetX + facingNormal.z * 0.012f,
                    ),
                )
                transform.setQuaternion(
                    EulerAngles(
                        pitch = 0f,
                        yaw = wallYawDeg + state.stageYawDeg,
                        roll = state.stageRollDeg,
                    ).toQuat(),
                )
            } else {
                // Snap flat onto detected tabletop with +4 mm hover + optional Y lift (拿高拿低)
                transform.setPosition(
                    Vector3(
                        localAnchorPos.x + state.deskOffsetX,
                        localAnchorPos.y + 0.004f + state.deskOffsetY,
                        localAnchorPos.z + state.deskOffsetZ,
                    ),
                )
                transform.setQuaternion(
                    EulerAngles(
                        pitch = -90f,
                        yaw = state.stageYawDeg,
                        roll = state.stageRollDeg,
                    ).toQuat(),
                )
            }
        } else {
            // Manual floating placement fallback
            if (isWall) {
                transform.setPosition(
                    Vector3(
                        state.deskOffsetX,
                        state.stageHeight + state.deskOffsetZ,
                        -state.stageDistance,
                    ),
                )
            } else {
                transform.setPosition(
                    Vector3(
                        state.deskOffsetX,
                        state.stageHeight + state.deskOffsetY,
                        -state.stageDistance + state.deskOffsetZ,
                    ),
                )
            }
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
        isWallMural: Boolean,
        showWallCalibration: Boolean,
        wallGridStepMeters: Float,
        widthMeters: Float,
        heightMeters: Float,
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()

        if (isWallMural && showWallCalibration) {
            val stepM = wallGridStepMeters.coerceIn(0.25f, 1.0f)
            val pxPerMeterX = w / widthMeters.coerceAtLeast(0.1f)
            val pxPerMeterY = h / heightMeters.coerceAtLeast(0.1f)
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(145, 0, 229, 255)
                strokeWidth = (minOf(w, h) * 0.0022f).coerceAtLeast(1.5f)
                pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
            }
            var mx = stepM
            while (mx < widthMeters - 0.01f) {
                val x = mx * pxPerMeterX
                c.drawLine(x, 0f, x, h, gridPaint)
                mx += stepM
            }
            var my = stepM
            while (my < heightMeters - 0.01f) {
                val y = my * pxPerMeterY
                c.drawLine(0f, y, w, y, gridPaint)
                my += stepM
            }

            val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(235, 0, 229, 255)
                strokeWidth = (minOf(w, h) * 0.006f).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
            }
            val reticlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(240, 250, 204, 21)
                style = Paint.Style.STROKE
                strokeWidth = (minOf(w, h) * 0.004f).coerceAtLeast(2.2f)
            }
            val pad = markPaint.strokeWidth * 2f
            val len = minOf(w, h) * 0.075f
            val r = minOf(w, h) * 0.022f
            val corners = listOf(
                Triple(pad, pad, 1f to 1f),
                Triple(w - pad, pad, -1f to 1f),
                Triple(pad, h - pad, 1f to -1f),
                Triple(w - pad, h - pad, -1f to -1f),
            )
            for ((cx, cy, dir) in corners) {
                c.drawLine(cx, cy, cx + dir.first * len, cy, markPaint)
                c.drawLine(cx, cy, cx, cy + dir.second * len, markPaint)
                val rx = cx + dir.first * r * 1.4f
                val ry = cy + dir.second * r * 1.4f
                c.drawCircle(rx, ry, r, reticlePaint)
                c.drawLine(rx - r * 1.4f, ry, rx + r * 1.4f, ry, reticlePaint)
                c.drawLine(rx, ry - r * 1.4f, rx, ry + r * 1.4f, reticlePaint)
            }

            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(230, 0, 229, 255)
                textSize = (minOf(w, h) * 0.024f).coerceIn(18f, 38f)
                isFakeBoldText = true
            }
            val label = String.format("%.2fm × %.2fm · %.2fm格", widthMeters, heightMeters, stepM)
            c.drawText(label, pad + len * 0.5f, h - pad - 12f, badgePaint)
            return out
        }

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
        activeAnchorId = null
        currentTexture = null
        currentMaterial = null
        currentMesh = null
    }
}

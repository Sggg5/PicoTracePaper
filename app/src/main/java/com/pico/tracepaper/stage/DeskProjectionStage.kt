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
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.tracepaper.model.GridMode
import com.pico.tracepaper.model.TraceUiState
import com.pico.tracepaper.state.TraceStateStore

const val DESK_PROJECTION_STAGE_ID = "DeskProjectionStage"

@Composable
fun DeskProjectionStage() {
    val state by TraceStateStore.state.collectAsState()
    val holder = remember { ProjectionEntityHolder() }

    DisposableEffect(holder) {
        onDispose { holder.close() }
    }

    LaunchedEffect(
        state.processedBitmap,
        state.opacity,
        state.showPaperFrame,
        state.gridMode,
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

    fun update(state: TraceUiState) {
        if (closed) return

        val bmp = state.processedBitmap ?: return
        val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        val widthM = state.stageWidthMeters.coerceIn(0.12f, 0.90f)
        val heightM = (widthM / aspect).coerceIn(0.12f, 1.20f)

        // Update mesh only when physical dimensions change
        if (kotlin.math.abs(widthM - lastWidth) > 0.002f || kotlin.math.abs(heightM - lastHeight) > 0.002f) {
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

        // Place in front of user (-Z) at desk height
        val transform = planeEntity.components[TransformComponent::class.java] ?: TransformComponent()
        transform.setPosition(
            Vector3(
                0f,
                state.stageHeight,
                -state.stageDistance,
            ),
        )
        // Tilt 90° lays the vertical plane flat onto a horizontal desk surface
        transform.setQuaternion(
            EulerAngles(
                pitch = -state.stageTiltDeg,
                yaw = state.stageYawDeg,
                roll = state.stageRollDeg,
            ).toQuat(),
        )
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
            // Top-left
            c.drawLine(pad, pad, pad + len, pad, framePaint)
            c.drawLine(pad, pad, pad, pad + len, framePaint)
            // Top-right
            c.drawLine(w - pad, pad, w - pad - len, pad, framePaint)
            c.drawLine(w - pad, pad, w - pad, pad + len, framePaint)
            // Bottom-left
            c.drawLine(pad, h - pad, pad + len, h - pad, framePaint)
            c.drawLine(pad, h - pad, pad, h - pad - len, framePaint)
            // Bottom-right
            c.drawLine(w - pad, h - pad, w - pad - len, h - pad, framePaint)
            c.drawLine(w - pad, h - pad, w - pad, h - pad - len, framePaint)
        }
        return out
    }

    override fun close() {
        closed = true
        currentTexture = null
        currentMaterial = null
        currentMesh = null
    }
}

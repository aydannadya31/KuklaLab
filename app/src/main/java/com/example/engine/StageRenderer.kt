package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.model.BodyPartId
import com.example.model.JointId
import com.example.model.NormalizedRig
import com.example.model.PuppetAssets
import com.example.model.StageTheme
import com.example.model.Vec2
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * High-craft Android Canvas renderer used for both 60fps Jetpack Compose display
 * and crisp offscreen PNG snapshot export.
 */
object StageRenderer {

    private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(210, 45, 212, 191) // NeonMint
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
    }
    private val jointFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(240, 255, 107, 53) // ElectricTangerine
        style = Paint.Style.FILL
    }
    private val jointStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val tetherPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 45, 212, 191)
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
    }
    private val tetherGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(80, 45, 212, 191)
        style = Paint.Style.FILL
    }

    private val drawOrder = BodyPartId.entries.sortedBy { it.zOrder }
    private val spriteMatrix = Matrix()

    fun drawStage(
        canvas: Canvas,
        width: Float,
        height: Float,
        theme: StageTheme,
        assets: PuppetAssets?,
        joints: Map<JointId, Vec2>,
        bitmapToWorldScale: Float,
        showSkeleton: Boolean,
        grabbedJoint: JointId?,
        pointerTarget: Vec2?
    ) {
        drawBackdrop(canvas, width, height, theme)

        if (assets == null || joints.isEmpty()) return

        // Floor shadow anchored directly beneath the character's pelvis
        val pelvis = joints[JointId.PELVIS]
        if (pelvis != null) {
            val floorY = height * 0.93f
            val altitude = (floorY - pelvis.y).coerceAtLeast(0f)
            val shadowScale = (1f - (altitude / (height * 0.95f))).coerceIn(0.35f, 1.05f)
            val shadowRadiusX = width * 0.19f * shadowScale
            val shadowRadiusY = height * 0.024f * shadowScale
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    pelvis.x,
                    floorY + 4f,
                    shadowRadiusX.coerceAtLeast(10f),
                    Color.argb((125 * shadowScale).toInt().coerceIn(25, 140), 0, 0, 0),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.save()
            canvas.scale(1f, shadowRadiusY / shadowRadiusX.coerceAtLeast(1f), pelvis.x, floorY + 4f)
            canvas.drawCircle(pelvis.x, floorY + 4f, shadowRadiusX, shadowPaint)
            canvas.restore()
        }

        // Compute derived world hip sockets matching PhotoRigProcessor
        val neck = joints[JointId.NECK] ?: return
        val lShoulder = joints[JointId.LEFT_SHOULDER] ?: return
        val rShoulder = joints[JointId.RIGHT_SHOULDER] ?: return
        val pelvisPt = joints[JointId.PELVIS] ?: return
        val torsoDir = (pelvisPt - neck).normalized()
        val torsoLen = neck.distanceTo(pelvisPt)
        val lHip = pelvisPt + (lShoulder - rShoulder) * 0.27f + torsoDir * (torsoLen * 0.055f)
        val rHip = pelvisPt + (rShoulder - lShoulder) * 0.27f + torsoDir * (torsoLen * 0.055f)

        // Draw articulated limb sprites in back-to-front Z order
        for (partId in drawOrder) {
            val part = assets.parts[partId] ?: continue
            val (start, end) = when (partId) {
                BodyPartId.HEAD -> neck to (joints[JointId.HEAD] ?: continue)
                BodyPartId.TORSO -> neck to pelvisPt
                BodyPartId.LEFT_UPPER_ARM -> lShoulder to (joints[JointId.LEFT_ELBOW] ?: continue)
                BodyPartId.RIGHT_UPPER_ARM -> rShoulder to (joints[JointId.RIGHT_ELBOW] ?: continue)
                BodyPartId.LEFT_FOREARM -> (joints[JointId.LEFT_ELBOW] ?: continue) to (joints[JointId.LEFT_HAND] ?: continue)
                BodyPartId.RIGHT_FOREARM -> (joints[JointId.RIGHT_ELBOW] ?: continue) to (joints[JointId.RIGHT_HAND] ?: continue)
                BodyPartId.LEFT_THIGH -> lHip to (joints[JointId.LEFT_KNEE] ?: continue)
                BodyPartId.RIGHT_THIGH -> rHip to (joints[JointId.RIGHT_KNEE] ?: continue)
                BodyPartId.LEFT_SHIN -> (joints[JointId.LEFT_KNEE] ?: continue) to (joints[JointId.LEFT_FOOT] ?: continue)
                BodyPartId.RIGHT_SHIN -> (joints[JointId.RIGHT_KNEE] ?: continue) to (joints[JointId.RIGHT_FOOT] ?: continue)
            }

            val liveLen = start.distanceTo(end)
            val angleDeg = Math.toDegrees(atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())).toFloat()
            val rawScaleX = liveLen / part.restLengthPx.coerceAtLeast(8f)
            val clampedScaleX = rawScaleX.coerceIn(bitmapToWorldScale * 0.84f, bitmapToWorldScale * 1.18f)
            val scaleY = bitmapToWorldScale

            spriteMatrix.reset()
            spriteMatrix.postTranslate(-part.pivotX, -part.pivotY)
            spriteMatrix.postScale(clampedScaleX, scaleY)
            spriteMatrix.postRotate(angleDeg)
            spriteMatrix.postTranslate(start.x, start.y)

            canvas.drawBitmap(part.bitmap, spriteMatrix, spritePaint)
        }

        // Optional neon skeleton overlay
        if (showSkeleton) {
            for ((a, b) in NormalizedRig.SKELETON_BONES) {
                val pa = joints[a] ?: continue
                val pb = joints[b] ?: continue
                canvas.drawLine(pa.x, pa.y, pb.x, pb.y, bonePaint)
            }
            for ((id, pos) in joints) {
                val radius = if (id == grabbedJoint) 13f else 8.5f
                canvas.drawCircle(pos.x, pos.y, radius, jointFillPaint)
                canvas.drawCircle(pos.x, pos.y, radius, jointStrokePaint)
            }
        }

        // Touch grab tether line and glowing anchor
        if (grabbedJoint != null && pointerTarget != null) {
            val anchor = joints[grabbedJoint]
            if (anchor != null) {
                canvas.drawLine(anchor.x, anchor.y, pointerTarget.x, pointerTarget.y, tetherPaint)
                canvas.drawCircle(anchor.x, anchor.y, 18f, tetherGlowPaint)
                canvas.drawCircle(pointerTarget.x, pointerTarget.y, 26f, tetherGlowPaint)
                canvas.drawCircle(pointerTarget.x, pointerTarget.y, 9f, jointStrokePaint)
            }
        }
    }

    private fun drawBackdrop(canvas: Canvas, width: Float, height: Float, theme: StageTheme) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val floorY = height * 0.93f

        when (theme) {
            StageTheme.STUDIO_DARK -> {
                bgPaint.shader = RadialGradient(
                    width * 0.5f, height * 0.36f, max(width, height) * 0.78f,
                    intArrayOf(Color.rgb(34, 42, 62), Color.rgb(16, 20, 31), Color.rgb(10, 12, 18)),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, bgPaint)
                drawSubtleStudioGrid(canvas, width, height, floorY, Color.argb(26, 154, 164, 186))
                drawFloorLine(canvas, width, floorY, Color.argb(75, 255, 107, 53))
            }

            StageTheme.NEON_GRID -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, height,
                    intArrayOf(Color.rgb(10, 14, 28), Color.rgb(18, 22, 46), Color.rgb(10, 32, 38)),
                    floatArrayOf(0f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, bgPaint)
                drawPerspectiveNeonFloor(canvas, width, height, floorY)
                drawFloorLine(canvas, width, floorY, Color.argb(190, 45, 212, 191))
            }

            StageTheme.SUNSET_STAGE -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, height,
                    intArrayOf(Color.rgb(34, 17, 36), Color.rgb(86, 33, 48), Color.rgb(26, 14, 24)),
                    floatArrayOf(0f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, bgPaint)
                // Warm stage spotlight cone
                val spotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.5f, height * 0.22f, max(width, height) * 0.65f,
                        Color.argb(95, 255, 145, 77),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width, height, spotPaint)
                drawFloorLine(canvas, width, floorY, Color.argb(145, 251, 191, 36))
            }

            StageTheme.SPACE_VOID -> {
                bgPaint.shader = RadialGradient(
                    width * 0.35f, height * 0.28f, max(width, height) * 0.85f,
                    intArrayOf(Color.rgb(22, 30, 58), Color.rgb(10, 12, 24), Color.rgb(5, 6, 12)),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, bgPaint)
                drawStarfield(canvas, width, height)
            }
        }
    }

    private fun drawSubtleStudioGrid(canvas: Canvas, width: Float, height: Float, floorY: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 1.5f
        }
        val step = min(width, height) / 10f
        var x = step
        while (x < width) {
            canvas.drawLine(x, 0f, x, floorY, p)
            x += step
        }
        var y = step
        while (y < floorY) {
            canvas.drawLine(0f, y, width, y, p)
            y += step
        }
    }

    private fun drawPerspectiveNeonFloor(canvas: Canvas, width: Float, height: Float, floorY: Float) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 45, 212, 191)
            strokeWidth = 2f
        }
        val vpX = width * 0.5f
        val vpY = floorY - height * 0.12f
        for (i in -6..6) {
            val bx = vpX + i * (width * 0.18f)
            canvas.drawLine(vpX + i * (width * 0.04f), floorY, bx, height, gridPaint)
        }
        for (row in 1..4) {
            val t = row / 4f
            val y = floorY + (height - floorY) * (t * t)
            canvas.drawLine(0f, y, width, y, gridPaint)
        }
        // Subtle architectural top lines
        val backPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(24, 255, 107, 53)
            strokeWidth = 1.5f
        }
        for (i in 1..5) {
            val y = (floorY / 6f) * i
            canvas.drawLine(0f, y, width, y, backPaint)
        }
        // Keep vpY referenced cleanly for glow horizon
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                vpX, max(vpY, floorY * 0.7f), width * 0.55f,
                Color.argb(55, 45, 212, 191), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, floorY * 0.35f, width, height, glow)
    }

    private fun drawStarfield(canvas: Canvas, width: Float, height: Float) {
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 48) {
            val fx = ((sin(i * 12.9898f) * 43758.545f) % 1f + 1f) % 1f
            val fy = ((cos(i * 78.233f) * 24634.634f) % 1f + 1f) % 1f
            val r = 1.5f + (i % 3) * 1.1f
            starPaint.color = if (i % 7 == 0) {
                Color.argb(180, 45, 212, 191)
            } else {
                Color.argb(120 + (i % 4) * 30, 240, 245, 255)
            }
            canvas.drawCircle(fx * width, fy * height, r, starPaint)
        }
    }

    private fun drawFloorLine(canvas: Canvas, width: Float, floorY: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, floorY, width, floorY,
                intArrayOf(Color.TRANSPARENT, color, Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            strokeWidth = 3f
        }
        canvas.drawLine(0f, floorY, width, floorY, paint)
    }

    fun renderSnapshotBitmap(
        width: Int,
        height: Int,
        theme: StageTheme,
        assets: PuppetAssets?,
        joints: Map<JointId, Vec2>,
        sourceStageW: Float,
        sourceStageH: Float,
        bitmapToWorldScale: Float,
        showSkeleton: Boolean
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val sx = width.toFloat() / sourceStageW.coerceAtLeast(1f)
        val sy = height.toFloat() / sourceStageH.coerceAtLeast(1f)
        val scale = min(sx, sy)
        val offsetX = (width - sourceStageW * scale) * 0.5f
        val offsetY = (height - sourceStageH * scale) * 0.5f

        drawBackdrop(canvas, width.toFloat(), height.toFloat(), theme)
        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
        // Draw puppet + shadow directly without redrawing backdrop
        val scaledJoints = joints
        drawPuppetOnly(canvas, sourceStageW, sourceStageH, assets, scaledJoints, bitmapToWorldScale, showSkeleton)
        canvas.restore()
        return bmp
    }

    private fun drawPuppetOnly(
        canvas: Canvas,
        width: Float,
        height: Float,
        assets: PuppetAssets?,
        joints: Map<JointId, Vec2>,
        bitmapToWorldScale: Float,
        showSkeleton: Boolean
    ) {
        if (assets == null || joints.isEmpty()) return
        val neck = joints[JointId.NECK] ?: return
        val lShoulder = joints[JointId.LEFT_SHOULDER] ?: return
        val rShoulder = joints[JointId.RIGHT_SHOULDER] ?: return
        val pelvisPt = joints[JointId.PELVIS] ?: return
        val torsoDir = (pelvisPt - neck).normalized()
        val torsoLen = neck.distanceTo(pelvisPt)
        val lHip = pelvisPt + (lShoulder - rShoulder) * 0.27f + torsoDir * (torsoLen * 0.055f)
        val rHip = pelvisPt + (rShoulder - lShoulder) * 0.27f + torsoDir * (torsoLen * 0.055f)

        for (partId in drawOrder) {
            val part = assets.parts[partId] ?: continue
            val (start, end) = when (partId) {
                BodyPartId.HEAD -> neck to (joints[JointId.HEAD] ?: continue)
                BodyPartId.TORSO -> neck to pelvisPt
                BodyPartId.LEFT_UPPER_ARM -> lShoulder to (joints[JointId.LEFT_ELBOW] ?: continue)
                BodyPartId.RIGHT_UPPER_ARM -> rShoulder to (joints[JointId.RIGHT_ELBOW] ?: continue)
                BodyPartId.LEFT_FOREARM -> (joints[JointId.LEFT_ELBOW] ?: continue) to (joints[JointId.LEFT_HAND] ?: continue)
                BodyPartId.RIGHT_FOREARM -> (joints[JointId.RIGHT_ELBOW] ?: continue) to (joints[JointId.RIGHT_HAND] ?: continue)
                BodyPartId.LEFT_THIGH -> lHip to (joints[JointId.LEFT_KNEE] ?: continue)
                BodyPartId.RIGHT_THIGH -> rHip to (joints[JointId.RIGHT_KNEE] ?: continue)
                BodyPartId.LEFT_SHIN -> (joints[JointId.LEFT_KNEE] ?: continue) to (joints[JointId.LEFT_FOOT] ?: continue)
                BodyPartId.RIGHT_SHIN -> (joints[JointId.RIGHT_KNEE] ?: continue) to (joints[JointId.RIGHT_FOOT] ?: continue)
            }
            val liveLen = start.distanceTo(end)
            val angleDeg = Math.toDegrees(atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())).toFloat()
            val clampedScaleX = (liveLen / part.restLengthPx.coerceAtLeast(8f))
                .coerceIn(bitmapToWorldScale * 0.84f, bitmapToWorldScale * 1.18f)

            spriteMatrix.reset()
            spriteMatrix.postTranslate(-part.pivotX, -part.pivotY)
            spriteMatrix.postScale(clampedScaleX, bitmapToWorldScale)
            spriteMatrix.postRotate(angleDeg)
            spriteMatrix.postTranslate(start.x, start.y)
            canvas.drawBitmap(part.bitmap, spriteMatrix, spritePaint)
        }

        if (showSkeleton) {
            for ((a, b) in NormalizedRig.SKELETON_BONES) {
                val pa = joints[a] ?: continue
                val pb = joints[b] ?: continue
                canvas.drawLine(pa.x, pa.y, pb.x, pb.y, bonePaint)
            }
            for ((_, pos) in joints) {
                canvas.drawCircle(pos.x, pos.y, 8.5f, jointFillPaint)
                canvas.drawCircle(pos.x, pos.y, 8.5f, jointStrokePaint)
            }
        }
    }
}

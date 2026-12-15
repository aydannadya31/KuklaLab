package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.model.AccessoryType
import com.example.model.ComicBurst
import com.example.model.ForceFieldVisual
import com.example.model.HazardBall
import com.example.model.InteractionTool
import com.example.model.JointId
import com.example.model.ShockwaveRing
import com.example.model.StageProp
import com.example.model.StagePropType
import com.example.model.TargetRing
import com.example.model.Vec2
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modular Canvas rendering helpers for KuklaLab's interactive stage props, marionette pins,
 * joint-tracked accessories, motion trails, force fields, mini-game targets, and comic VFX.
 */
object StageExtrasRenderer {

    private val stringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(190, 251, 191, 36)
        strokeWidth = 3f
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }

    private val pinFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 107, 53)
        style = Paint.Style.FILL
    }

    private val pinStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
    }

    private val comicTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val comicStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        style = Paint.Style.STROKE
        strokeWidth = 7f
        color = Color.rgb(12, 15, 22)
    }

    fun drawBackAccessories(
        canvas: Canvas,
        joints: Map<JointId, Vec2>,
        accessories: Set<AccessoryType>
    ) {
        if (accessories.isEmpty()) return
        val neck = joints[JointId.NECK] ?: return
        val pelvis = joints[JointId.PELVIS] ?: return
        val torsoLen = neck.distanceTo(pelvis).coerceAtLeast(35f)
        val angleDeg = Math.toDegrees(atan2((pelvis.y - neck.y).toDouble(), (pelvis.x - neck.x).toDouble())).toFloat() - 90f

        if (AccessoryType.CAPE in accessories) {
            val lSh = joints[JointId.LEFT_SHOULDER] ?: neck
            val rSh = joints[JointId.RIGHT_SHOULDER] ?: neck
            val shSpan = lSh.distanceTo(rSh).coerceAtLeast(36f)
            val path = Path().apply {
                moveTo(lSh.x, lSh.y)
                lineTo(rSh.x, rSh.y)
                lineTo(pelvis.x + shSpan * 0.85f, pelvis.y + torsoLen * 0.95f)
                quadTo(pelvis.x, pelvis.y + torsoLen * 1.08f, pelvis.x - shSpan * 0.85f, pelvis.y + torsoLen * 0.95f)
                close()
            }
            val capePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(225, 220, 38, 38)
                style = Paint.Style.FILL
            }
            val trimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(251, 191, 36)
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawPath(path, capePaint)
            canvas.drawPath(path, trimPaint)
        }

        if (AccessoryType.WINGS in accessories) {
            val midY = neck.y + (pelvis.y - neck.y) * 0.25f
            val midX = neck.x + (pelvis.x - neck.x) * 0.25f
            canvas.save()
            canvas.translate(midX, midY)
            canvas.rotate(angleDeg)
            val wingFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 45, 212, 191)
                style = Paint.Style.FILL
            }
            val wingStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(245, 196, 255, 248)
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
            }
            for (side in listOf(-1f, 1f)) {
                val wing = Path().apply {
                    moveTo(side * torsoLen * 0.14f, 0f)
                    cubicTo(
                        side * torsoLen * 0.72f, -torsoLen * 0.88f,
                        side * torsoLen * 1.18f, -torsoLen * 0.12f,
                        side * torsoLen * 0.88f, torsoLen * 0.28f
                    )
                    cubicTo(
                        side * torsoLen * 0.65f, torsoLen * 0.45f,
                        side * torsoLen * 0.35f, torsoLen * 0.28f,
                        side * torsoLen * 0.14f, torsoLen * 0.22f
                    )
                    close()
                }
                canvas.drawPath(wing, wingFill)
                canvas.drawPath(wing, wingStroke)
            }
            canvas.restore()
        }
    }

    fun drawFrontAccessories(
        canvas: Canvas,
        joints: Map<JointId, Vec2>,
        accessories: Set<AccessoryType>
    ) {
        if (accessories.isEmpty()) return
        val head = joints[JointId.HEAD] ?: return
        val neck = joints[JointId.NECK] ?: return
        val headLen = head.distanceTo(neck).coerceAtLeast(24f)
        val angleDeg = Math.toDegrees(atan2((head.y - neck.y).toDouble(), (head.x - neck.x).toDouble())).toFloat() + 90f

        canvas.save()
        canvas.translate(head.x, head.y)
        canvas.rotate(angleDeg)

        if (AccessoryType.SUNGLASSES in accessories) {
            val lensW = headLen * 0.42f
            val lensH = headLen * 0.23f
            val gap = headLen * 0.08f
            val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(18, 22, 34)
                style = Paint.Style.FILL
            }
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(45, 212, 191)
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
            }
            val leftRect = RectF(-gap - lensW, -lensH * 0.5f, -gap, lensH * 0.5f)
            val rightRect = RectF(gap, -lensH * 0.5f, gap + lensW, lensH * 0.5f)
            canvas.drawRoundRect(leftRect, 8f, 8f, lensPaint)
            canvas.drawRoundRect(rightRect, 8f, 8f, lensPaint)
            canvas.drawRoundRect(leftRect, 8f, 8f, framePaint)
            canvas.drawRoundRect(rightRect, 8f, 8f, framePaint)
            canvas.drawLine(-gap, -2f, gap, -2f, framePaint)
        }

        if (AccessoryType.CROWN in accessories) {
            val cw = headLen * 0.62f
            val ch = headLen * 0.46f
            val baseY = -headLen * 0.52f
            val crownPath = Path().apply {
                moveTo(-cw, baseY)
                lineTo(-cw * 0.92f, baseY - ch * 0.95f)
                lineTo(-cw * 0.38f, baseY - ch * 0.42f)
                lineTo(0f, baseY - ch * 1.15f)
                lineTo(cw * 0.38f, baseY - ch * 0.42f)
                lineTo(cw * 0.92f, baseY - ch * 0.95f)
                lineTo(cw, baseY)
                close()
            }
            val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(251, 191, 36)
                style = Paint.Style.FILL
            }
            val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 245, 200)
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawPath(crownPath, goldFill)
            canvas.drawPath(crownPath, goldStroke)
            val gemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 107, 53)
            }
            canvas.drawCircle(0f, baseY - ch * 0.28f, headLen * 0.08f, gemPaint)
        }

        canvas.restore()
    }

    fun drawMarionettePins(canvas: Canvas, pins: Map<JointId, Vec2>) {
        for ((_, pos) in pins) {
            canvas.drawLine(pos.x, 0f, pos.x, pos.y, stringPaint)
            canvas.drawCircle(pos.x, pos.y, 12f, pinFillPaint)
            canvas.drawCircle(pos.x, pos.y, 12f, pinStrokePaint)
        }
    }

    fun drawMotionTrails(canvas: Canvas, trails: Map<JointId, List<Vec2>>) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
        }
        for ((id, pts) in trails) {
            if (pts.size < 2) continue
            val isHand = id == JointId.LEFT_HAND || id == JointId.RIGHT_HAND
            for (i in 1 until pts.size) {
                val frac = i.toFloat() / pts.size
                paint.color = if (isHand) {
                    Color.argb((frac * 145).toInt(), 45, 212, 191)
                } else {
                    Color.argb((frac * 145).toInt(), 255, 107, 53)
                }
                paint.strokeWidth = 3f + frac * 11f
                canvas.drawLine(pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y, paint)
            }
        }
    }

    fun drawStageProps(canvas: Canvas, props: List<StageProp>) {
        for (p in props) {
            val flashBoost = (p.flashTimer * 4f).coerceIn(0f, 1f)
            when (p.type) {
                StagePropType.TRAMPOLINE -> {
                    val halfW = p.width * 0.5f
                    val topY = p.y - p.height * 0.5f
                    val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(138, 148, 170)
                        strokeWidth = 6f
                        strokeCap = Paint.Cap.ROUND
                    }
                    canvas.drawLine(p.x - halfW * 0.8f, topY + 12f, p.x - halfW * 0.85f, topY + 32f, legPaint)
                    canvas.drawLine(p.x + halfW * 0.8f, topY + 12f, p.x + halfW * 0.85f, topY + 32f, legPaint)

                    val matPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (flashBoost > 0.1f) Color.rgb(94, 242, 224) else Color.rgb(45, 212, 191)
                        style = Paint.Style.FILL
                    }
                    val rect = RectF(p.x - halfW, topY - flashBoost * 6f, p.x + halfW, topY + 18f)
                    canvas.drawRoundRect(rect, 12f, 12f, matPaint)
                    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        style = Paint.Style.STROKE
                        strokeWidth = 3f
                    }
                    canvas.drawRoundRect(rect, 12f, 12f, rim)
                }

                StagePropType.SPINNER -> {
                    canvas.save()
                    canvas.translate(p.x, p.y)
                    canvas.rotate(Math.toDegrees(p.angle.toDouble()).toFloat())
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (flashBoost > 0.1f) Color.rgb(255, 160, 90) else Color.rgb(255, 107, 53)
                    }
                    val rect = RectF(-p.width * 0.5f, -p.height * 0.5f, p.width * 0.5f, p.height * 0.5f)
                    canvas.drawRoundRect(rect, 10f, 10f, barPaint)
                    canvas.drawCircle(0f, 0f, 12f, pinStrokePaint)
                    canvas.restore()
                }

                StagePropType.BALL -> {
                    val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            p.x - p.radius * 0.3f, p.y - p.radius * 0.3f, p.radius * 1.25f,
                            intArrayOf(Color.rgb(255, 225, 120), Color.rgb(251, 191, 36), Color.rgb(190, 95, 20)),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(p.x, p.y, p.radius, ballPaint)
                    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(180, 255, 255, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = 3f
                    }
                    canvas.drawCircle(p.x, p.y, p.radius, ring)
                }

                StagePropType.CRATE -> {
                    val halfW = p.width * 0.5f
                    val halfH = p.height * 0.5f
                    val rect = RectF(p.x - halfW, p.y - halfH, p.x + halfW, p.y + halfH)
                    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 78, 104) }
                    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(148, 163, 194)
                        style = Paint.Style.STROKE
                        strokeWidth = 4f
                    }
                    canvas.drawRoundRect(rect, 10f, 10f, fill)
                    canvas.drawRoundRect(rect, 10f, 10f, border)
                    canvas.drawLine(rect.left + 8f, rect.top + 8f, rect.right - 8f, rect.bottom - 8f, border)
                    canvas.drawLine(rect.right - 8f, rect.top + 8f, rect.left + 8f, rect.bottom - 8f, border)
                }

                StagePropType.PENDULUM -> {
                    val rope = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(210, 200, 210, 230)
                        strokeWidth = 4.5f
                    }
                    canvas.drawLine(p.anchorX, p.anchorY, p.x, p.y, rope)
                    canvas.drawCircle(p.anchorX, p.anchorY, 9f, pinStrokePaint)
                    val bobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            p.x - 12f, p.y - 12f, p.radius * 1.2f,
                            intArrayOf(Color.rgb(180, 190, 210), Color.rgb(72, 82, 106), Color.rgb(28, 34, 48)),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(p.x, p.y, p.radius, bobPaint)
                    val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (flashBoost > 0.1f) Color.rgb(255, 107, 53) else Color.rgb(45, 212, 191)
                        style = Paint.Style.STROKE
                        strokeWidth = 3.5f
                    }
                    canvas.drawCircle(p.x, p.y, p.radius, accent)
                }
            }
        }
    }

    fun drawForceFieldAndShockwaves(
        canvas: Canvas,
        force: ForceFieldVisual,
        shockwaves: List<ShockwaveRing>
    ) {
        if (force.active) {
            when (force.tool) {
                InteractionTool.BLACK_HOLE -> {
                    val vortex = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            force.x, force.y, 120f,
                            intArrayOf(Color.argb(230, 8, 8, 18), Color.argb(170, 139, 92, 246), Color.TRANSPARENT),
                            floatArrayOf(0f, 0.42f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(force.x, force.y, 120f, vortex)
                    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(220, 192, 132, 252)
                        style = Paint.Style.STROKE
                        strokeWidth = 3.5f
                    }
                    canvas.drawCircle(force.x, force.y, 38f, ring)
                }
                InteractionTool.WIND -> {
                    val windPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(185, 45, 212, 191)
                        strokeWidth = 4.5f
                        strokeCap = Paint.Cap.ROUND
                    }
                    for (i in -2..2) {
                        val perpX = -force.dirY * (i * 22f)
                        val perpY = force.dirX * (i * 22f)
                        val sx = force.x + perpX - force.dirX * 45f
                        val sy = force.y + perpY - force.dirY * 45f
                        val ex = force.x + perpX + force.dirX * 95f
                        val ey = force.y + perpY + force.dirY * 95f
                        canvas.drawLine(sx, sy, ex, ey, windPaint)
                    }
                }
                else -> Unit
            }
        }

        val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f
        }
        for (w in shockwaves) {
            wavePaint.color = Color.argb((w.alpha * 220).toInt().coerceIn(0, 255), 255, 107, 53)
            canvas.drawCircle(w.x, w.y, w.radius, wavePaint)
        }
    }

    fun drawMiniGameOverlay(
        canvas: Canvas,
        target: TargetRing?,
        hazards: List<HazardBall>
    ) {
        if (target != null) {
            val pulse = 1f + sin(target.pulsePhase * 6f) * 0.12f
            val r = target.radius * pulse
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    target.x, target.y, r * 1.45f,
                    Color.argb(120, 45, 212, 191),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(target.x, target.y, r * 1.45f, glow)
            val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(45, 212, 191)
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 107, 53)
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawCircle(target.x, target.y, r, outer)
            canvas.drawCircle(target.x, target.y, r * 0.55f, inner)
            canvas.drawCircle(target.x, target.y, 8f, pinFillPaint)
        }

        val hazardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 68, 68) }
        val hazardRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 202, 202)
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        for (h in hazards) {
            canvas.drawCircle(h.x, h.y, h.radius, hazardFill)
            canvas.drawCircle(h.x, h.y, h.radius, hazardRim)
        }
    }

    fun drawComicBursts(canvas: Canvas, bursts: List<ComicBurst>) {
        for (b in bursts) {
            val progress = (b.age / b.maxAge).coerceIn(0f, 1f)
            val alpha = ((1f - progress) * 255f).toInt().coerceIn(0, 255)
            val rise = progress * 48f
            val size = 34f + (1f - progress) * 10f
            comicTextPaint.textSize = size
            comicTextPaint.color = (alpha shl 24) or (b.colorInt and 0x00FFFFFF)
            comicStrokePaint.textSize = size
            comicStrokePaint.alpha = alpha
            canvas.drawText(b.text, b.x, b.y - rise, comicStrokePaint)
            canvas.drawText(b.text, b.x, b.y - rise, comicTextPaint)
        }
    }

    fun drawBeatPulse(canvas: Canvas, width: Float, height: Float, pulseStrength: Float) {
        if (pulseStrength <= 0.02f) return
        val floorY = height * 0.93f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((pulseStrength * 140).toInt().coerceIn(0, 160), 45, 212, 191)
            style = Paint.Style.STROKE
            strokeWidth = 4f + pulseStrength * 6f
        }
        val radius = width * (0.20f + (1f - pulseStrength) * 0.25f)
        canvas.save()
        canvas.scale(1f, 0.16f, width * 0.46f, floorY)
        canvas.drawCircle(width * 0.46f, floorY, radius, p)
        canvas.restore()
    }
}

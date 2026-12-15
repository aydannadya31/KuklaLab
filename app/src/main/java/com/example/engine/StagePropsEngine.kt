package com.example.engine

import android.graphics.Color
import com.example.model.ComicBurst
import com.example.model.ForceFieldVisual
import com.example.model.InteractionTool
import com.example.model.ShockwaveRing
import com.example.model.StageProp
import com.example.model.StagePropType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class StageEventKind {
    BOUNCE,
    IMPACT,
    WHOOSH
}

data class StagePhysicsEvent(
    val kind: StageEventKind,
    val x: Float,
    val y: Float,
    val intensity: Float
)

/**
 * Manages interactive stage obstacles/props (Trampoline, Spinner, Bouncy Ball, Crate, Pendulum),
 * force field tools (Wind, Black Hole, Shockwave), and comic impact VFX.
 */
class StagePropsEngine {

    private val props = mutableListOf<StageProp>()
    private val comicBursts = mutableListOf<ComicBurst>()
    private val shockwaves = mutableListOf<ShockwaveRing>()

    var activeForceField: ForceFieldVisual = ForceFieldVisual(InteractionTool.GRAB, 0f, 0f, active = false)
        private set

    private var nextId = 1L
    private var burstCooldown = 0f

    fun snapshotProps(): List<StageProp> = props.map { it.copy() }
    fun snapshotBursts(): List<ComicBurst> = comicBursts.map { it.copy() }
    fun snapshotShockwaves(): List<ShockwaveRing> = shockwaves.map { it.copy() }
    fun propCount(): Int = props.size

    fun addProp(type: StagePropType, stageW: Float, stageH: Float, rightInsetPx: Float) {
        if (props.size >= 8) {
            props.removeAt(0)
        }
        val playW = (stageW - rightInsetPx).coerceAtLeast(300f)
        val floorY = stageH * 0.93f
        val id = nextId++
        val jitterX = (Random.nextFloat() - 0.5f) * playW * 0.28f

        val prop = when (type) {
            StagePropType.TRAMPOLINE -> StageProp(
                id = id,
                type = type,
                x = (playW * 0.5f + jitterX).coerceIn(110f, playW - 110f),
                y = floorY - 22f,
                width = (playW * 0.30f).coerceIn(145f, 230f),
                height = 28f
            )
            StagePropType.SPINNER -> StageProp(
                id = id,
                type = type,
                x = (playW * 0.5f + jitterX).coerceIn(120f, playW - 120f),
                y = stageH * 0.56f,
                width = (playW * 0.32f).coerceIn(155f, 240f),
                height = 20f,
                angularVel = if (id % 2L == 0L) 2.4f else -2.4f
            )
            StagePropType.BALL -> StageProp(
                id = id,
                type = type,
                x = (playW * 0.35f + Random.nextFloat() * playW * 0.35f),
                y = stageH * 0.26f,
                vx = (Random.nextFloat() - 0.5f) * 320f,
                vy = -60f,
                radius = 40f
            )
            StagePropType.CRATE -> StageProp(
                id = id,
                type = type,
                x = (playW * 0.5f + jitterX).coerceIn(80f, playW - 80f),
                y = stageH * 0.35f,
                width = 88f,
                height = 88f
            )
            StagePropType.PENDULUM -> {
                val anchorX = (playW * 0.5f + jitterX * 0.5f).coerceIn(100f, playW - 100f)
                val anchorY = stageH * 0.06f
                val ropeLen = stageH * 0.36f
                StageProp(
                    id = id,
                    type = type,
                    x = anchorX + sin(0.85f) * ropeLen,
                    y = anchorY + cos(0.85f) * ropeLen,
                    radius = 38f,
                    angle = 0.85f,
                    angularVel = 0f,
                    anchorX = anchorX,
                    anchorY = anchorY,
                    ropeLen = ropeLen
                )
            }
        }
        props += prop
    }

    fun clearProps() {
        props.clear()
    }

    fun setForceField(tool: InteractionTool, x: Float, y: Float, dirX: Float = 1f, dirY: Float = 0f, active: Boolean) {
        activeForceField = ForceFieldVisual(tool, x, y, dirX, dirY, active)
    }

    fun triggerShockwave(x: Float, y: Float, engines: List<RagdollPhysicsEngine>): StagePhysicsEvent {
        shockwaves += ShockwaveRing(x = x, y = y, radius = 18f, maxRadius = 290f, alpha = 1f)
        spawnComicBurst(x, y - 24f, "BOOM!", Color.rgb(255, 107, 53))
        engines.forEach { engine ->
            engine.applyRadialForce(x, y, strength = 36f, maxRadius = 380f, attract = false)
        }
        // Push dynamic props away too
        for (p in props) {
            if (p.type == StagePropType.BALL || p.type == StagePropType.CRATE) {
                val dx = p.x - x
                val dy = p.y - y
                val d = hypot(dx, dy).coerceAtLeast(10f)
                if (d < 360f) {
                    val f = (1f - d / 360f) * 780f
                    p.vx += (dx / d) * f
                    p.vy += (dy / d) * f - 240f
                }
            }
        }
        return StagePhysicsEvent(StageEventKind.WHOOSH, x, y, 1f)
    }

    fun spawnComicBurst(x: Float, y: Float, text: String, colorInt: Int) {
        if (comicBursts.size >= 8) comicBursts.removeAt(0)
        comicBursts += ComicBurst(x = x, y = y, text = text, colorInt = colorInt)
    }

    fun step(
        dtSec: Float,
        stageW: Float,
        stageH: Float,
        rightInsetPx: Float,
        gravityScale: Float,
        engines: List<RagdollPhysicsEngine>
    ): List<StagePhysicsEvent> {
        val dt = dtSec.coerceIn(0.004f, 0.030f)
        val events = mutableListOf<StagePhysicsEvent>()
        val playW = (stageW - rightInsetPx).coerceAtLeast(stageW * 0.55f)
        val floorY = stageH * 0.93f
        val leftWall = stageW * 0.03f
        val rightWall = playW - stageW * 0.03f
        val gravity = 1150f * gravityScale.coerceAtLeast(0.15f)

        if (burstCooldown > 0f) burstCooldown -= dt

        // Update active force field (Wind or Black Hole)
        if (activeForceField.active) {
            when (activeForceField.tool) {
                InteractionTool.WIND -> {
                    engines.forEach {
                        it.applyDirectionalWind(
                            fx = activeForceField.dirX * 1850f,
                            fy = activeForceField.dirY * 1450f,
                            dtSec = dt
                        )
                    }
                    for (p in props) {
                        if (p.type == StagePropType.BALL || p.type == StagePropType.CRATE) {
                            p.vx += activeForceField.dirX * 920f * dt
                            p.vy += activeForceField.dirY * 720f * dt
                        }
                    }
                }
                InteractionTool.BLACK_HOLE -> {
                    engines.forEach {
                        it.applyRadialForce(
                            cx = activeForceField.x,
                            cy = activeForceField.y,
                            strength = 4.2f,
                            maxRadius = 460f,
                            attract = true
                        )
                    }
                    for (p in props) {
                        if (p.type == StagePropType.BALL || p.type == StagePropType.CRATE) {
                            val dx = activeForceField.x - p.x
                            val dy = activeForceField.y - p.y
                            val d = hypot(dx, dy).coerceAtLeast(20f)
                            if (d < 440f) {
                                p.vx += (dx / d) * 1400f * dt
                                p.vy += (dy / d) * 1400f * dt
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        // Update props motion & collisions against ragdolls
        for (p in props) {
            if (p.flashTimer > 0f) p.flashTimer = (p.flashTimer - dt).coerceAtLeast(0f)

            when (p.type) {
                StagePropType.TRAMPOLINE -> {
                    p.y = floorY - p.height * 0.5f - 6f
                    val halfW = p.width * 0.5f
                    val topY = p.y - p.height * 0.5f
                    engines.forEach { engine ->
                        val bounced = engine.collideTrampoline(p.x - halfW, p.x + halfW, topY)
                        if (bounced) {
                            p.flashTimer = 0.25f
                            events += StagePhysicsEvent(StageEventKind.BOUNCE, p.x, topY, 1f)
                            if (burstCooldown <= 0f) {
                                spawnComicBurst(p.x, topY - 26f, "BOING!", Color.rgb(45, 212, 191))
                                burstCooldown = 0.28f
                            }
                        }
                    }
                }

                StagePropType.SPINNER -> {
                    p.angle += p.angularVel * dt
                    val halfW = p.width * 0.5f
                    val cosA = cos(p.angle)
                    val sinA = sin(p.angle)
                    val ax = p.x - cosA * halfW
                    val ay = p.y - sinA * halfW
                    val bx = p.x + cosA * halfW
                    val by = p.y + sinA * halfW
                    engines.forEach { engine ->
                        val hit = engine.collideRotatingBar(ax, ay, bx, by, p.x, p.y, p.height * 0.55f, p.angularVel)
                        if (hit) {
                            p.flashTimer = 0.18f
                            events += StagePhysicsEvent(StageEventKind.IMPACT, p.x, p.y, 0.7f)
                        }
                    }
                }

                StagePropType.BALL -> {
                    p.vy += gravity * dt
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.vx *= 0.996f
                    p.vy *= 0.996f
                    if (p.x - p.radius < leftWall) {
                        p.x = leftWall + p.radius; p.vx = abs(p.vx) * 0.85f
                    } else if (p.x + p.radius > rightWall) {
                        p.x = rightWall - p.radius; p.vx = -abs(p.vx) * 0.85f
                    }
                    if (p.y + p.radius > floorY) {
                        p.y = floorY - p.radius
                        if (abs(p.vy) > 120f) {
                            p.vy = -abs(p.vy) * 0.84f
                        } else {
                            p.vy = 0f
                            p.vx *= 0.94f
                        }
                    } else if (p.y - p.radius < stageH * 0.04f) {
                        p.y = stageH * 0.04f + p.radius
                        p.vy = abs(p.vy) * 0.82f
                    }
                    engines.forEach { engine ->
                        val impulse = engine.collideCircleProp(p.x, p.y, p.radius, p.vx * dt, p.vy * dt)
                        if (impulse != null) {
                            p.vx -= impulse.x * 16f
                            p.vy -= impulse.y * 16f
                            p.flashTimer = 0.16f
                            if (hypot(impulse.x, impulse.y) > 4f) {
                                events += StagePhysicsEvent(StageEventKind.BOUNCE, p.x, p.y, 0.75f)
                            }
                        }
                    }
                }

                StagePropType.CRATE -> {
                    p.vy += gravity * dt
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.vx *= 0.92f
                    val halfW = p.width * 0.5f
                    val halfH = p.height * 0.5f
                    if (p.x - halfW < leftWall) { p.x = leftWall + halfW; p.vx = abs(p.vx) * 0.4f }
                    if (p.x + halfW > rightWall) { p.x = rightWall - halfW; p.vx = -abs(p.vx) * 0.4f }
                    if (p.y + halfH > floorY) {
                        p.y = floorY - halfH
                        p.vy = if (abs(p.vy) > 140f) -abs(p.vy) * 0.25f else 0f
                    }
                    engines.forEach { engine ->
                        val pushX = engine.collideBoxProp(p.x - halfW, p.y - halfH, p.x + halfW, p.y + halfH)
                        if (abs(pushX) > 0.2f) {
                            p.vx += pushX * 8f
                            p.flashTimer = 0.14f
                        }
                    }
                }

                StagePropType.PENDULUM -> {
                    val gAng = -(gravity / p.ropeLen.coerceAtLeast(80f)) * sin(p.angle)
                    p.angularVel = (p.angularVel + gAng * dt) * 0.997f
                    // Gentle motor keep-alive so pendulum keeps swinging smoothly
                    if (abs(p.angularVel) < 0.25f && abs(p.angle) < 0.35f) {
                        p.angularVel += if (p.angle >= 0f) -1.2f * dt else 1.2f * dt
                    }
                    p.angle += p.angularVel * dt
                    val oldX = p.x
                    val oldY = p.y
                    p.x = p.anchorX + sin(p.angle) * p.ropeLen
                    p.y = p.anchorY + cos(p.angle) * p.ropeLen
                    val dvx = p.x - oldX
                    val dvy = p.y - oldY
                    engines.forEach { engine ->
                        val hit = engine.collideCircleProp(p.x, p.y, p.radius, dvx * 1.4f, dvy * 1.4f)
                        if (hit != null) {
                            p.flashTimer = 0.2f
                            if (hypot(dvx, dvy) > 4.5f) {
                                events += StagePhysicsEvent(StageEventKind.IMPACT, p.x, p.y, 0.9f)
                                if (burstCooldown <= 0f) {
                                    spawnComicBurst(p.x, p.y - 30f, "POW!", Color.rgb(251, 191, 36))
                                    burstCooldown = 0.35f
                                }
                            }
                        }
                    }
                }
            }
        }

        // Update comic bursts & shockwaves
        val burstIter = comicBursts.iterator()
        while (burstIter.hasNext()) {
            val b = burstIter.next()
            b.age += dt
            if (b.age >= b.maxAge) burstIter.remove()
        }
        val waveIter = shockwaves.iterator()
        while (waveIter.hasNext()) {
            val w = waveIter.next()
            w.radius += 680f * dt
            w.alpha = (1f - (w.radius / w.maxRadius)).coerceIn(0f, 1f)
            if (w.radius >= w.maxRadius) waveIter.remove()
        }

        return events
    }
}

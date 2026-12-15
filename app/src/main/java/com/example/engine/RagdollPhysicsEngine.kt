package com.example.engine

import com.example.model.AnimationStyle
import com.example.model.CustomKeyframe
import com.example.model.JointId
import com.example.model.NormalizedRig
import com.example.model.Vec2
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time 2D Verlet Ragdoll & Hybrid Driven Animation Physics Engine.
 * Supports anatomical joint angle limits, marionette joint pins, slow-motion scaling,
 * external force fields (Wind, Black Hole, Shockwave), stage prop collisions,
 * inter-character soft-body collisions, and velocity motion trails.
 */
class RagdollPhysicsEngine(
    var horizontalOffsetFrac: Float = 0f
) {

    private data class Particle(
        val id: JointId,
        var x: Float,
        var y: Float,
        var oldX: Float,
        var oldY: Float,
        val mass: Float,
        var radius: Float
    )

    private data class DistanceConstraint(
        val a: JointId,
        val b: JointId,
        val restLength: Float,
        val stiffness: Float
    )

    private val particles = linkedMapOf<JointId, Particle>()
    private val constraints = mutableListOf<DistanceConstraint>()
    private val pinnedJoints = linkedMapOf<JointId, Vec2>()

    private val trailJoints = listOf(JointId.LEFT_HAND, JointId.RIGHT_HAND, JointId.LEFT_FOOT, JointId.RIGHT_FOOT)
    private val trails = linkedMapOf<JointId, ArrayDeque<Vec2>>()

    var stageWidth: Float = 800f
        private set
    var stageHeight: Float = 1100f
        private set
    var rightInsetPx: Float = 0f
        private set
    var bitmapToWorldScale: Float = 1f
        private set

    var grabbedJoint: JointId? = null
        private set
    var pointerTarget: Vec2? = null
        private set
    var lastFloorWallImpact: Float = 0f
        private set
    var lastImpactPoint: Vec2? = null
        private set

    private var metrics: PresetPoseSolver.RestMetrics? = null
    private var simTimeSec: Float = 0f
    private var initializedRig: NormalizedRig? = null
    private var lastBitmapW: Int = 600
    private var lastBitmapH: Int = 800

    fun isInitialized(): Boolean = particles.isNotEmpty()
    fun pinCount(): Int = pinnedJoints.size
    fun snapshotPins(): Map<JointId, Vec2> = pinnedJoints.toMap()
    fun snapshotTrails(): Map<JointId, List<Vec2>> = trails.mapValues { it.value.toList() }

    fun configure(
        rig: NormalizedRig,
        bitmapWidth: Int,
        bitmapHeight: Int,
        stageW: Float,
        stageH: Float,
        forceReset: Boolean = false,
        rightInset: Float = rightInsetPx
    ) {
        if (stageW < 40f || stageH < 40f) return
        val sizeChanged = abs(stageW - stageWidth) > 2f ||
            abs(stageH - stageHeight) > 2f ||
            abs(rightInset - rightInsetPx) > 2f
        val rigChanged = rig != initializedRig || bitmapWidth != lastBitmapW || bitmapHeight != lastBitmapH
        if (!forceReset && particles.isNotEmpty() && !sizeChanged && !rigChanged) return

        stageWidth = stageW
        stageHeight = stageH
        rightInsetPx = rightInset.coerceIn(0f, stageW * 0.35f)
        initializedRig = rig
        lastBitmapW = bitmapWidth
        lastBitmapH = bitmapHeight

        fun srcPx(id: JointId): Vec2 {
            val n = rig[id]
            return Vec2(n.x * bitmapWidth, n.y * bitmapHeight)
        }

        val headSrc = srcPx(JointId.HEAD)
        val footY = max(srcPx(JointId.LEFT_FOOT).y, srcPx(JointId.RIGHT_FOOT).y)
        val rigHeightPx = (footY - headSrc.y).coerceAtLeast(bitmapHeight * 0.35f)
        val fullVisualHeightPx = rigHeightPx * 1.24f

        val playWidth = (stageW - rightInsetPx).coerceAtLeast(stageW * 0.6f)
        val multiScale = if (abs(horizontalOffsetFrac) > 0.01f) 0.88f else 1.0f
        val desiredVisualHeight = min(stageH * 0.78f, playWidth * 1.12f).coerceAtLeast(180f) * multiScale
        bitmapToWorldScale = desiredVisualHeight / fullVisualHeightPx

        val pelvisSrc = srcPx(JointId.PELVIS)
        val floorY = stageH * 0.93f
        val sandalSolePad = (srcPx(JointId.LEFT_FOOT).y - srcPx(JointId.LEFT_KNEE).y)
            .coerceAtLeast(rigHeightPx * 0.2f) * 0.44f * bitmapToWorldScale
        val centerX = playWidth * (0.5f + horizontalOffsetFrac).coerceIn(0.20f, 0.80f)
        val offsetX = centerX - pelvisSrc.x * bitmapToWorldScale
        val offsetY = (floorY - sandalSolePad) - footY * bitmapToWorldScale

        particles.clear()
        pinnedJoints.clear()
        trails.clear()
        JointId.entries.forEach { id ->
            val s = srcPx(id)
            val wx = s.x * bitmapToWorldScale + offsetX
            val wy = s.y * bitmapToWorldScale + offsetY
            val mass = when (id) {
                JointId.PELVIS -> 2.8f
                JointId.NECK -> 2.0f
                JointId.HEAD -> 1.5f
                JointId.LEFT_SHOULDER, JointId.RIGHT_SHOULDER -> 1.4f
                JointId.LEFT_KNEE, JointId.RIGHT_KNEE -> 1.3f
                JointId.LEFT_ELBOW, JointId.RIGHT_ELBOW -> 0.95f
                else -> 0.80f
            }
            particles[id] = Particle(id, wx, wy, wx, wy, mass, radius = 14f)
        }
        trailJoints.forEach { trails[it] = ArrayDeque(12) }

        buildConstraintsAndMetrics()
    }

    private fun buildConstraintsAndMetrics() {
        constraints.clear()
        fun dist(a: JointId, b: JointId): Float {
            val pa = particles[a] ?: return 40f
            val pb = particles[b] ?: return 40f
            return hypot(pa.x - pb.x, pa.y - pb.y).coerceAtLeast(10f)
        }

        NormalizedRig.SKELETON_BONES.forEach { (a, b) ->
            constraints += DistanceConstraint(a, b, dist(a, b), stiffness = 0.98f)
        }
        constraints += DistanceConstraint(JointId.LEFT_SHOULDER, JointId.RIGHT_SHOULDER, dist(JointId.LEFT_SHOULDER, JointId.RIGHT_SHOULDER), 0.95f)
        constraints += DistanceConstraint(JointId.LEFT_SHOULDER, JointId.PELVIS, dist(JointId.LEFT_SHOULDER, JointId.PELVIS), 0.94f)
        constraints += DistanceConstraint(JointId.RIGHT_SHOULDER, JointId.PELVIS, dist(JointId.RIGHT_SHOULDER, JointId.PELVIS), 0.94f)
        constraints += DistanceConstraint(JointId.HEAD, JointId.LEFT_SHOULDER, dist(JointId.HEAD, JointId.LEFT_SHOULDER), 0.25f)
        constraints += DistanceConstraint(JointId.HEAD, JointId.RIGHT_SHOULDER, dist(JointId.HEAD, JointId.RIGHT_SHOULDER), 0.25f)

        val pNeck = particles[JointId.NECK]!!
        val pLSh = particles[JointId.LEFT_SHOULDER]!!
        val pRSh = particles[JointId.RIGHT_SHOULDER]!!

        val headLen = dist(JointId.HEAD, JointId.NECK)
        val torsoLen = dist(JointId.NECK, JointId.PELVIS)
        val shoulderHalfW = dist(JointId.LEFT_SHOULDER, JointId.RIGHT_SHOULDER) * 0.5f
        val shoulderMidY = (pLSh.y + pRSh.y) * 0.5f
        val shoulderDrop = (shoulderMidY - pNeck.y).coerceIn(-10f, torsoLen * 0.35f)
        val upperArmLen = (dist(JointId.LEFT_SHOULDER, JointId.LEFT_ELBOW) + dist(JointId.RIGHT_SHOULDER, JointId.RIGHT_ELBOW)) * 0.5f
        val forearmLen = (dist(JointId.LEFT_ELBOW, JointId.LEFT_HAND) + dist(JointId.RIGHT_ELBOW, JointId.RIGHT_HAND)) * 0.5f
        val thighLen = (dist(JointId.PELVIS, JointId.LEFT_KNEE) + dist(JointId.PELVIS, JointId.RIGHT_KNEE)) * 0.5f
        val shinLen = (dist(JointId.LEFT_KNEE, JointId.LEFT_FOOT) + dist(JointId.RIGHT_KNEE, JointId.RIGHT_FOOT)) * 0.5f

        particles[JointId.HEAD]?.radius = (headLen * 0.82f).coerceIn(18f, 64f)
        particles[JointId.NECK]?.radius = (shoulderHalfW * 0.34f).coerceIn(10f, 36f)
        particles[JointId.LEFT_SHOULDER]?.radius = (shoulderHalfW * 0.42f).coerceIn(12f, 40f)
        particles[JointId.RIGHT_SHOULDER]?.radius = (shoulderHalfW * 0.42f).coerceIn(12f, 40f)
        particles[JointId.PELVIS]?.radius = (shoulderHalfW * 0.52f).coerceIn(16f, 48f)
        particles[JointId.LEFT_ELBOW]?.radius = (upperArmLen * 0.18f).coerceIn(8f, 24f)
        particles[JointId.RIGHT_ELBOW]?.radius = (upperArmLen * 0.18f).coerceIn(8f, 24f)
        particles[JointId.LEFT_HAND]?.radius = (forearmLen * 0.24f).coerceIn(10f, 28f)
        particles[JointId.RIGHT_HAND]?.radius = (forearmLen * 0.24f).coerceIn(10f, 28f)
        particles[JointId.LEFT_KNEE]?.radius = (thighLen * 0.18f).coerceIn(10f, 28f)
        particles[JointId.RIGHT_KNEE]?.radius = (thighLen * 0.18f).coerceIn(10f, 28f)
        particles[JointId.LEFT_FOOT]?.radius = (shinLen * 0.42f).coerceIn(16f, 52f)
        particles[JointId.RIGHT_FOOT]?.radius = (shinLen * 0.42f).coerceIn(16f, 52f)

        metrics = PresetPoseSolver.RestMetrics(
            headLen = headLen,
            torsoLen = torsoLen,
            shoulderHalfW = shoulderHalfW,
            shoulderDrop = shoulderDrop,
            upperArmLen = upperArmLen,
            forearmLen = forearmLen,
            thighLen = thighLen,
            shinLen = shinLen,
            hipHalfW = shoulderHalfW * 0.54f
        )
    }

    fun step(
        dtSec: Float,
        style: AnimationStyle,
        isPlaying: Boolean,
        speedMultiplier: Float,
        gravityScale: Float,
        bounciness: Float,
        tiltGravityX: Float,
        tiltGravityY: Float,
        useTiltGravity: Boolean,
        customKeyframes: List<CustomKeyframe>,
        isPoseCaptureMode: Boolean,
        slowMotion: Boolean = false
    ) {
        if (particles.isEmpty()) return
        val slowScale = if (slowMotion) 0.28f else 1.0f
        val dt = (dtSec * slowScale).coerceIn(0.002f, 0.030f)
        if (isPlaying) {
            simTimeSec += dt * speedMultiplier
        }

        lastFloorWallImpact = 0f
        lastImpactPoint = null

        val effectiveZeroG = style == AnimationStyle.ZERO_GRAVITY
        val isCustomStaticPose = style == AnimationStyle.CUSTOM_LOOP && (isPoseCaptureMode || !isPlaying || customKeyframes.size < 2)
        val hasPins = pinnedJoints.isNotEmpty()
        val purePhysicsBehavior = style.isPurePhysics || hasPins

        val baseG = 1420f * gravityScale
        val gx = when {
            effectiveZeroG || isCustomStaticPose -> sin(simTimeSec * 0.8f) * 26f
            useTiltGravity -> tiltGravityX * 1450f * gravityScale
            else -> 0f
        }
        val gy = when {
            effectiveZeroG -> cos(simTimeSec * 0.65f) * 22f
            isCustomStaticPose -> 0f
            useTiltGravity -> tiltGravityY * 1450f * gravityScale
            purePhysicsBehavior -> baseG
            else -> baseG * 0.22f
        }

        val damping = when {
            isCustomStaticPose -> 0.72f
            effectiveZeroG -> 0.991f
            purePhysicsBehavior -> 0.992f
            else -> 0.88f
        }

        val dtSq = dt * dt
        val maxVel = if (slowMotion) 18f else 52f
        for (p in particles.values) {
            val pin = pinnedJoints[p.id]
            if (pin != null) {
                p.x = pin.x
                p.y = pin.y
                p.oldX = pin.x
                p.oldY = pin.y
                continue
            }
            val vx = ((p.x - p.oldX) * damping).coerceIn(-maxVel, maxVel)
            val vy = ((p.y - p.oldY) * damping).coerceIn(-maxVel, maxVel)
            p.oldX = p.x
            p.oldY = p.y
            p.x += vx + gx * dtSq
            p.y += vy + gy * dtSq
        }

        val m = metrics
        if (!style.isPurePhysics && !isCustomStaticPose && !hasPins && m != null) {
            val targetPose = PresetPoseSolver.solveTargetPose(
                style = style,
                timeSec = simTimeSec,
                stageWidth = stageWidth,
                stageHeight = stageHeight,
                metrics = m,
                customKeyframes = customKeyframes,
                rightInsetPx = rightInsetPx,
                horizontalOffsetFrac = horizontalOffsetFrac
            )
            val pullStrength = when (style) {
                AnimationStyle.ROBOT_POP -> 0.42f
                AnimationStyle.IDLE_STAND -> 0.34f
                else -> 0.28f
            } * (if (slowMotion) 0.45f else 1.0f)
            for ((id, target) in targetPose) {
                if (id == grabbedJoint || id in pinnedJoints) continue
                val p = particles[id] ?: continue
                p.x += (target.x - p.x) * pullStrength
                p.y += (target.y - p.y) * pullStrength
            }
        }

        val grabbed = grabbedJoint
        val pointer = pointerTarget
        if (grabbed != null && pointer != null) {
            val gp = particles[grabbed]
            if (gp != null) {
                if (grabbed in pinnedJoints) {
                    pinnedJoints[grabbed] = pointer
                }
                val follow = if (isCustomStaticPose || grabbed in pinnedJoints) 0.95f else 0.70f
                gp.x += (pointer.x - gp.x) * follow
                gp.y += (pointer.y - gp.y) * follow
            }
        }

        val marginX = stageWidth * 0.03f
        val rightLimitX = (stageWidth - rightInsetPx - marginX).coerceAtLeast(stageWidth * 0.55f)
        val topMargin = stageHeight * 0.035f
        val floorY = stageHeight * 0.93f
        val bounce = bounciness.coerceIn(0.05f, 0.82f)
        val enforceRagdollLimits = purePhysicsBehavior && !isCustomStaticPose

        repeat(8) { iter ->
            for (c in constraints) {
                val pa = particles[c.a] ?: continue
                val pb = particles[c.b] ?: continue
                val dx = pb.x - pa.x
                val dy = pb.y - pa.y
                val d = hypot(dx, dy).coerceAtLeast(0.0001f)
                val diff = (d - c.restLength) / d * c.stiffness

                val aPinned = c.a in pinnedJoints
                val bPinned = c.b in pinnedJoints
                val invMa = when {
                    aPinned -> 0f
                    c.a == grabbed && isCustomStaticPose -> 0.05f
                    else -> 1f / pa.mass
                }
                val invMb = when {
                    bPinned -> 0f
                    c.b == grabbed && isCustomStaticPose -> 0.05f
                    else -> 1f / pb.mass
                }
                val totalInv = invMa + invMb
                if (totalInv <= 0f) continue

                val corrX = dx * diff
                val corrY = dy * diff
                pa.x += corrX * (invMa / totalInv)
                pa.y += corrY * (invMa / totalInv)
                pb.x -= corrX * (invMb / totalInv)
                pb.y -= corrY * (invMb / totalInv)
            }

            if (enforceRagdollLimits && iter % 2 == 0) {
                enforceAnatomicalJointLimits()
            }

            for (p in particles.values) {
                if (p.id in pinnedJoints) continue
                val vx = p.x - p.oldX
                val vy = p.y - p.oldY
                val minX = marginX + p.radius * 0.7f
                val maxX = rightLimitX - p.radius * 0.7f
                val minY = topMargin + p.radius
                val maxY = floorY - p.radius

                if (p.x < minX) {
                    p.x = minX
                    p.oldX = p.x + vx * bounce
                    recordImpact(abs(vx), p.x, p.y)
                } else if (p.x > maxX) {
                    p.x = maxX
                    p.oldX = p.x + vx * bounce
                    recordImpact(abs(vx), p.x, p.y)
                }

                if (p.y < minY) {
                    p.y = minY
                    p.oldY = p.y + vy * bounce
                    recordImpact(abs(vy), p.x, p.y)
                } else if (p.y > maxY) {
                    p.y = maxY
                    p.oldY = p.y + vy * bounce
                    p.oldX = p.x - vx * 0.80f
                    recordImpact(abs(vy), p.x, p.y)
                }
            }
        }

        // Update motion trails for fast-moving limbs
        for (id in trailJoints) {
            val p = particles[id] ?: continue
            val speed = hypot(p.x - p.oldX, p.y - p.oldY)
            val q = trails.getOrPut(id) { ArrayDeque(12) }
            if (speed > 4.5f) {
                q.addLast(Vec2(p.x, p.y))
                if (q.size > 10) q.removeFirst()
            } else if (q.isNotEmpty()) {
                q.removeFirst()
            }
        }
    }

    private fun recordImpact(speed: Float, x: Float, y: Float) {
        if (speed > lastFloorWallImpact && speed > 9.5f) {
            lastFloorWallImpact = speed
            lastImpactPoint = Vec2(x, y)
        }
    }

    // --- Marionette Pinning (Idea 2) ---

    fun togglePinNearestJoint(touchX: Float, touchY: Float, maxRadius: Float = 135f): Boolean {
        // First check if tapping near an existing pin to unpin it
        val existingPin = pinnedJoints.entries.minByOrNull { (_, pos) -> hypot(pos.x - touchX, pos.y - touchY) }
        if (existingPin != null && hypot(existingPin.value.x - touchX, existingPin.value.y - touchY) < 75f) {
            pinnedJoints.remove(existingPin.key)
            return false
        }
        val nearest = particles.values.minByOrNull { hypot(it.x - touchX, it.y - touchY) } ?: return false
        if (hypot(nearest.x - touchX, nearest.y - touchY) <= maxRadius) {
            pinnedJoints[nearest.id] = Vec2(nearest.x, nearest.y)
            return true
        }
        return false
    }

    fun clearAllPins() {
        pinnedJoints.clear()
    }

    // --- Force Field Tools (Idea 7) ---

    fun applyRadialForce(cx: Float, cy: Float, strength: Float, maxRadius: Float, attract: Boolean) {
        for (p in particles.values) {
            if (p.id in pinnedJoints) continue
            val dx = p.x - cx
            val dy = p.y - cy
            val d = hypot(dx, dy).coerceAtLeast(18f)
            if (d < maxRadius) {
                val factor = (1f - d / maxRadius).coerceIn(0f, 1f)
                val dir = if (attract) -1f else 1f
                val push = strength * factor
                val nx = dx / d
                val ny = dy / d
                if (attract) {
                    // Add subtle swirl around black hole center
                    val swirlX = -ny * push * 0.45f
                    val swirlY = nx * push * 0.45f
                    p.x += nx * dir * push + swirlX
                    p.y += ny * dir * push + swirlY
                } else {
                    p.oldX = p.x - nx * push
                    p.oldY = p.y - ny * push + 4f
                }
            }
        }
    }

    fun applyDirectionalWind(fx: Float, fy: Float, dtSec: Float) {
        val dtSq = dtSec * dtSec
        for (p in particles.values) {
            if (p.id in pinnedJoints) continue
            p.x += fx * dtSq
            p.y += fy * dtSq
        }
    }

    // --- Stage Prop Collisions (Idea 1) ---

    fun collideTrampoline(leftX: Float, rightX: Float, topY: Float): Boolean {
        var bounced = false
        for (p in particles.values) {
            if (p.id in pinnedJoints) continue
            if (p.x in leftX..rightX && p.y + p.radius >= topY && p.y - p.radius <= topY + 34f) {
                val vy = p.y - p.oldY
                if (vy > 1.2f) {
                    p.y = topY - p.radius
                    val launch = (vy * 1.45f).coerceIn(19f, 36f)
                    p.oldY = p.y + launch
                    bounced = true
                }
            }
        }
        return bounced
    }

    fun collideRotatingBar(
        ax: Float, ay: Float, bx: Float, by: Float,
        cx: Float, cy: Float, halfThick: Float, angularVel: Float
    ): Boolean {
        var hit = false
        val abx = bx - ax
        val aby = by - ay
        val lenSq = (abx * abx + aby * aby).coerceAtLeast(1f)
        for (p in particles.values) {
            if (p.id in pinnedJoints) continue
            val t = (((p.x - ax) * abx + (p.y - ay) * aby) / lenSq).coerceIn(0f, 1f)
            val px = ax + abx * t
            val py = ay + aby * t
            val dx = p.x - px
            val dy = p.y - py
            val d = hypot(dx, dy).coerceAtLeast(0.01f)
            val minD = p.radius * 0.72f + halfThick
            if (d < minD) {
                val nx = dx / d
                val ny = dy / d
                val overlap = minD - d
                p.x += nx * overlap
                p.y += ny * overlap
                // Tangential spin kick from rotating bar
                val rx = px - cx
                val ry = py - cy
                val tangX = -ry * angularVel * 0.018f
                val tangY = rx * angularVel * 0.018f
                p.oldX = p.x - (nx * 4.5f + tangX)
                p.oldY = p.y - (ny * 4.5f + tangY)
                hit = true
            }
        }
        return hit
    }

    fun collideCircleProp(cx: Float, cy: Float, radius: Float, propDx: Float, propDy: Float): Vec2? {
        var totalPushX = 0f
        var totalPushY = 0f
        var hit = false
        for (p in particles.values) {
            if (p.id in pinnedJoints) continue
            val dx = p.x - cx
            val dy = p.y - cy
            val d = hypot(dx, dy).coerceAtLeast(0.01f)
            val minD = radius + p.radius * 0.75f
            if (d < minD) {
                val nx = dx / d
                val ny = dy / d
                val overlap = minD - d
                p.x += nx * overlap * 0.75f
                p.y += ny * overlap * 0.75f
                p.oldX -= propDx * 0.65f + nx * 2.2f
                p.oldY -= propDy * 0.65f + ny * 2.2f
                totalPushX += nx * overlap
                totalPushY += ny * overlap
                hit = true
            }
        }
        return if (hit) Vec2(totalPushX, totalPushY) else null
    }

    fun collideBoxProp(left: Float, top: Float, right: Float, bottom: Float): Float {
        var pushX = 0f
        for (p in particles.values) {
            if (p.id in pinnedJoints) continue
            val closestX = p.x.coerceIn(left, right)
            val closestY = p.y.coerceIn(top, bottom)
            val dx = p.x - closestX
            val dy = p.y - closestY
            val d = hypot(dx, dy)
            val r = p.radius * 0.72f
            if (d < r) {
                if (d > 0.01f) {
                    val nx = dx / d
                    val ny = dy / d
                    val pen = r - d
                    p.x += nx * pen
                    p.y += ny * pen
                    pushX -= nx * pen
                } else {
                    p.y = top - r
                }
            }
        }
        return pushX
    }

    // --- Inter-Character Soft-Body Collision (Idea 5) ---

    fun collideWithOther(other: RagdollPhysicsEngine): Boolean {
        var collided = false
        val keyJoints = listOf(JointId.HEAD, JointId.NECK, JointId.PELVIS, JointId.LEFT_HAND, JointId.RIGHT_HAND, JointId.LEFT_FOOT, JointId.RIGHT_FOOT)
        for (idA in keyJoints) {
            val pa = particles[idA] ?: continue
            for (idB in keyJoints) {
                val pb = other.particles[idB] ?: continue
                val dx = pb.x - pa.x
                val dy = pb.y - pa.y
                val d = hypot(dx, dy).coerceAtLeast(0.01f)
                val minD = (pa.radius + pb.radius) * 0.68f
                if (d < minD) {
                    val overlap = (minD - d) * 0.42f
                    val nx = dx / d
                    val ny = dy / d
                    if (pa.id !in pinnedJoints) {
                        pa.x -= nx * overlap
                        pa.y -= ny * overlap
                    }
                    if (pb.id !in other.pinnedJoints) {
                        pb.x += nx * overlap
                        pb.y += ny * overlap
                    }
                    collided = true
                }
            }
        }
        return collided
    }

    private fun enforceAnatomicalJointLimits() {
        val pelvis = particles[JointId.PELVIS] ?: return
        val neck = particles[JointId.NECK] ?: return
        val head = particles[JointId.HEAD] ?: return
        val lSh = particles[JointId.LEFT_SHOULDER] ?: return
        val rSh = particles[JointId.RIGHT_SHOULDER] ?: return

        enforceHingeAngle(pelvis, neck, head, minRad = -0.85f, maxRad = 0.85f, stiffness = 0.38f)

        particles[JointId.LEFT_ELBOW]?.let { lElb ->
            particles[JointId.LEFT_HAND]?.let { lHnd ->
                enforceHingeAngle(lSh, lElb, lHnd, minRad = -2.35f, maxRad = 0.35f, stiffness = 0.32f)
            }
        }
        particles[JointId.RIGHT_ELBOW]?.let { rElb ->
            particles[JointId.RIGHT_HAND]?.let { rHnd ->
                enforceHingeAngle(rSh, rElb, rHnd, minRad = -0.35f, maxRad = 2.35f, stiffness = 0.32f)
            }
        }
        particles[JointId.LEFT_KNEE]?.let { lKnee ->
            particles[JointId.LEFT_FOOT]?.let { lFoot ->
                enforceHingeAngle(pelvis, lKnee, lFoot, minRad = -2.25f, maxRad = 0.65f, stiffness = 0.28f)
            }
        }
        particles[JointId.RIGHT_KNEE]?.let { rKnee ->
            particles[JointId.RIGHT_FOOT]?.let { rFoot ->
                enforceHingeAngle(pelvis, rKnee, rFoot, minRad = -0.65f, maxRad = 2.25f, stiffness = 0.28f)
            }
        }

        val lKnee = particles[JointId.LEFT_KNEE]
        val rKnee = particles[JointId.RIGHT_KNEE]
        val minKneeSep = (metrics?.hipHalfW ?: 28f) * 1.15f
        if (lKnee != null && rKnee != null) {
            val dx = rKnee.x - lKnee.x
            val dy = rKnee.y - lKnee.y
            val d = hypot(dx, dy).coerceAtLeast(0.01f)
            if (d < minKneeSep) {
                val push = (minKneeSep - d) * 0.16f
                val nx = dx / d
                val ny = dy / d
                lKnee.x -= nx * push
                lKnee.y -= ny * push
                rKnee.x += nx * push
                rKnee.y += ny * push
            }
        }
    }

    private fun enforceHingeAngle(
        parent: Particle,
        pivot: Particle,
        child: Particle,
        minRad: Float,
        maxRad: Float,
        stiffness: Float
    ) {
        if (child.id in pinnedJoints) return
        val refAngle = atan2(pivot.y - parent.y, pivot.x - parent.x)
        val childAngle = atan2(child.y - pivot.y, child.x - pivot.x)
        val rel = normalizeAngle(childAngle - refAngle)
        if (rel < minRad || rel > maxRad) {
            val clamped = rel.coerceIn(minRad, maxRad)
            val targetAngle = refAngle + clamped
            val len = hypot(child.x - pivot.x, child.y - pivot.y).coerceAtLeast(8f)
            val tx = pivot.x + cos(targetAngle) * len
            val ty = pivot.y + sin(targetAngle) * len
            child.x += (tx - child.x) * stiffness
            child.y += (ty - child.y) * stiffness
        }
    }

    private fun normalizeAngle(angle: Float): Float {
        var a = angle
        val twoPi = (2.0 * PI).toFloat()
        while (a > PI.toFloat()) a -= twoPi
        while (a < -PI.toFloat()) a += twoPi
        return a
    }

    fun grabNearestJoint(touchX: Float, touchY: Float, maxRadius: Float = 160f): JointId? {
        var bestId: JointId? = null
        var bestDist = maxRadius
        for (p in particles.values) {
            val d = hypot(p.x - touchX, p.y - touchY)
            if (d < bestDist) {
                bestDist = d
                bestId = p.id
            }
        }
        grabbedJoint = bestId
        pointerTarget = if (bestId != null) Vec2(touchX, touchY) else null
        return bestId
    }

    fun dragGrabbedJoint(touchX: Float, touchY: Float) {
        if (grabbedJoint != null) {
            val maxDragX = (stageWidth - rightInsetPx - stageWidth * 0.03f).coerceAtLeast(stageWidth * 0.55f)
            pointerTarget = Vec2(
                touchX.coerceIn(stageWidth * 0.03f, maxDragX),
                touchY.coerceIn(stageHeight * 0.04f, stageHeight * 0.93f)
            )
        }
    }

    fun releaseGrabbedJoint() {
        grabbedJoint = null
        pointerTarget = null
    }

    fun applyJumpImpulse() {
        val boost = -26f
        val sway = (Random.nextFloat() - 0.5f) * 12f
        for (p in particles.values) {
            if (p.id in pinnedJoints) continue
            p.oldY = p.y - boost * (0.9f + Random.nextFloat() * 0.22f)
            p.oldX = p.x - sway
        }
    }

    fun applyTumbleImpulse() {
        val dir = if (Random.nextBoolean()) 1f else -1f
        for (p in particles.values) {
            if (p.id in pinnedJoints) continue
            val spin = when (p.id) {
                JointId.HEAD, JointId.LEFT_HAND, JointId.RIGHT_HAND -> 22f * dir
                JointId.LEFT_FOOT, JointId.RIGHT_FOOT -> -18f * dir
                else -> (Random.nextFloat() - 0.5f) * 14f
            }
            p.oldX = p.x - spin
            p.oldY = p.y + (14f + Random.nextFloat() * 12f)
        }
    }

    fun applyGentleRagdollRelease() {
        val sway = if (Random.nextBoolean()) 4.5f else -4.5f
        for (p in particles.values) {
            if (p.id in pinnedJoints) continue
            val factor = if (p.id == JointId.HEAD || p.id == JointId.NECK) 1.3f else 0.7f
            p.oldX = p.x - sway * factor
            p.oldY = p.y - 2.5f
        }
    }

    fun resetPose() {
        val rig = initializedRig ?: return
        simTimeSec = 0f
        pinnedJoints.clear()
        configure(rig, lastBitmapW, lastBitmapH, stageWidth, stageHeight, forceReset = true)
    }

    fun snapshotJoints(): Map<JointId, Vec2> = particles.mapValues { (_, p) -> Vec2(p.x, p.y) }

    fun captureNormalizedKeyframeOffsets(): Map<JointId, Vec2> {
        val pelvis = particles[JointId.PELVIS] ?: return emptyMap()
        val scale = (metrics?.torsoLen ?: 120f).coerceAtLeast(30f)
        return particles.mapValues { (_, p) ->
            Vec2((p.x - pelvis.x) / scale, (p.y - pelvis.y) / scale)
        }
    }
}

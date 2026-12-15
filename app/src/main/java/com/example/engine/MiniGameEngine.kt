package com.example.engine

import android.content.Context
import android.graphics.Color
import com.example.model.HazardBall
import com.example.model.JointId
import com.example.model.MiniGameHudState
import com.example.model.MiniGameMode
import com.example.model.TargetRing
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Playable mini-game controller with local SharedPreferences high-score tracking:
 * 1) TARGET_FLING: Fling the ragdoll through glowing moving targets.
 * 2) AIR_FLIP: Spin/flip the ragdoll mid-air to rack up full 360° flips.
 * 3) BALANCE_CHALLENGE: Stay off the floor & dodge falling hazard spheres.
 */
class MiniGameEngine(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("kuklalab_minigames", Context.MODE_PRIVATE)

    var mode: MiniGameMode = MiniGameMode.NONE
        private set
    var score: Int = 0
        private set
    var combo: Int = 0
        private set
    var highScore: Int = 0
        private set
    var statusNote: String = ""
        private set

    var activeTarget: TargetRing? = null
        private set
    val hazardBalls = mutableListOf<HazardBall>()

    private var prevSpineAngle: Float? = null
    private var accumulatedFlipRad: Float = 0f
    private var balanceTimerSec: Float = 0f
    private var hazardSpawnTimer: Float = 0f
    private var targetPulseTime: Float = 0f

    fun startMode(newMode: MiniGameMode, stageW: Float, stageH: Float, rightInsetPx: Float) {
        mode = newMode
        score = 0
        combo = 0
        highScore = getHighScore(newMode)
        accumulatedFlipRad = 0f
        prevSpineAngle = null
        balanceTimerSec = 0f
        hazardSpawnTimer = 0f
        hazardBalls.clear()
        activeTarget = null
        statusNote = newMode.subtitleTr

        if (newMode == MiniGameMode.TARGET_FLING && stageW > 100f && stageH > 100f) {
            spawnTarget(stageW, stageH, rightInsetPx)
        }
    }

    fun hudState(): MiniGameHudState = MiniGameHudState(
        mode = mode,
        score = score,
        combo = combo,
        highScore = highScore,
        statusNote = statusNote
    )

    /** Returns true when points were scored on this tick so audio/haptics can chime */
    fun step(
        dtSec: Float,
        stageW: Float,
        stageH: Float,
        rightInsetPx: Float,
        engines: List<RagdollPhysicsEngine>,
        propsEngine: StagePropsEngine
    ): Boolean {
        if (mode == MiniGameMode.NONE || engines.isEmpty()) return false
        val dt = dtSec.coerceIn(0.004f, 0.030f)
        val playW = (stageW - rightInsetPx).coerceAtLeast(240f)
        val floorY = stageH * 0.93f
        var scoredNow = false

        when (mode) {
            MiniGameMode.TARGET_FLING -> {
                targetPulseTime += dt
                val target = activeTarget ?: run {
                    spawnTarget(stageW, stageH, rightInsetPx)
                    activeTarget!!
                }
                activeTarget = target.copy(pulsePhase = targetPulseTime)

                val hit = engines.any { engine ->
                    val joints = engine.snapshotJoints()
                    listOf(JointId.HEAD, JointId.PELVIS, JointId.LEFT_HAND, JointId.RIGHT_HAND, JointId.LEFT_FOOT, JointId.RIGHT_FOOT).any { id ->
                        val p = joints[id] ?: return@any false
                        hypot(p.x - target.x, p.y - target.y) <= target.radius + 26f
                    }
                }
                if (hit) {
                    combo += 1
                    val pts = 100 + (combo - 1) * 25
                    addScore(pts)
                    statusNote = "İsabet! +$pts (${combo}x)"
                    propsEngine.spawnComicBurst(target.x, target.y - 24f, "+$pts!", Color.rgb(45, 212, 191))
                    spawnTarget(stageW, stageH, rightInsetPx)
                    scoredNow = true
                }
            }

            MiniGameMode.AIR_FLIP -> {
                val primary = engines.first()
                val joints = primary.snapshotJoints()
                val pelvis = joints[JointId.PELVIS]
                val neck = joints[JointId.NECK]
                val lFoot = joints[JointId.LEFT_FOOT]
                val rFoot = joints[JointId.RIGHT_FOOT]

                if (pelvis != null && neck != null && lFoot != null && rFoot != null) {
                    val airborne = lFoot.y < floorY - 58f && rFoot.y < floorY - 58f
                    val angle = atan2(neck.y - pelvis.y, neck.x - pelvis.x)
                    if (airborne) {
                        val prev = prevSpineAngle
                        if (prev != null) {
                            var delta = angle - prev
                            val twoPi = (2.0 * PI).toFloat()
                            while (delta > PI.toFloat()) delta -= twoPi
                            while (delta < -PI.toFloat()) delta += twoPi
                            accumulatedFlipRad += delta
                            if (abs(accumulatedFlipRad) >= (PI * 1.75).toFloat()) {
                                accumulatedFlipRad = 0f
                                combo += 1
                                val pts = 150 * combo
                                addScore(pts)
                                statusNote = "TAM TAKLA! ${combo}x (+$pts)"
                                propsEngine.spawnComicBurst(pelvis.x, pelvis.y - 40f, "TAKLA! +$pts", Color.rgb(251, 191, 36))
                                scoredNow = true
                            }
                        }
                        prevSpineAngle = angle
                    } else {
                        if (combo > 0) statusNote = "Zıplat veya fırlatıp takla attır!"
                        combo = 0
                        accumulatedFlipRad = 0f
                        prevSpineAngle = null
                    }
                }
            }

            MiniGameMode.BALANCE_CHALLENGE -> {
                balanceTimerSec += dt
                hazardSpawnTimer += dt
                if (hazardSpawnTimer >= 1.55f) {
                    hazardSpawnTimer = 0f
                    if (hazardBalls.size < 4) {
                        val hx = (playW * 0.14f + Random.nextFloat() * playW * 0.72f)
                        hazardBalls += HazardBall(
                            x = hx,
                            y = stageH * 0.05f,
                            vx = (Random.nextFloat() - 0.5f) * 140f,
                            vy = 230f + Random.nextFloat() * 140f,
                            radius = 28f
                        )
                    }
                }

                var hitHazard = false
                val iter = hazardBalls.iterator()
                while (iter.hasNext()) {
                    val b = iter.next()
                    b.x += b.vx * dt
                    b.y += b.vy * dt
                    if (b.x < 36f || b.x > playW - 36f) b.vx = -b.vx
                    engines.forEach { engine ->
                        val push = engine.collideCircleProp(b.x, b.y, b.radius, b.vx * dt * 1.3f, b.vy * dt * 1.3f)
                        if (push != null) {
                            hitHazard = true
                            propsEngine.spawnComicBurst(b.x, b.y, "ÇARPTI!", Color.rgb(255, 82, 82))
                        }
                    }
                    if (b.y > floorY + 20f || hitHazard) {
                        iter.remove()
                    }
                }

                val primaryJoints = engines.first().snapshotJoints()
                val head = primaryJoints[JointId.HEAD]
                val pelvis = primaryJoints[JointId.PELVIS]
                val upright = head != null && pelvis != null && head.y < pelvis.y - 25f
                if (hitHazard) {
                    combo = 0
                    statusNote = "Top çarptı! Seri sıfırlandı"
                } else if (upright && balanceTimerSec >= 0.5f) {
                    balanceTimerSec = 0f
                    combo += 1
                    addScore(20)
                    statusNote = "Dengede! Seri: ${combo}x"
                    if (combo % 5 == 0) scoredNow = true
                }
            }

            MiniGameMode.NONE -> Unit
        }

        return scoredNow
    }

    private fun spawnTarget(stageW: Float, stageH: Float, rightInsetPx: Float) {
        val playW = (stageW - rightInsetPx).coerceAtLeast(260f)
        val x = (playW * 0.18f + Random.nextFloat() * playW * 0.64f)
        val y = (stageH * 0.18f + Random.nextFloat() * stageH * 0.48f)
        activeTarget = TargetRing(x = x, y = y, radius = 56f, pulsePhase = sin(targetPulseTime))
    }

    private fun addScore(points: Int) {
        score += points
        if (score > highScore) {
            highScore = score
            prefs.edit().putInt("high_${mode.name}", highScore).apply()
        }
    }

    fun getHighScore(targetMode: MiniGameMode): Int {
        if (targetMode == MiniGameMode.NONE) return 0
        return prefs.getInt("high_${targetMode.name}", 0)
    }
}

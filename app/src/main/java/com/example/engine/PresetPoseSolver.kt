package com.example.engine

import com.example.model.AnimationStyle
import com.example.model.CustomKeyframe
import com.example.model.JointId
import com.example.model.Vec2
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Computes anatomical forward-kinematics target joint positions in stage coordinates
 * for all built-in animation styles as well as user-recorded custom keyframe loops.
 */
object PresetPoseSolver {

    data class RestMetrics(
        val headLen: Float,
        val torsoLen: Float,
        val shoulderHalfW: Float,
        val shoulderDrop: Float,
        val upperArmLen: Float,
        val forearmLen: Float,
        val thighLen: Float,
        val shinLen: Float,
        val hipHalfW: Float
    )

    fun solveTargetPose(
        style: AnimationStyle,
        timeSec: Float,
        stageWidth: Float,
        stageHeight: Float,
        metrics: RestMetrics,
        customKeyframes: List<CustomKeyframe>,
        rightInsetPx: Float = 0f,
        horizontalOffsetFrac: Float = 0f
    ): Map<JointId, Vec2> {
        val floorY = stageHeight * 0.93f
        val playWidth = (stageWidth - rightInsetPx).coerceAtLeast(stageWidth * 0.6f)
        val centerX = playWidth * (0.5f + horizontalOffsetFrac).coerceIn(0.18f, 0.82f)
        val sandalSolePad = metrics.shinLen * 0.44f
        val standPelvisY = floorY - sandalSolePad - (metrics.thighLen + metrics.shinLen) * 0.98f

        if (style == AnimationStyle.CUSTOM_LOOP && customKeyframes.size >= 2) {
            return solveCustomLoop(timeSec, centerX, standPelvisY, metrics, customKeyframes)
        }

        // Angles in radians: 0 = pointing straight down (+Y), positive = counter-clockwise (viewer right), negative = clockwise (viewer left)
        var pelvisX = centerX
        var pelvisY = standPelvisY
        var torsoTilt = 0f
        var headTilt = 0f
        var lUpperArm = -0.35f
        var lForearm = -0.45f
        var rUpperArm = 0.35f
        var rForearm = 0.45f
        var lThigh = -0.18f
        var lShin = -0.14f
        var rThigh = 0.18f
        var rShin = 0.14f

        val t = timeSec

        when (style) {
            AnimationStyle.IDLE_STAND -> {
                val breath = sin(t * 2.1f)
                val microSway = sin(t * 1.05f)
                pelvisX = centerX + microSway * 2.5f
                pelvisY = standPelvisY + breath * 2.2f
                torsoTilt = microSway * 0.015f
                headTilt = sin(t * 0.9f) * 0.028f

                // Relaxed straight arms hanging cleanly by the sides
                lUpperArm = -0.10f - breath * 0.025f
                lForearm = -0.05f - breath * 0.015f
                rUpperArm = 0.10f + breath * 0.025f
                rForearm = 0.05f + breath * 0.015f

                // Balanced straight standing legs
                lThigh = -0.06f
                lShin = -0.02f
                rThigh = 0.06f
                rShin = 0.02f
            }

            AnimationStyle.DANCE_GROOVE -> {
                val beat = t * 5.6f
                val bounce = abs(sin(beat))
                pelvisX = centerX + sin(beat * 0.5f) * metrics.torsoLen * 0.24f
                pelvisY = standPelvisY + bounce * metrics.thighLen * 0.18f
                torsoTilt = sin(beat * 0.5f) * 0.19f
                headTilt = sin(beat) * 0.18f + torsoTilt * 0.5f

                // Alternating rhythmic hip-hop arm grooves
                lUpperArm = -0.95f + sin(beat) * 0.75f
                lForearm = lUpperArm - 0.85f + cos(beat) * 0.45f
                rUpperArm = 0.95f + sin(beat + PI.toFloat()) * 0.75f
                rForearm = rUpperArm + 0.85f + cos(beat + PI.toFloat()) * 0.45f

                // Groove knee bend and weight shift
                lThigh = -0.34f - bounce * 0.26f + sin(beat * 0.5f) * 0.12f
                lShin = -0.06f + bounce * 0.18f
                rThigh = 0.34f + bounce * 0.26f + sin(beat * 0.5f) * 0.12f
                rShin = 0.06f - bounce * 0.18f
            }

            AnimationStyle.WAVE_HELLO -> {
                val wave = t * 6.8f
                val sway = sin(t * 2.1f)
                pelvisX = centerX + sway * metrics.torsoLen * 0.06f
                pelvisY = standPelvisY + sin(t * 4.2f) * 4f
                torsoTilt = -0.09f + sway * 0.05f
                headTilt = -0.14f + sin(t * 2.1f) * 0.08f

                // Left arm relaxed on hip
                lUpperArm = -0.48f + sway * 0.05f
                lForearm = 0.18f
                // Right arm raised high waving energetically
                rUpperArm = 2.25f + sin(wave * 0.5f) * 0.14f
                rForearm = 2.68f + sin(wave) * 0.48f

                lThigh = -0.17f
                lShin = -0.12f
                rThigh = 0.20f
                rShin = 0.12f
            }

            AnimationStyle.WALK_CYCLE -> {
                val step = t * 5.2f
                val s = sin(step)
                val c = cos(step)
                pelvisX = centerX + sin(step * 0.5f) * metrics.torsoLen * 0.08f
                pelvisY = standPelvisY - abs(c) * metrics.thighLen * 0.09f
                torsoTilt = 0.06f + s * 0.04f
                headTilt = -0.02f + c * 0.04f

                // Natural opposing arm swing
                lUpperArm = -0.22f - s * 0.58f
                lForearm = lUpperArm + 0.35f + maxOf(0f, -s) * 0.35f
                rUpperArm = 0.22f + s * 0.58f
                rForearm = rUpperArm + 0.35f + maxOf(0f, s) * 0.35f

                // Stride with knee lift
                lThigh = s * 0.56f
                lShin = lThigh - maxOf(0f, -c) * 0.68f - 0.08f
                rThigh = -s * 0.56f
                rShin = rThigh - maxOf(0f, c) * 0.68f - 0.08f
            }

            AnimationStyle.SPRINT_RUN -> {
                val run = t * 9.0f
                val s = sin(run)
                val c = cos(run)
                pelvisX = centerX + sin(run * 0.5f) * metrics.torsoLen * 0.07f
                pelvisY = standPelvisY - abs(sin(run)) * metrics.thighLen * 0.24f
                torsoTilt = 0.24f + sin(run * 2f) * 0.04f
                headTilt = 0.10f

                // Fast bent-elbow sprint arms
                lUpperArm = -s * 1.05f
                lForearm = lUpperArm + 1.15f
                rUpperArm = s * 1.05f
                rForearm = rUpperArm + 1.15f

                // High knees and kickback
                lThigh = s * 0.92f + 0.12f
                lShin = lThigh - (0.35f + maxOf(0f, -c) * 1.05f)
                rThigh = -s * 0.92f + 0.12f
                rShin = rThigh - (0.35f + maxOf(0f, c) * 1.05f)
            }

            AnimationStyle.JUMPING_JACK -> {
                val phase = t * 5.0f
                val open = (sin(phase) * 0.5f + 0.5f) // 0 = closed, 1 = star open
                val air = sin(phase).coerceAtLeast(0f)
                pelvisY = standPelvisY - air * metrics.torsoLen * 0.62f + (1f - open) * 8f
                torsoTilt = sin(phase * 0.5f) * 0.05f
                headTilt = sin(phase * 0.5f) * 0.06f

                lUpperArm = -0.20f - open * 2.45f
                lForearm = lUpperArm - open * 0.22f
                rUpperArm = 0.20f + open * 2.45f
                rForearm = rUpperArm + open * 0.22f

                lThigh = -0.08f - open * 0.52f
                lShin = lThigh + open * 0.10f
                rThigh = 0.08f + open * 0.52f
                rShin = rThigh - open * 0.10f
            }

            AnimationStyle.MARTIAL_KICK -> {
                val cycle = (t * 0.85f) % 1f
                // 0..0.35 guard bounce, 0.35..0.68 high kick, 0.68..1.0 recover
                val kickAmount = when {
                    cycle < 0.32f -> 0f
                    cycle < 0.50f -> smoothStep((cycle - 0.32f) / 0.18f)
                    cycle < 0.68f -> 1f - smoothStep((cycle - 0.50f) / 0.18f)
                    else -> 0f
                }
                val bounce = sin(t * 7f) * 0.05f
                pelvisX = centerX - kickAmount * metrics.torsoLen * 0.22f
                pelvisY = standPelvisY + (1f - kickAmount) * abs(bounce) * 80f - kickAmount * 14f
                torsoTilt = -kickAmount * 0.42f + bounce
                headTilt = kickAmount * 0.15f

                // Martial arts guard fists
                lUpperArm = -0.75f - kickAmount * 0.55f
                lForearm = -1.75f - kickAmount * 0.35f
                rUpperArm = 0.55f - kickAmount * 0.45f
                rForearm = 1.65f - kickAmount * 0.65f

                // Planted left leg, high snapping right kick
                lThigh = -0.22f + kickAmount * 0.12f
                lShin = -0.14f + kickAmount * 0.08f
                rThigh = 0.24f + kickAmount * 1.55f
                rShin = 0.16f + kickAmount * 1.50f
            }

            AnimationStyle.ROBOT_POP -> {
                // Quantized mechanical steps with brief snap pauses
                val rawStep = t * 2.4f
                val stepIndex = floor(rawStep).toInt()
                val frac = rawStep - floor(rawStep)
                val snap = smoothStep((frac / 0.28f).coerceIn(0f, 1f))

                fun poseVal(idx: Int): FloatArray = when (idx % 4) {
                    0 -> floatArrayOf(-0.10f, -1.55f, -0.15f, 1.55f, 2.85f, -0.22f, 0.22f)
                    1 -> floatArrayOf(0.12f, -2.55f, -1.25f, 0.85f, 2.35f, -0.35f, 0.15f)
                    2 -> floatArrayOf(-0.12f, -0.95f, -2.35f, 2.55f, 1.25f, -0.15f, 0.35f)
                    else -> floatArrayOf(0.0f, -1.65f, -2.95f, 1.65f, 2.95f, -0.28f, 0.28f)
                }
                val a = poseVal(stepIndex)
                val b = poseVal(stepIndex + 1)
                fun lerp(i: Int) = a[i] + (b[i] - a[i]) * snap

                torsoTilt = lerp(0)
                headTilt = -torsoTilt * 1.3f
                lUpperArm = lerp(1)
                lForearm = lerp(2)
                rUpperArm = lerp(3)
                rForearm = lerp(4)
                lThigh = lerp(5)
                lShin = lThigh * 0.75f
                rThigh = lerp(6)
                rShin = rThigh * 0.75f
                pelvisY = standPelvisY + (1f - snap) * 6f
            }

            AnimationStyle.RAGDOLL,
            AnimationStyle.ZERO_GRAVITY,
            AnimationStyle.CUSTOM_LOOP -> {
                // Standing neutral reference pose
            }
        }

        return buildForwardKinematics(
            pelvis = Vec2(pelvisX, pelvisY),
            metrics = metrics,
            torsoTilt = torsoTilt,
            headTilt = headTilt,
            lUpperArm = lUpperArm,
            lForearm = lForearm,
            rUpperArm = rUpperArm,
            rForearm = rForearm,
            lThigh = lThigh,
            lShin = lShin,
            rThigh = rThigh,
            rShin = rShin
        )
    }

    private fun solveCustomLoop(
        timeSec: Float,
        centerX: Float,
        standPelvisY: Float,
        metrics: RestMetrics,
        keyframes: List<CustomKeyframe>
    ): Map<JointId, Vec2> {
        val count = keyframes.size
        val totalDuration = keyframes.sumOf { it.durationSec.coerceIn(0.2f, 3.0f).toDouble() }.toFloat().coerceAtLeast(0.4f)
        var t = ((timeSec % totalDuration) + totalDuration) % totalDuration

        var idxA = 0
        for (i in keyframes.indices) {
            val dur = keyframes[i].durationSec.coerceIn(0.2f, 3.0f)
            if (t <= dur || i == count - 1) {
                idxA = i
                break
            }
            t -= dur
        }
        val idxB = (idxA + 1) % count
        val segDur = keyframes[idxA].durationSec.coerceIn(0.2f, 3.0f)
        val rawFrac = (t / segDur).coerceIn(0f, 1f)
        val frac = applyEasing(rawFrac, keyframes[idxA].easing)

        val frameA = keyframes[idxA].normalizedOffsets
        val frameB = keyframes[idxB].normalizedOffsets
        val scale = metrics.torsoLen

        return JointId.entries.associateWith { id ->
            val a = frameA[id] ?: Vec2(0f, 0f)
            val b = frameB[id] ?: Vec2(0f, 0f)
            val blended = Vec2(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac)
            Vec2(centerX + blended.x * scale, standPelvisY + blended.y * scale)
        }
    }

    private fun applyEasing(x: Float, easing: com.example.model.PoseEasing): Float {
        val t = x.coerceIn(0f, 1f)
        return when (easing) {
            com.example.model.PoseEasing.LINEAR -> t
            com.example.model.PoseEasing.SMOOTH -> smoothStep(t)
            com.example.model.PoseEasing.BOUNCE -> {
                // Elastic overshoot bounce easing
                val inv = 1f - t
                1f - inv * inv * abs(cos(t * PI.toFloat() * 1.5f))
            }
        }
    }

    private fun buildForwardKinematics(
        pelvis: Vec2,
        metrics: RestMetrics,
        torsoTilt: Float,
        headTilt: Float,
        lUpperArm: Float,
        lForearm: Float,
        rUpperArm: Float,
        rForearm: Float,
        lThigh: Float,
        lShin: Float,
        rThigh: Float,
        rShin: Float
    ): Map<JointId, Vec2> {
        // Spine up direction from pelvis -> neck
        val upX = sin(torsoTilt)
        val upY = -cos(torsoTilt)
        val rightX = cos(torsoTilt)
        val rightY = sin(torsoTilt)

        val neck = Vec2(pelvis.x + upX * metrics.torsoLen, pelvis.y + upY * metrics.torsoLen)

        val headAngle = torsoTilt + headTilt
        val head = Vec2(
            neck.x + sin(headAngle) * metrics.headLen,
            neck.y - cos(headAngle) * metrics.headLen
        )

        val lShoulder = Vec2(
            neck.x - rightX * metrics.shoulderHalfW - upX * metrics.shoulderDrop,
            neck.y - rightY * metrics.shoulderHalfW - upY * metrics.shoulderDrop
        )
        val rShoulder = Vec2(
            neck.x + rightX * metrics.shoulderHalfW - upX * metrics.shoulderDrop,
            neck.y + rightY * metrics.shoulderHalfW - upY * metrics.shoulderDrop
        )

        fun limbEnd(start: Vec2, angle: Float, len: Float): Vec2 {
            // angle = 0 points straight down (0, +1); +angle swings right (+X)
            return Vec2(start.x + sin(angle) * len, start.y + cos(angle) * len)
        }

        val lElbow = limbEnd(lShoulder, lUpperArm + torsoTilt * 0.4f, metrics.upperArmLen)
        val lHand = limbEnd(lElbow, lForearm + torsoTilt * 0.4f, metrics.forearmLen)

        val rElbow = limbEnd(rShoulder, rUpperArm + torsoTilt * 0.4f, metrics.upperArmLen)
        val rHand = limbEnd(rElbow, rForearm + torsoTilt * 0.4f, metrics.forearmLen)

        val lHip = Vec2(pelvis.x - rightX * metrics.hipHalfW, pelvis.y - rightY * metrics.hipHalfW)
        val rHip = Vec2(pelvis.x + rightX * metrics.hipHalfW, pelvis.y + rightY * metrics.hipHalfW)

        val lKnee = limbEnd(lHip, lThigh, metrics.thighLen)
        val lFoot = limbEnd(lKnee, lShin, metrics.shinLen)

        val rKnee = limbEnd(rHip, rThigh, metrics.thighLen)
        val rFoot = limbEnd(rKnee, rShin, metrics.shinLen)

        return mapOf(
            JointId.HEAD to head,
            JointId.NECK to neck,
            JointId.LEFT_SHOULDER to lShoulder,
            JointId.RIGHT_SHOULDER to rShoulder,
            JointId.LEFT_ELBOW to lElbow,
            JointId.RIGHT_ELBOW to rElbow,
            JointId.LEFT_HAND to lHand,
            JointId.RIGHT_HAND to rHand,
            JointId.PELVIS to pelvis,
            JointId.LEFT_KNEE to lKnee,
            JointId.RIGHT_KNEE to rKnee,
            JointId.LEFT_FOOT to lFoot,
            JointId.RIGHT_FOOT to rFoot
        )
    }

    private fun smoothStep(x: Float): Float {
        val t = x.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}

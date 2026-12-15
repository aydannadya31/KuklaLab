package com.example.model

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import com.example.R

enum class JointId(val labelTr: String, val group: JointGroup) {
    HEAD("Baş", JointGroup.CORE),
    NECK("Boyun", JointGroup.CORE),
    LEFT_SHOULDER("Sol Omuz", JointGroup.LEFT_ARM),
    RIGHT_SHOULDER("Sağ Omuz", JointGroup.RIGHT_ARM),
    LEFT_ELBOW("Sol Dirsek", JointGroup.LEFT_ARM),
    RIGHT_ELBOW("Sağ Dirsek", JointGroup.RIGHT_ARM),
    LEFT_HAND("Sol El", JointGroup.LEFT_ARM),
    RIGHT_HAND("Sağ El", JointGroup.RIGHT_ARM),
    PELVIS("Kalça", JointGroup.CORE),
    LEFT_KNEE("Sol Diz", JointGroup.LEFT_LEG),
    RIGHT_KNEE("Sağ Diz", JointGroup.RIGHT_LEG),
    LEFT_FOOT("Sol Ayak", JointGroup.LEFT_LEG),
    RIGHT_FOOT("Sağ Ayak", JointGroup.RIGHT_LEG)
}

enum class JointGroup {
    CORE,
    LEFT_ARM,
    RIGHT_ARM,
    LEFT_LEG,
    RIGHT_LEG
}

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(o: Vec2) = Vec2(x + o.x, y + o.y)
    operator fun minus(o: Vec2) = Vec2(x - o.x, y - o.y)
    operator fun times(s: Float) = Vec2(x * s, y * s)
    fun length(): Float = kotlin.math.hypot(x, y)
    fun normalized(): Vec2 {
        val len = length()
        return if (len > 1e-5f) Vec2(x / len, y / len) else Vec2(0f, -1f)
    }
    fun distanceTo(o: Vec2): Float = kotlin.math.hypot(x - o.x, y - o.y)
}

data class NormalizedRig(
    val joints: Map<JointId, Vec2>
) {
    operator fun get(id: JointId): Vec2 = joints[id] ?: Vec2(0.5f, 0.5f)

    fun withJoint(id: JointId, pos: Vec2): NormalizedRig {
        val clamped = Vec2(pos.x.coerceIn(0.03f, 0.97f), pos.y.coerceIn(0.03f, 0.97f))
        return copy(joints = joints + (id to clamped))
    }

    /** Derived anatomical hip sockets based on pelvis and shoulder span */
    fun leftHip(): Vec2 {
        val pelvis = this[JointId.PELVIS]
        val shoulderVec = this[JointId.LEFT_SHOULDER] - this[JointId.RIGHT_SHOULDER]
        return pelvis + shoulderVec * 0.27f + Vec2(0f, 0.015f)
    }

    fun rightHip(): Vec2 {
        val pelvis = this[JointId.PELVIS]
        val shoulderVec = this[JointId.RIGHT_SHOULDER] - this[JointId.LEFT_SHOULDER]
        return pelvis + shoulderVec * 0.27f + Vec2(0f, 0.015f)
    }

    companion object {
        val SKELETON_BONES: List<Pair<JointId, JointId>> = listOf(
            JointId.HEAD to JointId.NECK,
            JointId.NECK to JointId.PELVIS,
            JointId.NECK to JointId.LEFT_SHOULDER,
            JointId.NECK to JointId.RIGHT_SHOULDER,
            JointId.LEFT_SHOULDER to JointId.LEFT_ELBOW,
            JointId.LEFT_ELBOW to JointId.LEFT_HAND,
            JointId.RIGHT_SHOULDER to JointId.RIGHT_ELBOW,
            JointId.RIGHT_ELBOW to JointId.RIGHT_HAND,
            JointId.PELVIS to JointId.LEFT_KNEE,
            JointId.LEFT_KNEE to JointId.LEFT_FOOT,
            JointId.PELVIS to JointId.RIGHT_KNEE,
            JointId.RIGHT_KNEE to JointId.RIGHT_FOOT
        )

        val DEMO_SAMPLE_RIG = NormalizedRig(
            mapOf(
                JointId.HEAD to Vec2(0.496f, 0.115f),
                JointId.NECK to Vec2(0.496f, 0.200f),
                JointId.LEFT_SHOULDER to Vec2(0.382f, 0.232f),
                JointId.RIGHT_SHOULDER to Vec2(0.614f, 0.232f),
                JointId.LEFT_ELBOW to Vec2(0.318f, 0.365f),
                JointId.RIGHT_ELBOW to Vec2(0.678f, 0.365f),
                JointId.LEFT_HAND to Vec2(0.228f, 0.498f),
                JointId.RIGHT_HAND to Vec2(0.768f, 0.498f),
                JointId.PELVIS to Vec2(0.498f, 0.478f),
                JointId.LEFT_KNEE to Vec2(0.448f, 0.676f),
                JointId.RIGHT_KNEE to Vec2(0.548f, 0.676f),
                JointId.LEFT_FOOT to Vec2(0.468f, 0.905f),
                JointId.RIGHT_FOOT to Vec2(0.530f, 0.905f)
            )
        )

        val DEMO_DANCER_RIG = NormalizedRig(
            mapOf(
                JointId.HEAD to Vec2(0.51f, 0.18f),
                JointId.NECK to Vec2(0.51f, 0.255f),
                JointId.LEFT_SHOULDER to Vec2(0.405f, 0.285f),
                JointId.RIGHT_SHOULDER to Vec2(0.615f, 0.285f),
                JointId.LEFT_ELBOW to Vec2(0.34f, 0.405f),
                JointId.RIGHT_ELBOW to Vec2(0.68f, 0.405f),
                JointId.LEFT_HAND to Vec2(0.265f, 0.525f),
                JointId.RIGHT_HAND to Vec2(0.745f, 0.525f),
                JointId.PELVIS to Vec2(0.51f, 0.51f),
                JointId.LEFT_KNEE to Vec2(0.39f, 0.695f),
                JointId.RIGHT_KNEE to Vec2(0.63f, 0.695f),
                JointId.LEFT_FOOT to Vec2(0.32f, 0.865f),
                JointId.RIGHT_FOOT to Vec2(0.70f, 0.865f)
            )
        )

        val DEMO_EXPLORER_RIG = NormalizedRig(
            mapOf(
                JointId.HEAD to Vec2(0.50f, 0.195f),
                JointId.NECK to Vec2(0.50f, 0.275f),
                JointId.LEFT_SHOULDER to Vec2(0.395f, 0.31f),
                JointId.RIGHT_SHOULDER to Vec2(0.605f, 0.31f),
                JointId.LEFT_ELBOW to Vec2(0.325f, 0.415f),
                JointId.RIGHT_ELBOW to Vec2(0.675f, 0.415f),
                JointId.LEFT_HAND to Vec2(0.235f, 0.515f),
                JointId.RIGHT_HAND to Vec2(0.765f, 0.515f),
                JointId.PELVIS to Vec2(0.50f, 0.515f),
                JointId.LEFT_KNEE to Vec2(0.41f, 0.685f),
                JointId.RIGHT_KNEE to Vec2(0.59f, 0.685f),
                JointId.LEFT_FOOT to Vec2(0.375f, 0.855f),
                JointId.RIGHT_FOOT to Vec2(0.625f, 0.855f)
            )
        )

        fun defaultForBounds(left: Float, top: Float, right: Float, bottom: Float): NormalizedRig {
            val w = (right - left).coerceAtLeast(0.2f)
            val h = (bottom - top).coerceAtLeast(0.3f)
            val cx = (left + right) * 0.5f
            return NormalizedRig(
                mapOf(
                    JointId.HEAD to Vec2(cx, top + h * 0.12f),
                    JointId.NECK to Vec2(cx, top + h * 0.21f),
                    JointId.LEFT_SHOULDER to Vec2(cx - w * 0.21f, top + h * 0.25f),
                    JointId.RIGHT_SHOULDER to Vec2(cx + w * 0.21f, top + h * 0.25f),
                    JointId.LEFT_ELBOW to Vec2(cx - w * 0.33f, top + h * 0.39f),
                    JointId.RIGHT_ELBOW to Vec2(cx + w * 0.33f, top + h * 0.39f),
                    JointId.LEFT_HAND to Vec2(cx - w * 0.42f, top + h * 0.53f),
                    JointId.RIGHT_HAND to Vec2(cx + w * 0.42f, top + h * 0.53f),
                    JointId.PELVIS to Vec2(cx, top + h * 0.52f),
                    JointId.LEFT_KNEE to Vec2(cx - w * 0.16f, top + h * 0.72f),
                    JointId.RIGHT_KNEE to Vec2(cx + w * 0.16f, top + h * 0.72f),
                    JointId.LEFT_FOOT to Vec2(cx - w * 0.21f, top + h * 0.92f),
                    JointId.RIGHT_FOOT to Vec2(cx + w * 0.21f, top + h * 0.92f)
                )
            )
        }
    }
}

enum class BodyPartId(val zOrder: Int) {
    LEFT_UPPER_ARM(0),
    RIGHT_UPPER_ARM(1),
    LEFT_FOREARM(2),
    RIGHT_FOREARM(3),
    LEFT_THIGH(4),
    RIGHT_THIGH(5),
    LEFT_SHIN(6),
    RIGHT_SHIN(7),
    TORSO(8),
    HEAD(9)
}

data class CutoutPart(
    val id: BodyPartId,
    val bitmap: Bitmap,
    val pivotX: Float,
    val pivotY: Float,
    val restLengthPx: Float,
    val sourceWidthPx: Int,
    val sourceHeightPx: Int
)

data class PuppetAssets(
    val sourceBitmap: Bitmap,
    val processedBitmap: Bitmap,
    val rig: NormalizedRig,
    val parts: Map<BodyPartId, CutoutPart>,
    val removeBackground: Boolean
)

enum class DemoCharacter(
    val titleTr: String,
    val subtitleTr: String,
    @DrawableRes val drawableRes: Int,
    val defaultRig: NormalizedRig,
    val removeBackgroundByDefault: Boolean = true
) {
    SAMPLE_MODEL(
        titleTr = "Örnek Model",
        subtitleTr = "Varsayılan Fotoğraf",
        drawableRes = R.drawable.img_demo_sample,
        defaultRig = NormalizedRig.DEMO_SAMPLE_RIG,
        removeBackgroundByDefault = false
    ),
    DANCER(
        titleTr = "Sokak Dansçısı",
        subtitleTr = "Gerçekçi Stüdyo",
        drawableRes = R.drawable.img_demo_dancer_1797233467044,
        defaultRig = NormalizedRig.DEMO_DANCER_RIG,
        removeBackgroundByDefault = true
    ),
    EXPLORER(
        titleTr = "Uzay Kaşifi",
        subtitleTr = "3D Karakter",
        drawableRes = R.drawable.img_demo_explorer_1797233465654,
        defaultRig = NormalizedRig.DEMO_EXPLORER_RIG,
        removeBackgroundByDefault = true
    )
}

enum class AnimationStyle(
    val titleTr: String,
    val subtitleTr: String,
    val isPurePhysics: Boolean = false
) {
    IDLE_STAND("Düz Duruş", "Boşta Bekleme"),
    RAGDOLL("Ragdoll", "Serbest Fizik", isPurePhysics = true),
    DANCE_GROOVE("Hip-Hop", "Ritim Dansı"),
    WAVE_HELLO("Selamla", "El Sallama"),
    WALK_CYCLE("Yürüyüş", "Doğal Adım"),
    SPRINT_RUN("Koşu", "Hızlı Sprint"),
    JUMPING_JACK("Zıplama", "Yıldız Sıçrama"),
    MARTIAL_KICK("Tekme", "Aksiyon Dövüş"),
    ROBOT_POP("Robot", "Mekanik Dans"),
    ZERO_GRAVITY("Uzay", "Sıfır Yerçekimi", isPurePhysics = true),
    CUSTOM_LOOP("Özel Sekans", "Kendi Pozların")
}

enum class StageTheme(val titleTr: String) {
    STUDIO_DARK("Stüdyo"),
    NEON_GRID("Neon Izgara"),
    SUNSET_STAGE("Sahne Işığı"),
    SPACE_VOID("Derin Uzay")
}

data class CustomKeyframe(
    val id: Long,
    val label: String,
    val normalizedOffsets: Map<JointId, Vec2>,
    val durationSec: Float = 0.75f,
    val easing: PoseEasing = PoseEasing.SMOOTH
)

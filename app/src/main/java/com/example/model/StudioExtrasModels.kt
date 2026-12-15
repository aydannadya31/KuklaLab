package com.example.model

enum class InteractionTool(val titleTr: String, val hintTr: String) {
    GRAB("Tut & Fırlat", "Kuklayı yakalayıp sürükleyin veya fırlatın"),
    PIN("İğnele", "Bir ekleme dokunarak kuklayı iple asın"),
    WIND("Rüzgar", "Ekranda sürükleyerek rüzgar akımı oluşturun"),
    BLACK_HOLE("Kara Delik", "Basılı tutarak kuklaları merkeze çekin"),
    SHOCKWAVE("Şok Dalgası", "Dokunduğunuz noktada patlama dalgası yaratın")
}

enum class StagePropType(val titleTr: String) {
    TRAMPOLINE("Trambolin"),
    SPINNER("Dönen Çubuk"),
    BALL("Zıplayan Top"),
    CRATE("Kutu"),
    PENDULUM("Sarkaç")
}

data class StageProp(
    val id: Long,
    val type: StagePropType,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var width: Float = 160f,
    var height: Float = 30f,
    var radius: Float = 38f,
    var angle: Float = 0f,
    var angularVel: Float = 0f,
    var anchorX: Float = 0f,
    var anchorY: Float = 0f,
    var ropeLen: Float = 200f,
    var flashTimer: Float = 0f
)

enum class AccessoryType(val titleTr: String) {
    SUNGLASSES("Gözlük"),
    CROWN("Taç"),
    WINGS("Kanat"),
    CAPE("Pelerin")
}

enum class MiniGameMode(val titleTr: String, val subtitleTr: String) {
    NONE("Serbest Stüdyo", "Kuralsız oyun alanı"),
    TARGET_FLING("Hedef Atışı", "Kuklayı parlayan hedeflere fırlat"),
    AIR_FLIP("Takla Ustası", "Havada tam tur taklalar attır"),
    BALANCE_CHALLENGE("Denge Testi", "Zemine düşmeden hayatta kal")
}

data class TargetRing(
    val x: Float,
    val y: Float,
    val radius: Float,
    val pulsePhase: Float = 0f
)

data class HazardBall(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float
)

data class MiniGameHudState(
    val mode: MiniGameMode = MiniGameMode.NONE,
    val score: Int = 0,
    val combo: Int = 0,
    val highScore: Int = 0,
    val statusNote: String = ""
)

enum class PoseEasing(val titleTr: String) {
    SMOOTH("Akıcı"),
    LINEAR("Doğrusal"),
    BOUNCE("Yaylı")
}

data class SavedPosePack(
    val id: String,
    val name: String,
    val keyframes: List<CustomKeyframe>
)

data class ComicBurst(
    val x: Float,
    val y: Float,
    val text: String,
    val colorInt: Int,
    var age: Float = 0f,
    val maxAge: Float = 0.65f
)

data class ShockwaveRing(
    val x: Float,
    val y: Float,
    var radius: Float = 16f,
    val maxRadius: Float = 260f,
    var alpha: Float = 1f
)

data class ForceFieldVisual(
    val tool: InteractionTool,
    val x: Float,
    val y: Float,
    val dirX: Float = 1f,
    val dirY: Float = 0f,
    val active: Boolean = false
)

enum class PuppetSlot(val titleTr: String) {
    PRIMARY("1. Kukla"),
    SECONDARY("2. Kukla")
}

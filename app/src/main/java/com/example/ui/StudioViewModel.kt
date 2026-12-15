package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiImageResult
import com.example.ai.AiPuppetRepository
import com.example.engine.GifClipRecorder
import com.example.engine.MiniGameEngine
import com.example.engine.PhotoRigProcessor
import com.example.engine.PoseLibraryStore
import com.example.engine.RagdollPhysicsEngine
import com.example.engine.RenderPuppet
import com.example.engine.SoundEffect
import com.example.engine.StagePropsEngine
import com.example.engine.StageRenderExtras
import com.example.engine.StageRenderer
import com.example.engine.StudioSoundEngine
import com.example.model.AccessoryType
import com.example.model.AnimationStyle
import com.example.model.CustomKeyframe
import com.example.model.DemoCharacter
import com.example.model.InteractionTool
import com.example.model.JointId
import com.example.model.MiniGameHudState
import com.example.model.MiniGameMode
import com.example.model.ColorPaletteFilter
import com.example.model.NormalizedRig
import com.example.model.OutfitCategory
import com.example.model.OutfitPreset
import com.example.model.PoseEasing
import com.example.model.PuppetAssets
import com.example.model.PuppetSlot
import com.example.model.StyleMatchCombo
import com.example.model.SavedPosePack
import com.example.model.StagePropType
import com.example.model.StageTheme
import com.example.model.Vec2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class ScreenMode {
    STAGE,
    RIG_EDITOR
}

data class StudioUiState(
    val isLoading: Boolean = true,
    val loadingMessage: String = "Kukla hazırlanıyor...",
    val aiErrorMessage: String? = null,
    val screenMode: ScreenMode = ScreenMode.STAGE,
    val activeDemo: DemoCharacter? = DemoCharacter.SAMPLE_MODEL,
    val activeSlot: PuppetSlot = PuppetSlot.PRIMARY,
    val puppetAssets: PuppetAssets? = null,
    val originalPrimaryBitmap: Bitmap? = null,
    val secondaryAssets: PuppetAssets? = null,
    val originalSecondaryBitmap: Bitmap? = null,
    val isDualPuppetEnabled: Boolean = false,
    val primaryAccessories: Set<AccessoryType> = emptySet(),
    val secondaryAccessories: Set<AccessoryType> = emptySet(),
    val activePrimaryOutfit: OutfitPreset? = null,
    val activeSecondaryOutfit: OutfitPreset? = null,
    val cachedOutfitNames: Set<String> = emptySet(),
    val draftBitmap: Bitmap? = null,
    val draftRig: NormalizedRig = NormalizedRig.DEMO_SAMPLE_RIG,
    val draftRemoveBackground: Boolean = false,
    val activeStyle: AnimationStyle = AnimationStyle.IDLE_STAND,
    val activeTool: InteractionTool = InteractionTool.GRAB,
    val slowMotion: Boolean = false,
    val isPlaying: Boolean = true,
    val speedMultiplier: Float = 1.0f,
    val gravityScale: Float = 1.0f,
    val bounciness: Float = 0.45f,
    val useTiltGravity: Boolean = false,
    val showSkeleton: Boolean = false,
    val showTrails: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val beatSyncEnabled: Boolean = false,
    val bpm: Float = 116f,
    val stageTheme: StageTheme = StageTheme.STUDIO_DARK,
    val propCount: Int = 0,
    val pinCount: Int = 0,
    val miniGameHud: MiniGameHudState = MiniGameHudState(),
    val customKeyframes: List<CustomKeyframe> = emptyList(),
    val savedPosePacks: List<SavedPosePack> = emptyList(),
    val defaultPoseDuration: Float = 0.75f,
    val defaultPoseEasing: PoseEasing = PoseEasing.SMOOTH,
    val isPoseCaptureMode: Boolean = true,
    val isRecordingGif: Boolean = false,
    val gifElapsedSec: Float = 0f,
    val showControlsSheet: Boolean = false,
    val showWardrobeSheet: Boolean = false,
    val showPoseLibrarySheet: Boolean = false,
    val statusMessage: String? = null
)

class StudioViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val primaryEngine = RagdollPhysicsEngine(horizontalOffsetFrac = 0f)
    val secondaryEngine = RagdollPhysicsEngine(horizontalOffsetFrac = 0.22f)
    val propsEngine = StagePropsEngine()

    var miniGameEngine: MiniGameEngine? = null
        private set
    var soundEngine: StudioSoundEngine? = null
        private set
    private var poseLibraryStore: PoseLibraryStore? = null

    private var hasInitialized = false
    private val gifFrames = mutableListOf<Bitmap>()
    private var gifFrameAccumulator = 0f
    private val outfitAssetsCache = linkedMapOf<String, PuppetAssets>()

    fun activeEngines(): List<RagdollPhysicsEngine> {
        return if (_uiState.value.isDualPuppetEnabled && _uiState.value.secondaryAssets != null) {
            listOf(primaryEngine, secondaryEngine)
        } else {
            listOf(primaryEngine)
        }
    }

    fun initializeIfNeeded(context: Context) {
        if (hasInitialized) return
        hasInitialized = true
        val appCtx = context.applicationContext
        miniGameEngine = MiniGameEngine(appCtx)
        soundEngine = StudioSoundEngine(appCtx)
        poseLibraryStore = PoseLibraryStore(appCtx)
        val packs = poseLibraryStore?.loadAllPacks().orEmpty()
        _uiState.update { it.copy(savedPosePacks = packs) }
        loadDemoCharacter(appCtx, DemoCharacter.SAMPLE_MODEL)
    }

    fun loadDemoCharacter(context: Context, demo: DemoCharacter) {
        val slot = _uiState.value.activeSlot
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    loadingMessage = "${demo.titleTr} hazırlanıyor...",
                    showControlsSheet = false,
                    aiErrorMessage = null
                )
            }
            val assets = withContext(Dispatchers.Default) {
                val bmp = PhotoRigProcessor.decodeDrawable(context.applicationContext, demo.drawableRes)
                PhotoRigProcessor.buildPuppetAssets(
                    sourceBitmap = bmp,
                    rig = demo.defaultRig,
                    removeBackground = demo.removeBackgroundByDefault
                )
            }
            applyBuiltAssetsToSlot(slot, assets, originalBitmap = assets.sourceBitmap, demo = demo, status = "${demo.titleTr} sahneye hazır")
        }
    }

    /**
     * Picks a user photo from gallery and automatically uses Firebase AI Logic (`gemini-nano-banana-2.1`)
     * to re-render the person in a crisp front-facing neutral A-pose with preserved face identity,
     * removes the studio background, aligns all 13 joints automatically, and puts the ragdoll on stage!
     */
    fun loadGalleryPhotoWithAi(context: Context, uri: Uri) {
        val slot = _uiState.value.activeSlot
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    loadingMessage = "Fotoğraf yapay zeka ile ragdoll A-pozuna dönüştürülüyor (15–45 sn)...",
                    showControlsSheet = false,
                    showWardrobeSheet = false,
                    aiErrorMessage = null
                )
            }
            val rawBmp = withContext(Dispatchers.Default) {
                PhotoRigProcessor.decodeUri(context.applicationContext, uri)
            }
            if (rawBmp == null) {
                _uiState.update {
                    it.copy(isLoading = false, statusMessage = "Fotoğraf okunamadı, başka bir görsel seçin")
                }
                return@launch
            }

            when (val aiResult = AiPuppetRepository.renderRagdollAPose(rawBmp)) {
                is AiImageResult.Success -> {
                    _uiState.update { it.copy(loadingMessage = "Arka plan temizleniyor ve eklemler hizalanıyor...") }
                    val assets = withContext(Dispatchers.Default) {
                        val cutout = PhotoRigProcessor.removeUniformBackground(aiResult.bitmap)
                        val autoRig = PhotoRigProcessor.autoEstimateRig(cutout)
                        PhotoRigProcessor.buildPuppetAssets(
                            sourceBitmap = cutout,
                            rig = autoRig,
                            removeBackground = false
                        )
                    }
                    applyBuiltAssetsToSlot(
                        slot = slot,
                        assets = assets,
                        originalBitmap = assets.sourceBitmap,
                        demo = null,
                        status = "Yeni kukla arka plansız A-poz olarak hazırlandı!"
                    )
                    soundEngine?.play(SoundEffect.SCORE, _uiState.value.soundEnabled)
                }

                is AiImageResult.Error -> {
                    // Surface real error transparently and let user manually rig the original photo if desired
                    val fallbackRig = withContext(Dispatchers.Default) {
                        PhotoRigProcessor.autoEstimateRig(rawBmp)
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            aiErrorMessage = aiResult.message,
                            draftBitmap = rawBmp,
                            draftRig = fallbackRig,
                            draftRemoveBackground = true,
                            screenMode = ScreenMode.RIG_EDITOR,
                            statusMessage = "AI dönüştürme hatası: ${aiResult.message}"
                        )
                    }
                }
            }
        }
    }

    /**
     * One-tap outfit/costume switching powered by Firebase AI Logic (`gemini-nano-banana-2.1`)
     * with instant in-memory cache reuse for previously generated outfits on the same character.
     */
    fun applyAiOutfit(preset: OutfitPreset, customText: String = "") {
        val state = _uiState.value
        val slot = state.activeSlot
        val baseBitmap = when (slot) {
            PuppetSlot.PRIMARY -> state.originalPrimaryBitmap ?: state.puppetAssets?.sourceBitmap
            PuppetSlot.SECONDARY -> state.originalSecondaryBitmap ?: state.secondaryAssets?.sourceBitmap
        } ?: return

        val isPreset = customText.isBlank()
        val cacheKey = "${slot.name}_${System.identityHashCode(baseBitmap)}_${preset.name}"
        if (isPreset) {
            val cached = outfitAssetsCache[cacheKey]
            if (cached != null) {
                applyBuiltAssetsToSlot(
                    slot = slot,
                    assets = cached,
                    originalBitmap = baseBitmap,
                    demo = state.activeDemo,
                    status = "${preset.titleTr} anında giydirildi!",
                    activeOutfit = preset
                )
                _uiState.update { it.copy(showWardrobeSheet = false) }
                soundEngine?.play(SoundEffect.POP, _uiState.value.soundEnabled)
                return
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    loadingMessage = "${if (!isPreset) "Özel kıyafet" else preset.titleTr} giydiriliyor (15–45 sn)...",
                    showWardrobeSheet = false,
                    aiErrorMessage = null
                )
            }
            when (val aiResult = AiPuppetRepository.changePuppetOutfit(baseBitmap, preset, customText)) {
                is AiImageResult.Success -> {
                    _uiState.update { it.copy(loadingMessage = "Yeni kıyafetli kukla sahneye yerleştiriliyor...") }
                    val assets = withContext(Dispatchers.Default) {
                        val cutout = PhotoRigProcessor.removeUniformBackground(aiResult.bitmap)
                        val autoRig = PhotoRigProcessor.autoEstimateRig(cutout)
                        PhotoRigProcessor.buildPuppetAssets(
                            sourceBitmap = cutout,
                            rig = autoRig,
                            removeBackground = false
                        )
                    }
                    if (isPreset) {
                        if (outfitAssetsCache.size >= 16) {
                            val oldestKey = outfitAssetsCache.keys.firstOrNull()
                            if (oldestKey != null) outfitAssetsCache.remove(oldestKey)
                        }
                        outfitAssetsCache[cacheKey] = assets
                    }
                    applyBuiltAssetsToSlot(
                        slot = slot,
                        assets = assets,
                        originalBitmap = baseBitmap,
                        demo = state.activeDemo,
                        status = "${if (!isPreset) "Özel kıyafet" else preset.titleTr} giydirildi!",
                        activeOutfit = if (isPreset) preset else null
                    )
                    soundEngine?.play(SoundEffect.SCORE, _uiState.value.soundEnabled)
                }

                is AiImageResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            aiErrorMessage = aiResult.message,
                            showWardrobeSheet = true,
                            statusMessage = aiResult.message
                        )
                    }
                }
            }
        }
    }

    fun applyStyleMatchCombo(combo: StyleMatchCombo) {
        _uiState.update { state ->
            val next = if (state.activeSlot == PuppetSlot.PRIMARY) {
                state.copy(primaryAccessories = combo.accessories, stageTheme = combo.stageTheme)
            } else {
                state.copy(secondaryAccessories = combo.accessories, stageTheme = combo.stageTheme)
            }
            if (combo.suggestedStyle != null) {
                next.copy(activeStyle = combo.suggestedStyle, isPlaying = true)
            } else {
                next
            }
        }
        soundEngine?.play(SoundEffect.POP, _uiState.value.soundEnabled)
        applyAiOutfit(combo.outfit)
    }

    fun applyRandomOutfit(
        category: OutfitCategory?,
        colorFilter: ColorPaletteFilter = ColorPaletteFilter.ALL
    ) {
        val basePool = when (category) {
            OutfitCategory.READY_WEAR -> OutfitPreset.readyWearList
            OutfitCategory.COSTUME_PALETTE -> OutfitPreset.costumePaletteList
            null -> OutfitPreset.entries
        }
        val pool = basePool.filter { colorFilter.matches(it) }.ifEmpty { basePool }
        val current = if (_uiState.value.activeSlot == PuppetSlot.PRIMARY) {
            _uiState.value.activePrimaryOutfit
        } else {
            _uiState.value.activeSecondaryOutfit
        }
        val picked = pool.filter { it != current }.randomOrNull() ?: pool.first()
        applyAiOutfit(picked)
    }

    fun restoreOriginalOutfit() {
        val state = _uiState.value
        val slot = state.activeSlot
        val orig = if (slot == PuppetSlot.PRIMARY) state.originalPrimaryBitmap else state.originalSecondaryBitmap
        if (orig == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadingMessage = "Orijinal görünüm yükleniyor...", showWardrobeSheet = false) }
            val assets = withContext(Dispatchers.Default) {
                val rig = if (slot == PuppetSlot.PRIMARY && state.activeDemo != null) {
                    state.activeDemo.defaultRig
                } else {
                    PhotoRigProcessor.autoEstimateRig(orig)
                }
                PhotoRigProcessor.buildPuppetAssets(orig, rig, removeBackground = false)
            }
            applyBuiltAssetsToSlot(slot, assets, originalBitmap = orig, demo = state.activeDemo, status = "Orijinal kıyafete dönüldü", activeOutfit = null)
        }
    }

    private fun applyBuiltAssetsToSlot(
        slot: PuppetSlot,
        assets: PuppetAssets,
        originalBitmap: Bitmap,
        demo: DemoCharacter?,
        status: String,
        activeOutfit: OutfitPreset? = null
    ) {
        val slotPrefix = "${slot.name}_${System.identityHashCode(originalBitmap)}_"
        val cachedNamesForSlot = outfitAssetsCache.keys
            .filter { it.startsWith(slotPrefix) }
            .map { it.removePrefix(slotPrefix) }
            .toSet()

        _uiState.update { s ->
            if (slot == PuppetSlot.PRIMARY) {
                s.copy(
                    isLoading = false,
                    screenMode = ScreenMode.STAGE,
                    activeDemo = demo,
                    puppetAssets = assets,
                    originalPrimaryBitmap = originalBitmap,
                    activePrimaryOutfit = activeOutfit,
                    cachedOutfitNames = cachedNamesForSlot,
                    draftBitmap = assets.sourceBitmap,
                    draftRig = assets.rig,
                    draftRemoveBackground = assets.removeBackground,
                    statusMessage = status
                )
            } else {
                s.copy(
                    isLoading = false,
                    screenMode = ScreenMode.STAGE,
                    secondaryAssets = assets,
                    originalSecondaryBitmap = originalBitmap,
                    activeSecondaryOutfit = activeOutfit,
                    cachedOutfitNames = cachedNamesForSlot,
                    isDualPuppetEnabled = true,
                    statusMessage = "2. Kukla: $status"
                )
            }
        }
        val engine = if (slot == PuppetSlot.PRIMARY) primaryEngine else secondaryEngine
        if (primaryEngine.isInitialized()) {
            engine.configure(
                rig = assets.rig,
                bitmapWidth = assets.sourceBitmap.width,
                bitmapHeight = assets.sourceBitmap.height,
                stageW = primaryEngine.stageWidth,
                stageH = primaryEngine.stageHeight,
                forceReset = true,
                rightInset = primaryEngine.rightInsetPx
            )
        }
    }

    // --- Multi-Character Mode (Idea 5) ---

    fun toggleDualPuppet(context: Context) {
        val current = _uiState.value
        if (current.isDualPuppetEnabled) {
            primaryEngine.horizontalOffsetFrac = 0f
            _uiState.update {
                it.copy(
                    isDualPuppetEnabled = false,
                    activeSlot = PuppetSlot.PRIMARY,
                    statusMessage = "Tek kukla moduna dönüldü"
                )
            }
            primaryEngine.resetPose()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadingMessage = "2. kukla sahneye ekleniyor...") }
            val second = current.secondaryAssets ?: withContext(Dispatchers.Default) {
                val demo = DemoCharacter.DANCER
                val bmp = PhotoRigProcessor.decodeDrawable(context.applicationContext, demo.drawableRes)
                PhotoRigProcessor.buildPuppetAssets(bmp, demo.defaultRig, demo.removeBackgroundByDefault)
            }
            primaryEngine.horizontalOffsetFrac = -0.22f
            secondaryEngine.horizontalOffsetFrac = 0.22f
            _uiState.update {
                it.copy(
                    isLoading = false,
                    secondaryAssets = second,
                    originalSecondaryBitmap = it.originalSecondaryBitmap ?: second.sourceBitmap,
                    isDualPuppetEnabled = true,
                    statusMessage = "2. kukla sahnede! Çarpışabilir veya birlikte dans edebilirler"
                )
            }
            if (primaryEngine.isInitialized()) {
                primaryEngine.resetPose()
                secondaryEngine.configure(
                    rig = second.rig,
                    bitmapWidth = second.sourceBitmap.width,
                    bitmapHeight = second.sourceBitmap.height,
                    stageW = primaryEngine.stageWidth,
                    stageH = primaryEngine.stageHeight,
                    forceReset = true,
                    rightInset = primaryEngine.rightInsetPx
                )
            }
        }
    }

    fun setActivePuppetSlot(slot: PuppetSlot) {
        if (slot == PuppetSlot.SECONDARY && !_uiState.value.isDualPuppetEnabled) return
        _uiState.update { it.copy(activeSlot = slot) }
    }

    // --- Stage Props & Forces (Ideas 1, 2, 7) ---

    fun addStageProp(type: StagePropType) {
        propsEngine.addProp(type, primaryEngine.stageWidth, primaryEngine.stageHeight, primaryEngine.rightInsetPx)
        soundEngine?.play(SoundEffect.POP, _uiState.value.soundEnabled)
        _uiState.update {
            it.copy(
                propCount = propsEngine.propCount(),
                activeStyle = if (it.activeStyle == AnimationStyle.IDLE_STAND) AnimationStyle.RAGDOLL else it.activeStyle,
                statusMessage = "${type.titleTr} sahneye eklendi"
            )
        }
    }

    fun clearStageProps() {
        propsEngine.clearProps()
        _uiState.update { it.copy(propCount = 0, statusMessage = "Sahne objeleri temizlendi") }
    }

    fun selectInteractionTool(tool: InteractionTool) {
        propsEngine.setForceField(tool, 0f, 0f, active = false)
        soundEngine?.play(SoundEffect.POP, _uiState.value.soundEnabled)
        _uiState.update {
            it.copy(
                activeTool = tool,
                activeStyle = if (tool != InteractionTool.GRAB && it.activeStyle == AnimationStyle.IDLE_STAND) {
                    AnimationStyle.RAGDOLL
                } else it.activeStyle
            )
        }
    }

    fun refreshPinCount() {
        val total = primaryEngine.pinCount() + if (_uiState.value.isDualPuppetEnabled) secondaryEngine.pinCount() else 0
        if (total != _uiState.value.pinCount) {
            _uiState.update { it.copy(pinCount = total) }
        }
    }

    fun clearAllPins() {
        primaryEngine.clearAllPins()
        secondaryEngine.clearAllPins()
        soundEngine?.play(SoundEffect.POP, _uiState.value.soundEnabled)
        _uiState.update { it.copy(pinCount = 0, statusMessage = "Tüm ipler çözüldü") }
    }

    fun toggleSlowMotion() {
        _uiState.update { it.copy(slowMotion = !it.slowMotion) }
        soundEngine?.play(SoundEffect.POP, _uiState.value.soundEnabled)
    }

    // --- Accessories & VFX (Idea 9) ---

    fun toggleAccessory(type: AccessoryType) {
        _uiState.update { state ->
            if (state.activeSlot == PuppetSlot.PRIMARY) {
                val updated = if (type in state.primaryAccessories) state.primaryAccessories - type else state.primaryAccessories + type
                state.copy(primaryAccessories = updated)
            } else {
                val updated = if (type in state.secondaryAccessories) state.secondaryAccessories - type else state.secondaryAccessories + type
                state.copy(secondaryAccessories = updated)
            }
        }
        soundEngine?.play(SoundEffect.POP, _uiState.value.soundEnabled)
    }

    fun setShowTrails(enabled: Boolean) {
        _uiState.update { it.copy(showTrails = enabled) }
    }

    // --- Mini-Games (Idea 6) ---

    fun selectMiniGame(mode: MiniGameMode) {
        val engine = miniGameEngine ?: return
        engine.startMode(mode, primaryEngine.stageWidth, primaryEngine.stageHeight, primaryEngine.rightInsetPx)
        _uiState.update {
            it.copy(
                miniGameHud = engine.hudState(),
                activeStyle = if (mode != MiniGameMode.NONE) AnimationStyle.RAGDOLL else it.activeStyle,
                activeTool = if (mode != MiniGameMode.NONE) InteractionTool.GRAB else it.activeTool,
                showControlsSheet = false,
                statusMessage = if (mode == MiniGameMode.NONE) "Serbest stüdyo modu" else "${mode.titleTr} başladı!"
            )
        }
        if (mode == MiniGameMode.AIR_FLIP) {
            primaryEngine.applyJumpImpulse()
            primaryEngine.applyTumbleImpulse()
        }
    }

    fun syncMiniGameHud() {
        val hud = miniGameEngine?.hudState() ?: return
        if (hud != _uiState.value.miniGameHud) {
            _uiState.update { it.copy(miniGameHud = hud) }
        }
    }

    // --- Audio, Haptics & Beat Sync (Idea 8) ---

    fun setSoundEnabled(enabled: Boolean) { _uiState.update { it.copy(soundEnabled = enabled) } }
    fun setHapticsEnabled(enabled: Boolean) { _uiState.update { it.copy(hapticsEnabled = enabled) } }
    fun setBeatSyncEnabled(enabled: Boolean) { _uiState.update { it.copy(beatSyncEnabled = enabled) } }
    fun setBpm(value: Float) { _uiState.update { it.copy(bpm = value.coerceIn(75f, 160f)) } }

    // --- Animated GIF Recording (Idea 4) ---

    fun toggleGifRecording(context: Context) {
        if (_uiState.value.isRecordingGif) {
            finishGifRecording(context)
        } else {
            gifFrames.forEach { it.recycle() }
            gifFrames.clear()
            gifFrameAccumulator = 0f
            _uiState.update { it.copy(isRecordingGif = true, gifElapsedSec = 0f, statusMessage = "GIF kaydı başladı (5 sn)") }
        }
    }

    fun captureGifFrameIfRecording(
        context: Context,
        dtSec: Float,
        puppets: List<RenderPuppet>,
        extras: StageRenderExtras
    ) {
        val state = _uiState.value
        if (!state.isRecordingGif) return
        val nextElapsed = state.gifElapsedSec + dtSec
        gifFrameAccumulator += dtSec
        if (gifFrameAccumulator >= 0.09f && gifFrames.size < 52) {
            gifFrameAccumulator = 0f
            val bmp = StageRenderer.renderSnapshotBitmap(
                width = 320,
                height = 426,
                theme = state.stageTheme,
                puppets = puppets,
                sourceStageW = primaryEngine.stageWidth,
                sourceStageH = primaryEngine.stageHeight,
                showSkeleton = state.showSkeleton,
                extras = extras
            )
            gifFrames += bmp
        }
        if (nextElapsed >= 4.5f || gifFrames.size >= 50) {
            finishGifRecording(context)
        } else {
            _uiState.update { it.copy(gifElapsedSec = nextElapsed) }
        }
    }

    private fun finishGifRecording(context: Context) {
        if (!_uiState.value.isRecordingGif) return
        val captured = gifFrames.toList()
        gifFrames.clear()
        _uiState.update {
            it.copy(
                isRecordingGif = false,
                gifElapsedSec = 0f,
                isLoading = true,
                loadingMessage = "Animasyonlu GIF hazırlanıyor..."
            )
        }
        viewModelScope.launch {
            val fileUri = withContext(Dispatchers.IO) {
                try {
                    val dir = File(context.cacheDir, "shared_frames").apply { mkdirs() }
                    val outFile = File(dir, "kuklalab_clip_${System.currentTimeMillis()}.gif")
                    val ok = GifClipRecorder.encodeAnimatedGif(captured, delayMs = 90, outputFile = outFile)
                    captured.forEach { it.recycle() }
                    if (!ok) return@withContext null
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                } catch (_: Exception) {
                    captured.forEach { it.recycle() }
                    null
                }
            }
            _uiState.update { it.copy(isLoading = false) }
            if (fileUri != null) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/gif"
                    putExtra(Intent.EXTRA_STREAM, fileUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "KuklaLab GIF Klibini Paylaş"))
            } else {
                _uiState.update { it.copy(statusMessage = "GIF oluşturulamadı") }
            }
        }
    }

    // --- Rig Editor ---

    fun openRigEditor() {
        val current = _uiState.value
        val assets = if (current.activeSlot == PuppetSlot.PRIMARY) current.puppetAssets else current.secondaryAssets
        if (assets == null) return
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.RIG_EDITOR,
                draftBitmap = assets.sourceBitmap,
                draftRig = assets.rig,
                draftRemoveBackground = assets.removeBackground,
                showControlsSheet = false
            )
        }
    }

    fun closeRigEditor() {
        if (_uiState.value.puppetAssets != null) {
            _uiState.update { it.copy(screenMode = ScreenMode.STAGE) }
        }
    }

    fun updateDraftJoint(jointId: JointId, normalizedPos: Vec2) {
        _uiState.update { state -> state.copy(draftRig = state.draftRig.withJoint(jointId, normalizedPos)) }
    }

    fun setDraftRemoveBackground(enabled: Boolean) { _uiState.update { it.copy(draftRemoveBackground = enabled) } }

    fun autoFitDraftRig() {
        val bmp = _uiState.value.draftBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadingMessage = "Eklemler otomatik hizalanıyor...") }
            val estimated = withContext(Dispatchers.Default) { PhotoRigProcessor.autoEstimateRig(bmp) }
            _uiState.update { it.copy(isLoading = false, draftRig = estimated, statusMessage = "Eklemler otomatik hizalandı") }
        }
    }

    fun applyDraftRig() {
        val current = _uiState.value
        val bmp = current.draftBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadingMessage = "Kukla dilimleniyor...") }
            val assets = withContext(Dispatchers.Default) {
                PhotoRigProcessor.buildPuppetAssets(bmp, current.draftRig, current.draftRemoveBackground)
            }
            applyBuiltAssetsToSlot(current.activeSlot, assets, originalBitmap = bmp, demo = current.activeDemo, status = "Kukla hazır!")
        }
    }

    // --- Style & Pose Library (Idea 10) ---

    fun selectAnimationStyle(style: AnimationStyle) {
        _uiState.update { state ->
            val enteringCustom = style == AnimationStyle.CUSTOM_LOOP
            val captureMode = enteringCustom && state.customKeyframes.size < 2
            state.copy(
                activeStyle = style,
                isPlaying = true,
                isPoseCaptureMode = captureMode,
                showSkeleton = if (captureMode) true else state.showSkeleton
            )
        }
        if (style == AnimationStyle.RAGDOLL) {
            activeEngines().forEach { it.applyGentleRagdollRelease() }
        }
    }

    fun togglePlayPause() { _uiState.update { it.copy(isPlaying = !it.isPlaying) } }
    fun setSpeedMultiplier(value: Float) { _uiState.update { it.copy(speedMultiplier = value.coerceIn(0.4f, 2.2f)) } }
    fun setGravityScale(value: Float) { _uiState.update { it.copy(gravityScale = value.coerceIn(0f, 2.0f)) } }
    fun setBounciness(value: Float) { _uiState.update { it.copy(bounciness = value.coerceIn(0.1f, 0.85f)) } }
    fun setUseTiltGravity(enabled: Boolean) { _uiState.update { it.copy(useTiltGravity = enabled) } }
    fun toggleShowSkeleton() { _uiState.update { it.copy(showSkeleton = !it.showSkeleton) } }
    fun setShowSkeleton(enabled: Boolean) { _uiState.update { it.copy(showSkeleton = enabled) } }
    fun setStageTheme(theme: StageTheme) { _uiState.update { it.copy(stageTheme = theme) } }
    fun setShowControlsSheet(visible: Boolean) { _uiState.update { it.copy(showControlsSheet = visible) } }
    fun setShowWardrobeSheet(visible: Boolean) { _uiState.update { it.copy(showWardrobeSheet = visible) } }
    fun setShowPoseLibrarySheet(visible: Boolean) { _uiState.update { it.copy(showPoseLibrarySheet = visible) } }
    fun clearAiError() { _uiState.update { it.copy(aiErrorMessage = null) } }
    fun clearStatusMessage() { _uiState.update { it.copy(statusMessage = null) } }

    fun togglePoseCaptureMode() {
        _uiState.update { state ->
            if (state.customKeyframes.size < 2 && state.isPoseCaptureMode) {
                state.copy(statusMessage = "Oynatmak için en az 2 poz ekleyin")
            } else {
                val nextCapture = !state.isPoseCaptureMode
                state.copy(isPoseCaptureMode = nextCapture, isPlaying = !nextCapture, showSkeleton = if (nextCapture) true else state.showSkeleton)
            }
        }
    }

    fun setDefaultPoseDuration(sec: Float) { _uiState.update { it.copy(defaultPoseDuration = sec.coerceIn(0.25f, 2.5f)) } }
    fun setDefaultPoseEasing(easing: PoseEasing) { _uiState.update { it.copy(defaultPoseEasing = easing) } }

    fun addCustomKeyframe() {
        val offsets = primaryEngine.captureNormalizedKeyframeOffsets()
        if (offsets.isEmpty()) return
        soundEngine?.play(SoundEffect.POP, _uiState.value.soundEnabled)
        _uiState.update { state ->
            val nextIdx = state.customKeyframes.size + 1
            val kf = CustomKeyframe(
                id = System.nanoTime(),
                label = "Poz $nextIdx",
                normalizedOffsets = offsets,
                durationSec = state.defaultPoseDuration,
                easing = state.defaultPoseEasing
            )
            val updated = (state.customKeyframes + kf).takeLast(10)
            state.copy(customKeyframes = updated, statusMessage = "Poz $nextIdx kaydedildi (${updated.size} poz)")
        }
    }

    fun updateKeyframeTiming(id: Long, durationSec: Float, easing: PoseEasing) {
        _uiState.update { state ->
            state.copy(
                customKeyframes = state.customKeyframes.map {
                    if (it.id == id) it.copy(durationSec = durationSec.coerceIn(0.25f, 2.5f), easing = easing) else it
                }
            )
        }
    }

    fun clearCustomKeyframes() {
        _uiState.update { it.copy(customKeyframes = emptyList(), isPoseCaptureMode = true, statusMessage = "Özel pozlar temizlendi") }
    }

    fun saveCurrentPosePack(name: String) {
        val frames = _uiState.value.customKeyframes
        if (frames.size < 2) {
            _uiState.update { it.copy(statusMessage = "Kaydetmek için en az 2 poz gerekli") }
            return
        }
        val updated = poseLibraryStore?.savePack(name, frames) ?: return
        _uiState.update { it.copy(savedPosePacks = updated, statusMessage = "\"${name.ifBlank { "Özel Paket" }}\" kaydedildi") }
    }

    fun loadPosePack(pack: SavedPosePack) {
        _uiState.update {
            it.copy(
                customKeyframes = pack.keyframes,
                activeStyle = AnimationStyle.CUSTOM_LOOP,
                isPoseCaptureMode = false,
                isPlaying = true,
                showPoseLibrarySheet = false,
                statusMessage = "\"${pack.name}\" yüklendi"
            )
        }
    }

    fun deletePosePack(packId: String) {
        val updated = poseLibraryStore?.deletePack(packId) ?: return
        _uiState.update { it.copy(savedPosePacks = updated, statusMessage = "Paket silindi") }
    }

    fun shareCurrentFrame(context: Context, puppets: List<RenderPuppet>, extras: StageRenderExtras) {
        val state = _uiState.value
        if (puppets.isEmpty()) return
        viewModelScope.launch {
            val fileUri = withContext(Dispatchers.IO) {
                try {
                    val bitmap = StageRenderer.renderSnapshotBitmap(
                        width = 1080,
                        height = 1440,
                        theme = state.stageTheme,
                        puppets = puppets,
                        sourceStageW = primaryEngine.stageWidth,
                        sourceStageH = primaryEngine.stageHeight,
                        showSkeleton = state.showSkeleton,
                        extras = extras
                    )
                    val dir = File(context.cacheDir, "shared_frames").apply { mkdirs() }
                    val outFile = File(dir, "kuklalab_frame_${System.currentTimeMillis()}.png")
                    FileOutputStream(outFile).use { fos -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos) }
                    bitmap.recycle()
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                } catch (_: Exception) {
                    null
                }
            }
            if (fileUri != null) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, fileUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "KuklaLab Karesini Paylaş"))
            } else {
                _uiState.update { it.copy(statusMessage = "Kare paylaşılamadı") }
            }
        }
    }
}

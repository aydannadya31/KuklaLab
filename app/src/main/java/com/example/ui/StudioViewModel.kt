package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.PhotoRigProcessor
import com.example.engine.RagdollPhysicsEngine
import com.example.engine.StageRenderer
import com.example.model.AnimationStyle
import com.example.model.CustomKeyframe
import com.example.model.DemoCharacter
import com.example.model.JointId
import com.example.model.NormalizedRig
import com.example.model.PuppetAssets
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
    val screenMode: ScreenMode = ScreenMode.STAGE,
    val activeDemo: DemoCharacter? = DemoCharacter.SAMPLE_MODEL,
    val puppetAssets: PuppetAssets? = null,
    val draftBitmap: Bitmap? = null,
    val draftRig: NormalizedRig = NormalizedRig.DEMO_SAMPLE_RIG,
    val draftRemoveBackground: Boolean = false,
    val activeStyle: AnimationStyle = AnimationStyle.IDLE_STAND,
    val isPlaying: Boolean = true,
    val speedMultiplier: Float = 1.0f,
    val gravityScale: Float = 1.0f,
    val bounciness: Float = 0.45f,
    val useTiltGravity: Boolean = false,
    val showSkeleton: Boolean = false,
    val stageTheme: StageTheme = StageTheme.STUDIO_DARK,
    val customKeyframes: List<CustomKeyframe> = emptyList(),
    val isPoseCaptureMode: Boolean = true,
    val showControlsSheet: Boolean = false,
    val statusMessage: String? = null
)

class StudioViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val physicsEngine = RagdollPhysicsEngine()

    private var hasInitialized = false

    fun initializeIfNeeded(context: Context) {
        if (hasInitialized) return
        hasInitialized = true
        loadDemoCharacter(context.applicationContext, DemoCharacter.SAMPLE_MODEL)
    }

    fun loadDemoCharacter(context: Context, demo: DemoCharacter) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, showControlsSheet = false) }
            val assets = withContext(Dispatchers.Default) {
                val bmp = PhotoRigProcessor.decodeDrawable(context.applicationContext, demo.drawableRes)
                PhotoRigProcessor.buildPuppetAssets(
                    sourceBitmap = bmp,
                    rig = demo.defaultRig,
                    removeBackground = demo.removeBackgroundByDefault
                )
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    screenMode = ScreenMode.STAGE,
                    activeDemo = demo,
                    puppetAssets = assets,
                    draftBitmap = assets.sourceBitmap,
                    draftRig = demo.defaultRig,
                    draftRemoveBackground = demo.removeBackgroundByDefault,
                    statusMessage = "${demo.titleTr} sahneye hazır"
                )
            }
            if (physicsEngine.isInitialized()) {
                physicsEngine.configure(
                    rig = assets.rig,
                    bitmapWidth = assets.sourceBitmap.width,
                    bitmapHeight = assets.sourceBitmap.height,
                    stageW = physicsEngine.stageWidth,
                    stageH = physicsEngine.stageHeight,
                    forceReset = true
                )
            }
        }
    }

    fun loadGalleryPhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, showControlsSheet = false) }
            val result = withContext(Dispatchers.Default) {
                val bmp = PhotoRigProcessor.decodeUri(context.applicationContext, uri) ?: return@withContext null
                val estimatedRig = PhotoRigProcessor.autoEstimateRig(bmp)
                bmp to estimatedRig
            }
            if (result == null) {
                _uiState.update {
                    it.copy(isLoading = false, statusMessage = "Fotoğraf okunamadı, başka bir görsel deneyin")
                }
                return@launch
            }
            val (bmp, estimatedRig) = result
            _uiState.update {
                it.copy(
                    isLoading = false,
                    activeDemo = null,
                    draftBitmap = bmp,
                    draftRig = estimatedRig,
                    draftRemoveBackground = true,
                    screenMode = ScreenMode.RIG_EDITOR
                )
            }
        }
    }

    fun openRigEditor() {
        val current = _uiState.value
        val assets = current.puppetAssets ?: return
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
        _uiState.update { state ->
            state.copy(draftRig = state.draftRig.withJoint(jointId, normalizedPos))
        }
    }

    fun setDraftRemoveBackground(enabled: Boolean) {
        _uiState.update { it.copy(draftRemoveBackground = enabled) }
    }

    fun autoFitDraftRig() {
        val bmp = _uiState.value.draftBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val estimated = withContext(Dispatchers.Default) {
                PhotoRigProcessor.autoEstimateRig(bmp)
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    draftRig = estimated,
                    statusMessage = "Eklemler otomatik hizalandı"
                )
            }
        }
    }

    fun applyDraftRig() {
        val current = _uiState.value
        val bmp = current.draftBitmap ?: return
        val rig = current.draftRig
        val removeBg = current.draftRemoveBackground

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val assets = withContext(Dispatchers.Default) {
                PhotoRigProcessor.buildPuppetAssets(
                    sourceBitmap = bmp,
                    rig = rig,
                    removeBackground = removeBg
                )
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    screenMode = ScreenMode.STAGE,
                    puppetAssets = assets,
                    statusMessage = "Kukla hazır! Sürükleyin veya tarz seçin"
                )
            }
            if (physicsEngine.isInitialized()) {
                physicsEngine.configure(
                    rig = assets.rig,
                    bitmapWidth = assets.sourceBitmap.width,
                    bitmapHeight = assets.sourceBitmap.height,
                    stageW = physicsEngine.stageWidth,
                    stageH = physicsEngine.stageHeight,
                    forceReset = true
                )
            }
        }
    }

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
            physicsEngine.applyGentleRagdollRelease()
        }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun setSpeedMultiplier(value: Float) {
        _uiState.update { it.copy(speedMultiplier = value.coerceIn(0.4f, 2.2f)) }
    }

    fun setGravityScale(value: Float) {
        _uiState.update { it.copy(gravityScale = value.coerceIn(0f, 2.0f)) }
    }

    fun setBounciness(value: Float) {
        _uiState.update { it.copy(bounciness = value.coerceIn(0.1f, 0.85f)) }
    }

    fun setUseTiltGravity(enabled: Boolean) {
        _uiState.update { it.copy(useTiltGravity = enabled) }
    }

    fun toggleShowSkeleton() {
        _uiState.update { it.copy(showSkeleton = !it.showSkeleton) }
    }

    fun setShowSkeleton(enabled: Boolean) {
        _uiState.update { it.copy(showSkeleton = enabled) }
    }

    fun setStageTheme(theme: StageTheme) {
        _uiState.update { it.copy(stageTheme = theme) }
    }

    fun setShowControlsSheet(visible: Boolean) {
        _uiState.update { it.copy(showControlsSheet = visible) }
    }

    fun togglePoseCaptureMode() {
        _uiState.update { state ->
            if (state.customKeyframes.size < 2 && state.isPoseCaptureMode) {
                state.copy(statusMessage = "Oynatmak için en az 2 poz ekleyin")
            } else {
                val nextCapture = !state.isPoseCaptureMode
                state.copy(
                    isPoseCaptureMode = nextCapture,
                    isPlaying = !nextCapture,
                    showSkeleton = if (nextCapture) true else state.showSkeleton
                )
            }
        }
    }

    fun addCustomKeyframe() {
        val offsets = physicsEngine.captureNormalizedKeyframeOffsets()
        if (offsets.isEmpty()) return
        _uiState.update { state ->
            val nextIdx = state.customKeyframes.size + 1
            val keyframe = CustomKeyframe(
                id = System.nanoTime(),
                label = "Poz $nextIdx",
                normalizedOffsets = offsets
            )
            val updated = (state.customKeyframes + keyframe).takeLast(8)
            state.copy(
                customKeyframes = updated,
                statusMessage = "Poz $nextIdx kaydedildi (${updated.size} poz)"
            )
        }
    }

    fun clearCustomKeyframes() {
        _uiState.update {
            it.copy(
                customKeyframes = emptyList(),
                isPoseCaptureMode = true,
                statusMessage = "Özel pozlar temizlendi"
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun shareCurrentFrame(context: Context) {
        val state = _uiState.value
        val assets = state.puppetAssets ?: return
        val jointsSnapshot = physicsEngine.snapshotJoints()
        if (jointsSnapshot.isEmpty()) return

        val stageW = physicsEngine.stageWidth
        val stageH = physicsEngine.stageHeight
        val scale = physicsEngine.bitmapToWorldScale

        viewModelScope.launch {
            val fileUri = withContext(Dispatchers.IO) {
                try {
                    val bitmap = StageRenderer.renderSnapshotBitmap(
                        width = 1080,
                        height = 1440,
                        theme = state.stageTheme,
                        assets = assets,
                        joints = jointsSnapshot,
                        sourceStageW = stageW,
                        sourceStageH = stageH,
                        bitmapToWorldScale = scale,
                        showSkeleton = state.showSkeleton
                    )
                    val dir = File(context.cacheDir, "shared_frames").apply { mkdirs() }
                    val outFile = File(dir, "kuklalab_frame_${System.currentTimeMillis()}.png")
                    FileOutputStream(outFile).use { fos ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
                    }
                    bitmap.recycle()
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        outFile
                    )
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
                context.startActivity(
                    Intent.createChooser(shareIntent, "KuklaLab Karesini Paylaş")
                )
            } else {
                _uiState.update { it.copy(statusMessage = "Kare paylaşılamadı") }
            }
        }
    }
}

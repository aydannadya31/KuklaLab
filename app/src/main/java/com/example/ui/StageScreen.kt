package com.example.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Cyclone
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.RagdollPhysicsEngine
import com.example.engine.RenderPuppet
import com.example.engine.SoundEffect
import com.example.engine.StageEventKind
import com.example.engine.StageRenderExtras
import com.example.engine.StageRenderer
import com.example.model.AnimationStyle
import com.example.model.InteractionTool
import com.example.model.MiniGameMode
import kotlinx.coroutines.isActive
import kotlin.math.hypot

@Composable
fun StageScreen(
    uiState: StudioUiState,
    viewModel: StudioViewModel
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val primaryEngine = viewModel.primaryEngine
    val secondaryEngine = viewModel.secondaryEngine
    val propsEngine = viewModel.propsEngine

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadGalleryPhotoWithAi(context, uri)
        }
    }

    fun launchPhotoPicker() {
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    var tiltGx by remember { mutableFloatStateOf(0f) }
    var tiltGy by remember { mutableFloatStateOf(1f) }
    DisposableEffect(uiState.useTiltGravity) {
        if (!uiState.useTiltGravity) {
            tiltGx = 0f; tiltGy = 1f
            onDispose { }
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val nx = (-event.values[0] / 9.81f).coerceIn(-1.4f, 1.4f)
                    val ny = (event.values[1] / 9.81f).coerceIn(-1.4f, 1.4f)
                    tiltGx = tiltGx * 0.78f + nx * 0.22f
                    tiltGy = tiltGy * 0.78f + ny * 0.22f
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null) sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
            onDispose { sm?.unregisterListener(listener) }
        }
    }

    val latestState by rememberUpdatedState(uiState)
    val latestTiltX by rememberUpdatedState(tiltGx)
    val latestTiltY by rememberUpdatedState(tiltGy)
    var frameTick by remember { mutableLongStateOf(0L) }
    var beatPulse by remember { mutableFloatStateOf(0f) }

    fun buildRenderPuppets(s: StudioUiState): List<RenderPuppet> {
        val list = mutableListOf<RenderPuppet>()
        s.puppetAssets?.let { a ->
            list += RenderPuppet(
                assets = a,
                joints = primaryEngine.snapshotJoints(),
                bitmapToWorldScale = primaryEngine.bitmapToWorldScale,
                grabbedJoint = primaryEngine.grabbedJoint,
                pointerTarget = primaryEngine.pointerTarget,
                pins = primaryEngine.snapshotPins(),
                trails = primaryEngine.snapshotTrails(),
                accessories = s.primaryAccessories
            )
        }
        if (s.isDualPuppetEnabled && s.secondaryAssets != null && secondaryEngine.isInitialized()) {
            list += RenderPuppet(
                assets = s.secondaryAssets,
                joints = secondaryEngine.snapshotJoints(),
                bitmapToWorldScale = secondaryEngine.bitmapToWorldScale,
                grabbedJoint = secondaryEngine.grabbedJoint,
                pointerTarget = secondaryEngine.pointerTarget,
                pins = secondaryEngine.snapshotPins(),
                trails = secondaryEngine.snapshotTrails(),
                accessories = s.secondaryAccessories
            )
        }
        return list
    }

    fun buildExtras(s: StudioUiState, pulse: Float): StageRenderExtras = StageRenderExtras(
        props = propsEngine.snapshotProps(),
        bursts = propsEngine.snapshotBursts(),
        shockwaves = propsEngine.snapshotShockwaves(),
        forceField = propsEngine.activeForceField,
        targetRing = viewModel.miniGameEngine?.activeTarget,
        hazardBalls = viewModel.miniGameEngine?.hazardBalls?.toList().orEmpty(),
        showTrails = s.showTrails,
        beatPulse = pulse
    )

    // 60fps real-time Verlet physics, props, multi-puppet collision, mini-games, beat sync & GIF recorder
    LaunchedEffect(primaryEngine) {
        var lastNanos = 0L
        var beatAccum = 0f
        while (isActive) {
            withFrameNanos { nowNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.032f)
                lastNanos = nowNanos
                val s = latestState
                if (!s.isLoading && s.puppetAssets != null && primaryEngine.isInitialized()) {
                    val effectiveSpeed = if (s.beatSyncEnabled) (s.bpm / 112f) else s.speedMultiplier
                    val engines = viewModel.activeEngines()

                    // Beat sync pulse & subtle beat tick
                    if (s.beatSyncEnabled && s.isPlaying && !s.activeStyle.isPurePhysics) {
                        val beatPeriod = 60f / s.bpm.coerceIn(75f, 160f)
                        beatAccum += dt
                        if (beatAccum >= beatPeriod) {
                            beatAccum -= beatPeriod
                            beatPulse = 1f
                            viewModel.soundEngine?.play(SoundEffect.BEAT_TICK, s.soundEnabled)
                        }
                    }
                    if (beatPulse > 0f) beatPulse = (beatPulse - dt * 3.2f).coerceAtLeast(0f)

                    engines.forEach { engine ->
                        engine.step(
                            dtSec = dt,
                            style = s.activeStyle,
                            isPlaying = s.isPlaying,
                            speedMultiplier = effectiveSpeed,
                            gravityScale = s.gravityScale,
                            bounciness = s.bounciness,
                            tiltGravityX = latestTiltX,
                            tiltGravityY = latestTiltY,
                            useTiltGravity = s.useTiltGravity,
                            customKeyframes = s.customKeyframes,
                            isPoseCaptureMode = s.isPoseCaptureMode,
                            slowMotion = s.slowMotion
                        )
                        if (engine.lastFloorWallImpact > 14f) {
                            viewModel.soundEngine?.play(SoundEffect.IMPACT, s.soundEnabled)
                            viewModel.soundEngine?.vibrate(s.hapticsEnabled, strong = engine.lastFloorWallImpact > 24f)
                        }
                    }

                    if (engines.size == 2) {
                        engines[0].collideWithOther(engines[1])
                    }

                    val propDt = if (s.slowMotion) dt * 0.28f else dt
                    val propEvents = propsEngine.step(
                        dtSec = propDt,
                        stageW = primaryEngine.stageWidth,
                        stageH = primaryEngine.stageHeight,
                        rightInsetPx = primaryEngine.rightInsetPx,
                        gravityScale = s.gravityScale,
                        engines = engines
                    )
                    propEvents.forEach { ev ->
                        val sfx = when (ev.kind) {
                            StageEventKind.BOUNCE -> SoundEffect.BOUNCE
                            StageEventKind.IMPACT -> SoundEffect.IMPACT
                            StageEventKind.WHOOSH -> SoundEffect.WHOOSH
                        }
                        viewModel.soundEngine?.play(sfx, s.soundEnabled)
                        viewModel.soundEngine?.vibrate(s.hapticsEnabled, strong = ev.intensity > 0.8f)
                    }

                    val scored = viewModel.miniGameEngine?.step(
                        dtSec = propDt,
                        stageW = primaryEngine.stageWidth,
                        stageH = primaryEngine.stageHeight,
                        rightInsetPx = primaryEngine.rightInsetPx,
                        engines = engines,
                        propsEngine = propsEngine
                    ) == true
                    if (scored) {
                        viewModel.soundEngine?.play(SoundEffect.SCORE, s.soundEnabled)
                        viewModel.soundEngine?.vibrate(s.hapticsEnabled, strong = true)
                    }
                    if (s.miniGameHud.mode != MiniGameMode.NONE) {
                        viewModel.syncMiniGameHud()
                    }

                    if (s.isRecordingGif) {
                        viewModel.captureGifFrameIfRecording(
                            context = context,
                            dtSec = dt,
                            puppets = buildRenderPuppets(s),
                            extras = buildExtras(s, beatPulse)
                        )
                    }

                    frameTick = nowNanos
                }
            }
        }
    }

    val density = LocalDensity.current
    val rightRailInsetPx = remember(density) { with(density) { 68.dp.toPx() } }
    var activeGrabbedEngine by remember { mutableStateOf<RagdollPhysicsEngine?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Dedicated Top Studio Header Bar (unobstructed)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (uiState.isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${uiState.activeStyle.titleTr} • ${uiState.activeTool.titleTr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        StageIconChip(
                            icon = Icons.Default.AccessibilityNew,
                            contentDescription = stringResource(R.string.action_edit_rig),
                            onClick = viewModel::openRigEditor,
                            testTag = "top_edit_rig_button"
                        )
                        StageIconChip(
                            icon = Icons.Default.Videocam,
                            contentDescription = stringResource(R.string.action_record_gif),
                            onClick = { viewModel.toggleGifRecording(context) },
                            highlighted = uiState.isRecordingGif,
                            testTag = "top_record_gif_button"
                        )
                        StageIconChip(
                            icon = Icons.Default.Share,
                            contentDescription = stringResource(R.string.action_share_frame),
                            onClick = {
                                viewModel.shareCurrentFrame(context, buildRenderPuppets(uiState), buildExtras(uiState, beatPulse))
                            },
                            testTag = "top_share_frame_button"
                        )
                    }
                }
            }

            // 2. Dedicated Open Stage Viewport (100% unobstructed between Top Bar & Bottom Deck)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ragdoll_stage_canvas")
                        .onSizeChanged { size ->
                            val s = latestState
                            if (size.width > 0 && size.height > 0) {
                                s.puppetAssets?.let { a ->
                                    primaryEngine.configure(a.rig, a.sourceBitmap.width, a.sourceBitmap.height, size.width.toFloat(), size.height.toFloat(), false, rightRailInsetPx)
                                }
                                if (s.isDualPuppetEnabled && s.secondaryAssets != null) {
                                    val b = s.secondaryAssets
                                    secondaryEngine.configure(b.rig, b.sourceBitmap.width, b.sourceBitmap.height, size.width.toFloat(), size.height.toFloat(), false, rightRailInsetPx)
                                }
                            }
                        }
                        .pointerInput(primaryEngine) {
                            detectTapGestures { pos ->
                                val s = latestState
                                val engines = viewModel.activeEngines()
                                when (s.activeTool) {
                                    InteractionTool.PIN -> {
                                        var toggled = false
                                        for (eng in engines) {
                                            if (eng.togglePinNearestJoint(pos.x, pos.y)) {
                                                toggled = true
                                                break
                                            }
                                        }
                                        viewModel.refreshPinCount()
                                        viewModel.soundEngine?.play(SoundEffect.POP, s.soundEnabled)
                                        if (toggled) viewModel.soundEngine?.vibrate(s.hapticsEnabled)
                                    }
                                    InteractionTool.SHOCKWAVE -> {
                                        propsEngine.triggerShockwave(pos.x, pos.y, engines)
                                        viewModel.soundEngine?.play(SoundEffect.WHOOSH, s.soundEnabled)
                                        viewModel.soundEngine?.vibrate(s.hapticsEnabled, strong = true)
                                    }
                                    else -> Unit
                                }
                            }
                        }
                        .pointerInput(primaryEngine) {
                            var windStartX = 0f
                            var windStartY = 0f
                            detectDragGestures(
                                onDragStart = { start ->
                                    val s = latestState
                                    val engines = viewModel.activeEngines()
                                    when (s.activeTool) {
                                        InteractionTool.GRAB, InteractionTool.PIN -> {
                                            var picked: RagdollPhysicsEngine? = null
                                            for (eng in engines) {
                                                if (eng.grabNearestJoint(start.x, start.y, maxRadius = 170f) != null) {
                                                    picked = eng
                                                    break
                                                }
                                            }
                                            activeGrabbedEngine = picked
                                            if (picked != null) viewModel.soundEngine?.play(SoundEffect.POP, s.soundEnabled)
                                        }
                                        InteractionTool.WIND -> {
                                            windStartX = start.x; windStartY = start.y
                                            propsEngine.setForceField(InteractionTool.WIND, start.x, start.y, 1f, 0f, true)
                                        }
                                        InteractionTool.BLACK_HOLE -> {
                                            propsEngine.setForceField(InteractionTool.BLACK_HOLE, start.x, start.y, active = true)
                                        }
                                        InteractionTool.SHOCKWAVE -> {
                                            propsEngine.triggerShockwave(start.x, start.y, engines)
                                            viewModel.soundEngine?.play(SoundEffect.WHOOSH, s.soundEnabled)
                                            viewModel.soundEngine?.vibrate(s.hapticsEnabled, strong = true)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    activeGrabbedEngine?.releaseGrabbedJoint()
                                    activeGrabbedEngine = null
                                    propsEngine.setForceField(latestState.activeTool, 0f, 0f, active = false)
                                },
                                onDragCancel = {
                                    activeGrabbedEngine?.releaseGrabbedJoint()
                                    activeGrabbedEngine = null
                                    propsEngine.setForceField(latestState.activeTool, 0f, 0f, active = false)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pos = change.position
                                    when (latestState.activeTool) {
                                        InteractionTool.GRAB, InteractionTool.PIN -> {
                                            activeGrabbedEngine?.dragGrabbedJoint(pos.x, pos.y)
                                        }
                                        InteractionTool.WIND -> {
                                            val dx = pos.x - windStartX
                                            val dy = pos.y - windStartY
                                            val len = hypot(dx, dy).coerceAtLeast(10f)
                                            propsEngine.setForceField(InteractionTool.WIND, pos.x, pos.y, dx / len, dy / len, true)
                                        }
                                        InteractionTool.BLACK_HOLE -> {
                                            propsEngine.setForceField(InteractionTool.BLACK_HOLE, pos.x, pos.y, active = true)
                                        }
                                        else -> Unit
                                    }
                                }
                            )
                        }
                ) {
                    @Suppress("UNUSED_EXPRESSION")
                    frameTick

                    val assets = uiState.puppetAssets
                    if (assets != null && !primaryEngine.isInitialized() && size.width > 0f && size.height > 0f) {
                        primaryEngine.configure(assets.rig, assets.sourceBitmap.width, assets.sourceBitmap.height, size.width, size.height, true, rightRailInsetPx)
                    }

                    drawIntoCanvas { composeCanvas ->
                        StageRenderer.drawStage(
                            canvas = composeCanvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            theme = uiState.stageTheme,
                            puppets = buildRenderPuppets(uiState),
                            showSkeleton = uiState.showSkeleton,
                            extras = buildExtras(uiState, beatPulse)
                        )
                    }
                }

                StageTopHudRow(
                    uiState = uiState,
                    onStopGif = { viewModel.toggleGifRecording(context) },
                    onExitMiniGame = { viewModel.selectMiniGame(MiniGameMode.NONE) },
                    onClearPins = viewModel::clearAllPins,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 12.dp, end = 72.dp)
                )

                // Right-Edge Kinetic Physics Action Rail (strictly outside playfield rightInsetPx)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RailActionButton(
                        icon = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (uiState.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = viewModel::togglePlayPause,
                        testTag = "rail_play_pause_button"
                    )
                    RailActionButton(
                        icon = Icons.Default.SlowMotionVideo,
                        contentDescription = "Ağır Çekim",
                        tint = if (uiState.slowMotion) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = viewModel::toggleSlowMotion,
                        testTag = "rail_slowmo_button"
                    )
                    RailActionButton(
                        icon = toolIcon(uiState.activeTool),
                        contentDescription = "Araç Değiştir",
                        tint = if (uiState.activeTool != InteractionTool.GRAB) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            val entries = InteractionTool.entries
                            val next = entries[(entries.indexOf(uiState.activeTool) + 1) % entries.size]
                            viewModel.selectInteractionTool(next)
                        },
                        testTag = "rail_tool_cycle_button"
                    )
                    RailActionButton(
                        icon = Icons.Default.Bolt,
                        contentDescription = stringResource(R.string.action_jump),
                        tint = MaterialTheme.colorScheme.tertiary,
                        onClick = {
                            viewModel.activeEngines().forEach { it.applyJumpImpulse() }
                            viewModel.soundEngine?.play(SoundEffect.BOUNCE, uiState.soundEnabled)
                        },
                        testTag = "rail_jump_button"
                    )
                    RailActionButton(
                        icon = Icons.Default.Casino,
                        contentDescription = stringResource(R.string.action_tumble),
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = {
                            viewModel.activeEngines().forEach { it.applyTumbleImpulse() }
                            viewModel.soundEngine?.play(SoundEffect.WHOOSH, uiState.soundEnabled)
                        },
                        testTag = "rail_tumble_button"
                    )
                    RailActionButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.action_reset_pose),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            viewModel.activeEngines().forEach { it.resetPose() }
                            viewModel.refreshPinCount()
                        },
                        testTag = "rail_reset_button"
                    )
                }
            }

            // 3. Dedicated Bottom Animation Deck (strictly below stage viewport)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .navigationBarsPadding()
                        .padding(top = 8.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(visible = uiState.activeStyle == AnimationStyle.CUSTOM_LOOP, enter = fadeIn(), exit = fadeOut()) {
                        CustomPoseRecorderBar(
                            uiState = uiState,
                            onAddPose = viewModel::addCustomKeyframe,
                            onToggleCaptureMode = viewModel::togglePoseCaptureMode,
                            onClearPoses = viewModel::clearCustomKeyframes,
                            onOpenPoseLibrary = { viewModel.setShowPoseLibrarySheet(true) }
                        )
                    }

                    AnimationStyleCarousel(
                        selectedStyle = uiState.activeStyle,
                        onSelectStyle = viewModel::selectAnimationStyle
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DeckActionPill(
                            icon = Icons.Default.AddPhotoAlternate,
                            label = "Fotoğraf",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            iconTint = MaterialTheme.colorScheme.onPrimary,
                            onClick = { launchPhotoPicker() },
                            modifier = Modifier.weight(1f).testTag("bottom_pick_photo_button")
                        )
                        DeckActionPill(
                            icon = Icons.Default.Checkroom,
                            label = "Kıyafet AI",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            onClick = { viewModel.setShowWardrobeSheet(true) },
                            modifier = Modifier.weight(1f).testTag("bottom_wardrobe_button")
                        )
                        DeckActionPill(
                            icon = Icons.Default.Tune,
                            label = "Oyun & Sahne",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            onClick = { viewModel.setShowControlsSheet(true) },
                            modifier = Modifier.weight(1.1f).testTag("bottom_studio_controls_button")
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 16.dp, end = 16.dp)
        )

        StudioLoadingOverlay(visible = uiState.isLoading, message = uiState.loadingMessage)

        if (uiState.showControlsSheet) {
            PhysicsAndStageSheet(
                uiState = uiState,
                highScoreForMode = { mode -> viewModel.miniGameEngine?.getHighScore(mode) ?: 0 },
                onDismiss = { viewModel.setShowControlsSheet(false) },
                onPickPhoto = {
                    viewModel.setShowControlsSheet(false)
                    launchPhotoPicker()
                },
                onSelectDemo = { demo -> viewModel.loadDemoCharacter(context, demo) },
                onToggleDualPuppet = { viewModel.toggleDualPuppet(context) },
                onSelectSlot = viewModel::setActivePuppetSlot,
                onAddProp = viewModel::addStageProp,
                onClearProps = viewModel::clearStageProps,
                onSelectMiniGame = viewModel::selectMiniGame,
                onSelectTool = viewModel::selectInteractionTool,
                onToggleSlowMotion = viewModel::toggleSlowMotion,
                onSelectTheme = viewModel::setStageTheme,
                onGravityChange = viewModel::setGravityScale,
                onSpeedChange = viewModel::setSpeedMultiplier,
                onBouncinessChange = viewModel::setBounciness,
                onTiltGravityChange = viewModel::setUseTiltGravity,
                onShowSkeletonChange = viewModel::setShowSkeleton,
                onShowTrailsChange = viewModel::setShowTrails,
                onSoundChange = viewModel::setSoundEnabled,
                onHapticsChange = viewModel::setHapticsEnabled,
                onBeatSyncChange = viewModel::setBeatSyncEnabled,
                onBpmChange = viewModel::setBpm
            )
        }

        if (uiState.showWardrobeSheet) {
            WardrobeAndAccessoriesSheet(
                uiState = uiState,
                onDismiss = { viewModel.setShowWardrobeSheet(false) },
                onSelectSlot = viewModel::setActivePuppetSlot,
                onApplyOutfit = viewModel::applyAiOutfit,
                onApplyStyleCombo = viewModel::applyStyleMatchCombo,
                onApplyRandomOutfit = viewModel::applyRandomOutfit,
                onRestoreOriginal = viewModel::restoreOriginalOutfit,
                onToggleAccessory = viewModel::toggleAccessory,
                onClearError = viewModel::clearAiError
            )
        }

        if (uiState.showPoseLibrarySheet) {
            PoseLibrarySheet(
                uiState = uiState,
                onDismiss = { viewModel.setShowPoseLibrarySheet(false) },
                onDefaultDurationChange = viewModel::setDefaultPoseDuration,
                onDefaultEasingChange = viewModel::setDefaultPoseEasing,
                onSavePack = viewModel::saveCurrentPosePack,
                onLoadPack = viewModel::loadPosePack,
                onDeletePack = viewModel::deletePosePack
            )
        }
    }
}

private fun toolIcon(tool: InteractionTool): ImageVector = when (tool) {
    InteractionTool.GRAB -> Icons.Default.TouchApp
    InteractionTool.PIN -> Icons.Default.PushPin
    InteractionTool.WIND -> Icons.Default.Air
    InteractionTool.BLACK_HOLE -> Icons.Default.Cyclone
    InteractionTool.SHOCKWAVE -> Icons.Default.Flare
}

@Composable
private fun DeckActionPill(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(15.dp))
            .clickable { onClick() },
        color = containerColor,
        shape = RoundedCornerShape(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = contentColor, maxLines = 1)
        }
    }
}

@Composable
private fun StageIconChip(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    highlighted: Boolean = false
) {
    Surface(
        color = if (highlighted) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        shape = CircleShape,
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, if (highlighted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant, CircleShape)
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize().testTag(testTag)) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun RailActionButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp).testTag(testTag)) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(21.dp))
    }
}

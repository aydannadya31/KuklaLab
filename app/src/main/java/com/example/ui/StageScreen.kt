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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.RagdollPhysicsEngine
import com.example.engine.StageRenderer
import com.example.model.AnimationStyle
import com.example.model.DemoCharacter
import com.example.model.StageTheme
import kotlinx.coroutines.isActive

@Composable
fun StageScreen(
    uiState: StudioUiState,
    physicsEngine: RagdollPhysicsEngine,
    onPickPhotoUri: (android.net.Uri) -> Unit,
    onOpenRigEditor: () -> Unit,
    onShareFrame: () -> Unit,
    onSelectStyle: (AnimationStyle) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleSkeleton: () -> Unit,
    onShowControlsSheet: (Boolean) -> Unit,
    onSelectDemo: (DemoCharacter) -> Unit,
    onSelectTheme: (StageTheme) -> Unit,
    onGravityChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onBouncinessChange: (Float) -> Unit,
    onTiltGravityChange: (Boolean) -> Unit,
    onShowSkeletonChange: (Boolean) -> Unit,
    onAddCustomPose: () -> Unit,
    onTogglePoseCapture: () -> Unit,
    onClearCustomPoses: () -> Unit,
    onClearStatusMessage: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPhotoUri(uri)
        }
    }

    fun launchPhotoPicker() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearStatusMessage()
        }
    }

    // Real device accelerometer for tilt-gravity physics mode
    var tiltGx by remember { mutableFloatStateOf(0f) }
    var tiltGy by remember { mutableFloatStateOf(1f) }

    DisposableEffect(uiState.useTiltGravity) {
        if (!uiState.useTiltGravity) {
            tiltGx = 0f
            tiltGy = 1f
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val nx = (-event.values[0] / 9.81f).coerceIn(-1.4f, 1.4f)
                    val ny = (event.values[1] / 9.81f).coerceIn(-1.4f, 1.4f)
                    tiltGx = tiltGx * 0.78f + nx * 0.22f
                    tiltGy = tiltGy * 0.78f + ny * 0.22f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null) {
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
            }
            onDispose {
                sensorManager?.unregisterListener(listener)
            }
        }
    }

    val latestState by rememberUpdatedState(uiState)
    val latestTiltX by rememberUpdatedState(tiltGx)
    val latestTiltY by rememberUpdatedState(tiltGy)
    var frameTick by remember { mutableLongStateOf(0L) }

    // 60fps real-time Verlet physics + procedural animation loop
    LaunchedEffect(physicsEngine) {
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { nowNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nowNanos - lastNanos) / 1_000_000_000f)
                lastNanos = nowNanos
                val s = latestState
                if (!s.isLoading && s.puppetAssets != null && physicsEngine.isInitialized()) {
                    physicsEngine.step(
                        dtSec = dt,
                        style = s.activeStyle,
                        isPlaying = s.isPlaying,
                        speedMultiplier = s.speedMultiplier,
                        gravityScale = s.gravityScale,
                        bounciness = s.bounciness,
                        tiltGravityX = latestTiltX,
                        tiltGravityY = latestTiltY,
                        useTiltGravity = s.useTiltGravity,
                        customKeyframes = s.customKeyframes,
                        isPoseCaptureMode = s.isPoseCaptureMode
                    )
                    frameTick = nowNanos
                }
            }
        }
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val rightRailInsetPx = remember(density) { with(density) { 70.dp.toPx() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Dedicated Top Studio Header Bar (never overlaps character head)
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
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(18.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (uiState.isPlaying) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.primary
                                    )
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${uiState.activeStyle.titleTr} • ${uiState.activeStyle.subtitleTr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StageIconChip(
                            icon = Icons.Default.AccessibilityNew,
                            contentDescription = stringResource(R.string.action_edit_rig),
                            onClick = onOpenRigEditor,
                            testTag = "top_edit_rig_button"
                        )
                        StageIconChip(
                            icon = Icons.Default.Share,
                            contentDescription = stringResource(R.string.action_share_frame),
                            onClick = onShareFrame,
                            testTag = "top_share_frame_button"
                        )
                        StageIconChip(
                            icon = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.label_physics),
                            onClick = { onShowControlsSheet(true) },
                            highlighted = uiState.useTiltGravity,
                            testTag = "top_settings_button"
                        )
                    }
                }
            }

            // 2. Dedicated Open Stage Viewport (100% unobstructed between Top Bar & Bottom Deck)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ragdoll_stage_canvas")
                        .onSizeChanged { size ->
                            val assets = latestState.puppetAssets
                            if (assets != null && size.width > 0 && size.height > 0) {
                                physicsEngine.configure(
                                    rig = assets.rig,
                                    bitmapWidth = assets.sourceBitmap.width,
                                    bitmapHeight = assets.sourceBitmap.height,
                                    stageW = size.width.toFloat(),
                                    stageH = size.height.toFloat(),
                                    forceReset = false,
                                    rightInset = rightRailInsetPx
                                )
                            }
                        }
                        .pointerInput(physicsEngine) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    physicsEngine.grabNearestJoint(start.x, start.y, maxRadius = 170f)
                                },
                                onDragEnd = { physicsEngine.releaseGrabbedJoint() },
                                onDragCancel = { physicsEngine.releaseGrabbedJoint() },
                                onDrag = { change, _ ->
                                    change.consume()
                                    physicsEngine.dragGrabbedJoint(change.position.x, change.position.y)
                                }
                            )
                        }
                ) {
                    @Suppress("UNUSED_EXPRESSION")
                    frameTick

                    val assets = uiState.puppetAssets
                    if (assets != null && !physicsEngine.isInitialized() && size.width > 0f && size.height > 0f) {
                        physicsEngine.configure(
                            rig = assets.rig,
                            bitmapWidth = assets.sourceBitmap.width,
                            bitmapHeight = assets.sourceBitmap.height,
                            stageW = size.width,
                            stageH = size.height,
                            forceReset = true,
                            rightInset = rightRailInsetPx
                        )
                    }

                    drawIntoCanvas { composeCanvas ->
                        StageRenderer.drawStage(
                            canvas = composeCanvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            theme = uiState.stageTheme,
                            assets = assets,
                            joints = physicsEngine.snapshotJoints(),
                            bitmapToWorldScale = physicsEngine.bitmapToWorldScale,
                            showSkeleton = uiState.showSkeleton,
                            grabbedJoint = physicsEngine.grabbedJoint,
                            pointerTarget = physicsEngine.pointerTarget
                        )
                    }
                }

                // Helpful Ragdoll Touch Hint tucked cleanly at top of playfield
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.activeStyle == AnimationStyle.RAGDOLL || uiState.activeStyle == AnimationStyle.ZERO_GRAVITY,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, end = 64.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                        shape = CircleShape,
                        modifier = Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            CircleShape
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.hint_ragdoll_drag),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                // Right-Edge Kinetic Physics Action Rail (outside playfield rightInsetPx)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.84f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RailActionButton(
                        icon = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (uiState.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onTogglePlayPause,
                        testTag = "rail_play_pause_button"
                    )
                    RailActionButton(
                        icon = Icons.Default.Bolt,
                        contentDescription = stringResource(R.string.action_jump),
                        tint = MaterialTheme.colorScheme.tertiary,
                        onClick = { physicsEngine.applyJumpImpulse() },
                        testTag = "rail_jump_button"
                    )
                    RailActionButton(
                        icon = Icons.Default.Casino,
                        contentDescription = stringResource(R.string.action_tumble),
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = { physicsEngine.applyTumbleImpulse() },
                        testTag = "rail_tumble_button"
                    )
                    RailActionButton(
                        icon = if (uiState.showSkeleton) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = stringResource(R.string.label_show_skeleton),
                        tint = if (uiState.showSkeleton) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onToggleSkeleton,
                        testTag = "rail_skeleton_button"
                    )
                    RailActionButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.action_reset_pose),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = { physicsEngine.resetPose() },
                        testTag = "rail_reset_button"
                    )
                }
            }

            // 3. Dedicated Bottom Animation Deck (sits strictly below the stage, never covers legs/feet)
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
                        .padding(top = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(
                        visible = uiState.activeStyle == AnimationStyle.CUSTOM_LOOP,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        CustomPoseRecorderBar(
                            uiState = uiState,
                            onAddPose = onAddCustomPose,
                            onToggleCaptureMode = onTogglePoseCapture,
                            onClearPoses = onClearCustomPoses
                        )
                    }

                    AnimationStyleCarousel(
                        selectedStyle = uiState.activeStyle,
                        onSelectStyle = onSelectStyle
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1.1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { launchPhotoPicker() }
                                .testTag("bottom_pick_photo_button"),
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_pick_photo),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                .clickable { onShowControlsSheet(true) }
                                .testTag("bottom_studio_controls_button"),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.label_physics),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Snackbar feedback
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 16.dp, end = 16.dp)
        )

        // Loading overlay during image cutout / rigging
        AnimatedVisibility(
            visible = uiState.isLoading,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    tonalElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.dp
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Kukla hazırlanıyor...",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Physics, Characters & Stage Settings Bottom Sheet
        if (uiState.showControlsSheet) {
            PhysicsAndStageSheet(
                uiState = uiState,
                onDismiss = { onShowControlsSheet(false) },
                onPickPhoto = {
                    onShowControlsSheet(false)
                    launchPhotoPicker()
                },
                onSelectDemo = onSelectDemo,
                onSelectTheme = onSelectTheme,
                onGravityChange = onGravityChange,
                onSpeedChange = onSpeedChange,
                onBouncinessChange = onBouncinessChange,
                onTiltGravityChange = onTiltGravityChange,
                onShowSkeletonChange = onShowSkeletonChange
            )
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
        color = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
        },
        shape = CircleShape,
        modifier = Modifier
            .size(48.dp)
            .border(
                1.dp,
                if (highlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                CircleShape
            )
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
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
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

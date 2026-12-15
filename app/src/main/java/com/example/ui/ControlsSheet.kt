package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AnimationStyle
import com.example.model.DemoCharacter
import com.example.model.InteractionTool
import com.example.model.MiniGameMode
import com.example.model.PuppetSlot
import com.example.model.StagePropType
import com.example.model.StageTheme
import kotlin.math.roundToInt

fun AnimationStyle.iconVector(): ImageVector = when (this) {
    AnimationStyle.IDLE_STAND -> Icons.Default.AccessibilityNew
    AnimationStyle.RAGDOLL -> Icons.Default.Toys
    AnimationStyle.DANCE_GROOVE -> Icons.Default.MusicNote
    AnimationStyle.WAVE_HELLO -> Icons.Default.WavingHand
    AnimationStyle.WALK_CYCLE -> Icons.AutoMirrored.Filled.DirectionsWalk
    AnimationStyle.SPRINT_RUN -> Icons.AutoMirrored.Filled.DirectionsRun
    AnimationStyle.JUMPING_JACK -> Icons.Default.FitnessCenter
    AnimationStyle.MARTIAL_KICK -> Icons.Default.SportsMartialArts
    AnimationStyle.ROBOT_POP -> Icons.Default.SmartToy
    AnimationStyle.ZERO_GRAVITY -> Icons.Default.RocketLaunch
    AnimationStyle.CUSTOM_LOOP -> Icons.Default.AutoAwesome
}

@Composable
fun AnimationStyleCarousel(
    selectedStyle: AnimationStyle,
    onSelectStyle: (AnimationStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(AnimationStyle.entries) { style ->
            val selected = style == selectedStyle
            val containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
            }
            val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            val iconTint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

            Column(
                modifier = Modifier
                    .width(88.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(containerColor)
                    .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
                    .clickable { onSelectStyle(style) }
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("style_card_${style.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surface
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = style.iconVector(),
                        contentDescription = style.titleTr,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = style.titleTr,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = style.subtitleTr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CustomPoseRecorderBar(
    uiState: StudioUiState,
    onAddPose: () -> Unit,
    onToggleCaptureMode: () -> Unit,
    onClearPoses: () -> Unit,
    onOpenPoseLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pozlar: ${uiState.customKeyframes.size}/10 • ${uiState.defaultPoseEasing.titleTr}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (uiState.isPoseCaptureMode) "Eklemleri pozlayıp ekleyin" else "Sekans oynatılıyor",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            if (uiState.isPoseCaptureMode) {
                Button(
                    onClick = onAddPose,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("custom_add_pose_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Default.FiberManualRecord, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ekle", style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedButton(
                onClick = onToggleCaptureMode,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("custom_play_toggle_button")
            ) {
                Icon(
                    imageVector = if (uiState.isPoseCaptureMode) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }

            OutlinedButton(
                onClick = onOpenPoseLibrary,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("custom_pose_library_button")
            ) {
                Icon(Icons.Default.Bookmark, contentDescription = "Poz Paketleri", modifier = Modifier.size(16.dp))
            }

            if (uiState.customKeyframes.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onClearPoses() }
                        .testTag("custom_clear_poses_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.action_clear_poses),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysicsAndStageSheet(
    uiState: StudioUiState,
    highScoreForMode: (MiniGameMode) -> Int,
    onDismiss: () -> Unit,
    onPickPhoto: () -> Unit,
    onSelectDemo: (DemoCharacter) -> Unit,
    onToggleDualPuppet: () -> Unit,
    onSelectSlot: (PuppetSlot) -> Unit,
    onAddProp: (StagePropType) -> Unit,
    onClearProps: () -> Unit,
    onSelectMiniGame: (MiniGameMode) -> Unit,
    onSelectTool: (InteractionTool) -> Unit,
    onToggleSlowMotion: () -> Unit,
    onSelectTheme: (StageTheme) -> Unit,
    onGravityChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onBouncinessChange: (Float) -> Unit,
    onTiltGravityChange: (Boolean) -> Unit,
    onShowSkeletonChange: (Boolean) -> Unit,
    onShowTrailsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onBeatSyncChange: (Boolean) -> Unit,
    onBpmChange: (Float) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Sahne & Objeler", "Oyun & Güçler", "Fizik & Ses")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            PrimaryTabRow(
                selectedTabIndex = tabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                        modifier = Modifier.testTag("controls_tab_$idx")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tabIndex) {
                    0 -> StageAndPropsTab(
                        uiState = uiState,
                        onPickPhoto = onPickPhoto,
                        onSelectDemo = onSelectDemo,
                        onToggleDualPuppet = onToggleDualPuppet,
                        onSelectSlot = onSelectSlot,
                        onAddProp = onAddProp,
                        onClearProps = onClearProps,
                        onSelectTheme = onSelectTheme
                    )
                    1 -> GamesAndForcesTab(
                        uiState = uiState,
                        highScoreForMode = highScoreForMode,
                        onSelectMiniGame = onSelectMiniGame,
                        onSelectTool = onSelectTool,
                        onToggleSlowMotion = onToggleSlowMotion
                    )
                    else -> PhysicsAndAudioTab(
                        uiState = uiState,
                        onGravityChange = onGravityChange,
                        onSpeedChange = onSpeedChange,
                        onBouncinessChange = onBouncinessChange,
                        onTiltGravityChange = onTiltGravityChange,
                        onShowSkeletonChange = onShowSkeletonChange,
                        onShowTrailsChange = onShowTrailsChange,
                        onSoundChange = onSoundChange,
                        onHapticsChange = onHapticsChange,
                        onBeatSyncChange = onBeatSyncChange,
                        onBpmChange = onBpmChange
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun StageAndPropsTab(
    uiState: StudioUiState,
    onPickPhoto: () -> Unit,
    onSelectDemo: (DemoCharacter) -> Unit,
    onToggleDualPuppet: () -> Unit,
    onSelectSlot: (PuppetSlot) -> Unit,
    onAddProp: (StagePropType) -> Unit,
    onClearProps: () -> Unit,
    onSelectTheme: (StageTheme) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Sahne Objeleri (${uiState.propCount})", style = MaterialTheme.typography.titleMedium)
        if (uiState.propCount > 0) {
            OutlinedButton(
                onClick = onClearProps,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("clear_props_button")
            ) {
                Text("Temizle", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(StagePropType.entries) { prop ->
            Button(
                onClick = { onAddProp(prop) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_prop_${prop.name.lowercase()}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text("+ ${prop.titleTr}", style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    ToggleRow(
        icon = Icons.Default.GroupAdd,
        title = "Çift Kukla Modu (2 Karakter)",
        subtitle = "İki kukla sahnede çarpışır veya birlikte dans eder",
        checked = uiState.isDualPuppetEnabled,
        onCheckedChange = { onToggleDualPuppet() },
        testTag = "switch_dual_puppet"
    )

    if (uiState.isDualPuppetEnabled) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PuppetSlot.entries.forEach { slot ->
                FilterChip(
                    selected = uiState.activeSlot == slot,
                    onClick = { onSelectSlot(slot) },
                    label = { Text("Düzenle: ${slot.titleTr}") },
                    modifier = Modifier.testTag("sheet_slot_${slot.name.lowercase()}")
                )
            }
        }
    }

    Text(stringResource(R.string.label_characters), style = MaterialTheme.typography.titleMedium)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .height(114.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceVariant)
                        )
                    )
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                    .clickable { onPickPhoto() }
                    .testTag("sheet_pick_photo_card"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(8.dp)) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("AI Fotoğraf", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        items(DemoCharacter.entries) { demo ->
            val selected = uiState.activeDemo == demo
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .height(114.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .clickable { onSelectDemo(demo) }
                    .testTag("sheet_demo_${demo.name.lowercase()}")
            ) {
                Image(painter = painterResource(demo.drawableRes), contentDescription = demo.titleTr, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(demo.titleTr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Text(stringResource(R.string.label_stage_theme), style = MaterialTheme.typography.titleMedium)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(StageTheme.entries) { theme ->
            FilterChip(
                selected = uiState.stageTheme == theme,
                onClick = { onSelectTheme(theme) },
                label = { Text(theme.titleTr) },
                modifier = Modifier.testTag("theme_chip_${theme.name.lowercase()}"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    }
}

@Composable
private fun GamesAndForcesTab(
    uiState: StudioUiState,
    highScoreForMode: (MiniGameMode) -> Int,
    onSelectMiniGame: (MiniGameMode) -> Unit,
    onSelectTool: (InteractionTool) -> Unit,
    onToggleSlowMotion: () -> Unit
) {
    Text("Mini Oyun Modları", style = MaterialTheme.typography.titleMedium)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MiniGameMode.entries.forEach { mode ->
            val selected = uiState.miniGameHud.mode == mode
            val hi = highScoreForMode(mode)
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .clickable { onSelectMiniGame(mode) }
                    .testTag("minigame_${mode.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(mode.titleTr, style = MaterialTheme.typography.titleSmall)
                            Text(mode.subtitleTr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (mode != MiniGameMode.NONE && hi > 0) {
                        Text("Rekor: $hi", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Text("Etkileşim & Kuvvet Araçları", style = MaterialTheme.typography.titleMedium)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(InteractionTool.entries) { tool ->
            FilterChip(
                selected = uiState.activeTool == tool,
                onClick = { onSelectTool(tool) },
                label = { Text(tool.titleTr) },
                modifier = Modifier.testTag("tool_chip_${tool.name.lowercase()}"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    }
    Text(uiState.activeTool.hintTr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

    ToggleRow(
        icon = Icons.Default.SlowMotionVideo,
        title = "Ağır Çekim (Slow-Mo 0.25x)",
        subtitle = "Tüm fizik çarpışmalarını sinematik yavaşlat",
        checked = uiState.slowMotion,
        onCheckedChange = { onToggleSlowMotion() },
        testTag = "switch_slow_motion"
    )
}

@Composable
private fun PhysicsAndAudioTab(
    uiState: StudioUiState,
    onGravityChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onBouncinessChange: (Float) -> Unit,
    onTiltGravityChange: (Boolean) -> Unit,
    onShowSkeletonChange: (Boolean) -> Unit,
    onShowTrailsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onBeatSyncChange: (Boolean) -> Unit,
    onBpmChange: (Float) -> Unit
) {
    LabeledSlider(stringResource(R.string.label_gravity), "${(uiState.gravityScale * 100).roundToInt()}%", uiState.gravityScale, 0f..2.0f, onGravityChange, "slider_gravity")
    LabeledSlider(stringResource(R.string.label_speed), "${String.format("%.1f", uiState.speedMultiplier)}x", uiState.speedMultiplier, 0.4f..2.2f, onSpeedChange, "slider_speed")
    LabeledSlider(stringResource(R.string.label_bounciness), "${(uiState.bounciness * 100).roundToInt()}%", uiState.bounciness, 0.1f..0.85f, onBouncinessChange, "slider_bounciness")

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    ToggleRow(Icons.Default.VolumeUp, "Ses Efektleri", "Çarpışma, zıplama ve skor sesleri", uiState.soundEnabled, onSoundChange, "switch_sound")
    ToggleRow(Icons.Default.Vibration, "Titreşim (Haptic)", "Yakalama ve sert darbe titreşimi", uiState.hapticsEnabled, onHapticsChange, "switch_haptics")
    ToggleRow(Icons.Default.GraphicEq, "Ritim Senkronizasyonu", "Dans hızını BPM ritmine kilitler", uiState.beatSyncEnabled, onBeatSyncChange, "switch_beat_sync")

    if (uiState.beatSyncEnabled) {
        LabeledSlider("Tempo (BPM)", "${uiState.bpm.roundToInt()} BPM", uiState.bpm, 75f..160f, onBpmChange, "slider_bpm")
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    ToggleRow(Icons.Default.Waves, "Hareket İzleri", "Hızlı el ve ayak hareketlerinde neon iz", uiState.showTrails, onShowTrailsChange, "switch_trails")
    ToggleRow(Icons.Default.ScreenRotation, stringResource(R.string.label_tilt_gravity), "Telefonu eğerek yerçekimini yönlendir", uiState.useTiltGravity, onTiltGravityChange, "switch_tilt_gravity")
    ToggleRow(Icons.Default.Visibility, stringResource(R.string.label_show_skeleton), "Canlı eklem ve kemik noktalarını göster", uiState.showSkeleton, onShowSkeletonChange, "switch_show_skeleton")
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onSecondary, checkedTrackColor = MaterialTheme.colorScheme.secondary)
        )
    }
}

package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.JointGroup
import com.example.model.JointId
import com.example.model.NormalizedRig
import com.example.model.Vec2
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricTangerine
import com.example.ui.theme.NeonMint
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun RigEditorScreen(
    uiState: StudioUiState,
    onUpdateJoint: (JointId, Vec2) -> Unit,
    onToggleRemoveBg: (Boolean) -> Unit,
    onAutoFit: () -> Unit,
    onApply: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val bitmap = uiState.draftBitmap ?: return
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    var activeJoint by remember { mutableStateOf<JointId?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("rig_editor_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    text = stringResource(R.string.rig_editor_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.rig_editor_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active Joint Callout Indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(visible = activeJoint != null) {
                activeJoint?.let { joint ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            CircleShape
                        )
                    ) {
                        Text(
                            text = "Taşınıyor: ${joint.labelTr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Interactive Photo + Draggable Skeleton Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
        ) {
            val density = LocalDensity.current
            val boxW = with(density) { maxWidth.toPx() }
            val boxH = with(density) { maxHeight.toPx() }

            val imgW = bitmap.width.toFloat().coerceAtLeast(1f)
            val imgH = bitmap.height.toFloat().coerceAtLeast(1f)
            val fitScale = min(boxW / imgW, boxH / imgH) * 0.94f
            val drawW = imgW * fitScale
            val drawH = imgH * fitScale
            val offsetX = (boxW - drawW) * 0.5f
            val offsetY = (boxH - drawH) * 0.5f

            val currentRig = uiState.draftRig

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("rig_editor_canvas")
                    .pointerInput(drawW, drawH, offsetX, offsetY, currentRig) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                var nearest: JointId? = null
                                var minD = 92f
                                for (id in JointId.entries) {
                                    val j = currentRig[id]
                                    val px = offsetX + j.x * drawW
                                    val py = offsetY + j.y * drawH
                                    val d = hypot(px - startOffset.x, py - startOffset.y)
                                    if (d < minD) {
                                        minD = d
                                        nearest = id
                                    }
                                }
                                activeJoint = nearest
                            },
                            onDragEnd = { activeJoint = null },
                            onDragCancel = { activeJoint = null },
                            onDrag = { change, _ ->
                                val id = activeJoint ?: return@detectDragGestures
                                change.consume()
                                val nx = ((change.position.x - offsetX) / drawW).coerceIn(0.03f, 0.97f)
                                val ny = ((change.position.y - offsetY) / drawH).coerceIn(0.03f, 0.97f)
                                onUpdateJoint(id, Vec2(nx, ny))
                            }
                        )
                    }
            ) {
                // Draw source photo fitted cleanly
                drawImage(
                    image = imageBitmap,
                    dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
                    dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt())
                )

                // Dark scrim subtly frames the skeleton for readability
                drawRect(
                    color = Color.Black.copy(alpha = 0.18f),
                    topLeft = Offset(offsetX, offsetY),
                    size = androidx.compose.ui.geometry.Size(drawW, drawH)
                )

                // Draw skeleton bones
                for ((a, b) in NormalizedRig.SKELETON_BONES) {
                    val ja = currentRig[a]
                    val jb = currentRig[b]
                    val pA = Offset(offsetX + ja.x * drawW, offsetY + ja.y * drawH)
                    val pB = Offset(offsetX + jb.x * drawW, offsetY + jb.y * drawH)
                    drawLine(
                        color = Color.Black.copy(alpha = 0.55f),
                        start = pA,
                        end = pB,
                        strokeWidth = 9f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = NeonMint.copy(alpha = 0.92f),
                        start = pA,
                        end = pB,
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                }

                // Draw draggable color-coded joint handles
                for (id in JointId.entries) {
                    val j = currentRig[id]
                    val center = Offset(offsetX + j.x * drawW, offsetY + j.y * drawH)
                    val isSelected = id == activeJoint
                    val fill = when (id.group) {
                        JointGroup.CORE -> ElectricTangerine
                        JointGroup.LEFT_ARM, JointGroup.RIGHT_ARM -> NeonMint
                        JointGroup.LEFT_LEG, JointGroup.RIGHT_LEG -> AmberGold
                    }
                    val radius = if (isSelected) 20f else 13f
                    if (isSelected) {
                        drawCircle(
                            color = fill.copy(alpha = 0.28f),
                            radius = 34f,
                            center = center
                        )
                    }
                    drawCircle(color = fill, radius = radius, center = center)
                    drawCircle(
                        color = Color.White,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 3.5f)
                    )
                }
            }
        }

        // Bottom Controls Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ContentCut,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.label_remove_bg),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Düz arka planları otomatik keser",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = uiState.draftRemoveBackground,
                        onCheckedChange = onToggleRemoveBg,
                        modifier = Modifier.testTag("rig_remove_bg_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                            checkedTrackColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onAutoFit,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("rig_auto_fit_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_auto_fit),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = onApply,
                        modifier = Modifier
                            .weight(1.25f)
                            .height(50.dp)
                            .testTag("rig_apply_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_apply_rig),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

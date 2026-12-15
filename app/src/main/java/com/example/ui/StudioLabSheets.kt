package com.example.ui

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccessoryType
import com.example.model.ColorPaletteFilter
import com.example.model.OutfitCategory
import com.example.model.OutfitPreset
import com.example.model.PoseEasing
import com.example.model.PuppetSlot
import com.example.model.SavedPosePack
import com.example.model.StyleMatchCombo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeAndAccessoriesSheet(
    uiState: StudioUiState,
    onDismiss: () -> Unit,
    onSelectSlot: (PuppetSlot) -> Unit,
    onApplyOutfit: (OutfitPreset, String) -> Unit,
    onApplyStyleCombo: (StyleMatchCombo) -> Unit,
    onApplyRandomOutfit: (OutfitCategory?, ColorPaletteFilter) -> Unit,
    onRestoreOriginal: () -> Unit,
    onToggleAccessory: (AccessoryType) -> Unit,
    onClearError: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedColorFilter by remember { mutableStateOf(ColorPaletteFilter.ALL) }
    var customPrompt by remember { mutableStateOf("") }

    val activeAccessories = if (uiState.activeSlot == PuppetSlot.PRIMARY) {
        uiState.primaryAccessories
    } else {
        uiState.secondaryAccessories
    }
    val activeOutfit = if (uiState.activeSlot == PuppetSlot.PRIMARY) {
        uiState.activePrimaryOutfit
    } else {
        uiState.activeSecondaryOutfit
    }

    val tabs = listOf(
        "Kıyafet (${OutfitPreset.readyWearList.size})",
        "Kostüm (${OutfitPreset.costumePaletteList.size})",
        "Özel & Aksesuar"
    )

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
            // Header with Title, Shuffle & Restore
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Checkroom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Kıyafet & Kostüm Dolabı", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "52 hazır palet • Tek tıkla değiştir",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cat = when (tabIndex) {
                                0 -> OutfitCategory.READY_WEAR
                                1 -> OutfitCategory.COSTUME_PALETTE
                                else -> null
                            }
                            onApplyRandomOutfit(cat, selectedColorFilter)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("wardrobe_random_button")
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = "Rastgele", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = onRestoreOriginal,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("wardrobe_restore_button")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Orijinal", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (uiState.isDualPuppetEnabled) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PuppetSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = uiState.activeSlot == slot,
                            onClick = { onSelectSlot(slot) },
                            label = { Text(slot.titleTr) },
                            modifier = Modifier.testTag("wardrobe_slot_${slot.name.lowercase()}")
                        )
                    }
                }
            }

            PrimaryTabRow(
                selectedTabIndex = tabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                        modifier = Modifier.testTag("wardrobe_tab_$idx")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.aiErrorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.aiErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Kapat",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .clickable { onClearError() }
                                    .padding(start = 8.dp)
                            )
                        }
                    }
                }

                when (tabIndex) {
                    0, 1 -> {
                        val baseList = if (tabIndex == 0) OutfitPreset.readyWearList else OutfitPreset.costumePaletteList
                        val query = searchQuery.trim().lowercase()
                        val filtered = baseList.filter { preset ->
                            selectedColorFilter.matches(preset) && (
                                query.isEmpty() ||
                                    preset.titleTr.lowercase().contains(query) ||
                                    preset.subtitleTr.lowercase().contains(query)
                                )
                        }

                        // Quick Style-Matching Combinations Strip
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Hızlı Stil Eşleştirme Kombinleri",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Kıyafet + Aksesuar + Sahne",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StyleMatchCombo.curatedCombos, key = { it.id }) { combo ->
                                    val isComboActive = combo.outfit == activeOutfit &&
                                        combo.accessories.all { it in activeAccessories } &&
                                        combo.stageTheme == uiState.stageTheme
                                    StyleComboQuickCard(
                                        combo = combo,
                                        isActive = isComboActive,
                                        onClick = { onApplyStyleCombo(combo) }
                                    )
                                }
                            }
                        }

                        // Color Palette Recommendations Filter Strip
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Renk Paleti Önerileri",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${filtered.size} seçenek",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(ColorPaletteFilter.entries) { colorFilter ->
                                    val selected = selectedColorFilter == colorFilter
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedColorFilter = colorFilter },
                                        leadingIcon = {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                colorFilter.previewColors.take(2).forEach { hex ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(hex))
                                                            .border(0.8.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                                    )
                                                }
                                            }
                                        },
                                        label = { Text(colorFilter.titleTr, style = MaterialTheme.typography.labelMedium) },
                                        modifier = Modifier.testTag("color_filter_${colorFilter.name.lowercase()}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(if (tabIndex == 0) "Hazır kıyafet ara..." else "Kostüm paleti ara...")
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wardrobe_search_input")
                        )

                        if (filtered.isEmpty()) {
                            Text(
                                text = "Bu renk paleti veya aramayla eşleşen kıyafet bulunamadı.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            // 2-column lookbook grid (smooth inside ModalBottomSheet scroll)
                            filtered.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { preset ->
                                        OutfitPaletteCard(
                                            preset = preset,
                                            isActive = preset == activeOutfit,
                                            isCached = preset.name in uiState.cachedOutfitNames,
                                            onClick = { onApplyOutfit(preset, "") },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = "Anlık Aksesuarlar (Eklemlere Takılır)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AccessoryType.entries) { acc ->
                                val selected = acc in activeAccessories
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleAccessory(acc) },
                                    label = { Text(acc.titleTr) },
                                    modifier = Modifier.testTag("accessory_chip_${acc.name.lowercase()}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "Kendi Kıyafetini Tarif Et (AI)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Yüz kimliği ve ragdoll A-pozu korunarak tarif ettiğiniz tam kıyafetle yeniden render edilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = customPrompt,
                            onValueChange = { customPrompt = it },
                            label = { Text("Örn. Yeşil deri ceket, siyah pantolon ve bot") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_outfit_input"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Button(
                            onClick = {
                                if (customPrompt.isNotBlank()) {
                                    onApplyOutfit(OutfitPreset.STREETWEAR, customPrompt)
                                }
                            },
                            enabled = customPrompt.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("apply_custom_outfit_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Özel Kıyafeti Giydir", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun StyleComboQuickCard(
    combo: StyleMatchCombo,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val swatchColors = combo.outfit.paletteColors.map { Color(it) }
    Column(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isActive) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(10.dp)
            .testTag("style_combo_${combo.id}"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                swatchColors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(0.8.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = if (isActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = combo.titleTr,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = combo.subtitleTr,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OutfitPaletteCard(
    preset: OutfitPreset,
    isActive: Boolean,
    isCached: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatchColors = preset.paletteColors.map { Color(it) }
    val borderColor = when {
        isActive -> MaterialTheme.colorScheme.primary
        isCached -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(if (isActive) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(11.dp)
            .testTag("outfit_preset_${preset.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Signature 3-color palette gradient strip + swatch dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                swatchColors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                    )
                }
            }
            if (isActive) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Seçili",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
            } else if (isCached) {
                Text(
                    text = "Anlık",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        // Mini palette accent bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(swatchColors))
        )

        Text(
            text = preset.titleTr,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = preset.subtitleTr,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoseLibrarySheet(
    uiState: StudioUiState,
    onDismiss: () -> Unit,
    onDefaultDurationChange: (Float) -> Unit,
    onDefaultEasingChange: (PoseEasing) -> Unit,
    onSavePack: (String) -> Unit,
    onLoadPack: (SavedPosePack) -> Unit,
    onDeletePack: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var packName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Özel Sekans & Poz Kütüphanesi", style = MaterialTheme.typography.titleLarge)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Yeni Poz Geçiş Süresi", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${String.format("%.2f", uiState.defaultPoseDuration)} sn",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = uiState.defaultPoseDuration,
                    onValueChange = onDefaultDurationChange,
                    valueRange = 0.25f..2.5f,
                    modifier = Modifier.testTag("pose_duration_slider")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PoseEasing.entries.forEach { easing ->
                        FilterChip(
                            selected = uiState.defaultPoseEasing == easing,
                            onClick = { onDefaultEasingChange(easing) },
                            label = { Text(easing.titleTr) },
                            modifier = Modifier.testTag("pose_easing_${easing.name.lowercase()}")
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text("Mevcut Sekansı Paket Olarak Kaydet (${uiState.customKeyframes.size} poz)", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = packName,
                    onValueChange = { packName = it },
                    label = { Text("Paket adı (örn. Breakdance)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pose_pack_name_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                Button(
                    onClick = {
                        onSavePack(packName)
                        packName = ""
                    },
                    enabled = uiState.customKeyframes.size >= 2,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("save_pose_pack_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Kaydet")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text("Kayıtlı Animasyon Paketleri", style = MaterialTheme.typography.titleMedium)
            if (uiState.savedPosePacks.isEmpty()) {
                Text(
                    text = "Henüz kayıtlı paket yok. Özel Sekans modunda en az 2 poz yakalayıp buraya kaydedebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                uiState.savedPosePacks.forEach { pack ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pack.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${pack.keyframes.size} poz",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onLoadPack(pack) },
                                    modifier = Modifier.testTag("load_pack_${pack.id}")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Yükle", tint = MaterialTheme.colorScheme.secondary)
                                }
                                IconButton(
                                    onClick = { onDeletePack(pack.id) },
                                    modifier = Modifier.testTag("delete_pack_${pack.id}")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

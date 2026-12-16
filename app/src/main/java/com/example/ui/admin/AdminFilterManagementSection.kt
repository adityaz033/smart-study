package com.example.ui.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CameraFilterConfig
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSectionHeader
import com.example.ui.components.SmartTextField
import com.example.ui.components.StatusPill
import com.example.ui.social.CameraEffectKey
import com.example.ui.social.CameraFilterCategory
import com.example.ui.social.CameraFilterDefinition
import com.example.ui.social.CameraFilterLibrary
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing

@Composable
fun AdminFilterManagementTab(
    remoteConfigs: List<CameraFilterConfig>,
    onSaveFilter: (CameraFilterConfig) -> Unit,
    onDeleteFilter: (filterId: String, filterName: String) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    val remoteIds = remember(remoteConfigs) { remoteConfigs.map { it.id }.toSet() }
    val mergedFilters = remember(remoteConfigs) {
        CameraFilterLibrary.mergeWithRemoteConfigs(remoteConfigs, includeDisabled = true)
    }
    var selectedCategory by remember { mutableStateOf(CameraFilterCategory.ALL) }
    var editingConfig by remember { mutableStateOf<CameraFilterConfig?>(null) }

    val displayed = remember(mergedFilters, selectedCategory) {
        if (selectedCategory == CameraFilterCategory.ALL) {
            mergedFilters
        } else {
            mergedFilters.filter { it.category == selectedCategory }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_filters_tab_root"),
        contentPadding = PaddingValues(SmartSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = ext.coralAccent.copy(alpha = 0.45f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ext.coralAccent)
                    Text("Camera Filter Library & Metadata", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Enable/disable filters, feature favorites, publish custom filter presets, and control Android API compatibility dynamically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                SmartPrimaryButton(
                    text = "Add Custom Filter",
                    onClick = {
                        editingConfig = CameraFilterConfig(
                            id = "",
                            key = CameraEffectKey.NATURAL.name,
                            name = "",
                            category = CameraFilterCategory.PROFESSIONAL.id,
                            iconEmoji = "✨",
                            enabled = true,
                            featured = true,
                            version = 1L,
                            minApiLevel = 24L
                        )
                    },
                    icon = Icons.Filled.Add,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_add_filter_button")
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    CameraFilterCategory.ALL,
                    CameraFilterCategory.FACE_AR,
                    CameraFilterCategory.DATE_TIME,
                    CameraFilterCategory.GREETING,
                    CameraFilterCategory.FRAME,
                    CameraFilterCategory.PROFESSIONAL
                ).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        item {
            SmartSectionHeader(title = "Filters (${displayed.size})")
        }

        items(displayed, key = { it.id }) { def ->
            val hasRemoteOverride = def.id in remoteIds
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_filter_card_${def.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "${def.iconEmoji} ${def.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${def.category.label} • Effect: ${def.effectKey.name} • v${def.version} • API ${def.minApiLevel}+",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (def.compatibilityNote.isNotBlank()) {
                            Text(
                                text = def.compatibilityNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.goldAccent
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(
                            text = if (def.enabled) "ENABLED" else "DISABLED",
                            color = if (def.enabled) ext.mintProgress else MaterialTheme.colorScheme.error
                        )
                        if (def.featured) {
                            StatusPill("FEATURED", ext.goldAccent)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onSaveFilter(def.toConfig(enabledOverride = !def.enabled)) },
                        shape = RoundedCornerShape(SmartRadius.pill),
                        modifier = Modifier.testTag("admin_filter_toggle_${def.id}")
                    ) {
                        Text(if (def.enabled) "Disable" else "Enable")
                    }
                    OutlinedButton(
                        onClick = { editingConfig = def.toConfig() },
                        shape = RoundedCornerShape(SmartRadius.pill),
                        modifier = Modifier.testTag("admin_filter_edit_${def.id}")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Edit")
                    }
                    if (hasRemoteOverride) {
                        OutlinedButton(
                            onClick = { onDeleteFilter(def.id, def.name) },
                            shape = RoundedCornerShape(SmartRadius.pill),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("admin_filter_delete_${def.id}")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    val draft = editingConfig
    if (draft != null) {
        var name by remember(draft.id) { mutableStateOf(draft.name) }
        var emoji by remember(draft.id) { mutableStateOf(draft.iconEmoji) }
        var category by remember(draft.id) { mutableStateOf(draft.category) }
        var effectKeyName by remember(draft.id) { mutableStateOf(draft.key) }
        var enabled by remember(draft.id) { mutableStateOf(draft.enabled) }
        var featured by remember(draft.id) { mutableStateOf(draft.featured) }
        var requiresFace by remember(draft.id) { mutableStateOf(draft.requiresFaceTracking) }
        var version by remember(draft.id) { mutableLongStateOf(draft.version.coerceAtLeast(1L)) }
        var minApi by remember(draft.id) { mutableStateOf(draft.minApiLevel.toString()) }
        var compatNote by remember(draft.id) { mutableStateOf(draft.compatibilityNote) }

        AlertDialog(
            onDismissRequest = { editingConfig = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = {
                Text(
                    text = if (draft.id.isBlank()) "Create Camera Filter" else "Edit Camera Filter",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmartTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Filter Display Name",
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_filter_name_input")
                    )
                    SmartTextField(
                        value = emoji,
                        onValueChange = { emoji = it },
                        label = "Badge Emoji",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            CameraFilterCategory.FACE_AR,
                            CameraFilterCategory.DATE_TIME,
                            CameraFilterCategory.GREETING,
                            CameraFilterCategory.FRAME,
                            CameraFilterCategory.PROFESSIONAL
                        ).forEach { cat ->
                            FilterChip(
                                selected = category == cat.id,
                                onClick = { category = cat.id },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                    Text("Effect Rendering Pipeline", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            CameraEffectKey.NATURAL,
                            CameraEffectKey.WARM,
                            CameraEffectKey.COOL,
                            CameraEffectKey.CINEMATIC,
                            CameraEffectKey.VINTAGE,
                            CameraEffectKey.AR_STUDY_CROWN,
                            CameraEffectKey.AR_CAT_WHISKERS,
                            CameraEffectKey.DT_LIVE_TIME,
                            CameraEffectKey.GREET_GOOD_MORNING,
                            CameraEffectKey.FRAME_PASTEL
                        ).forEach { eff ->
                            FilterChip(
                                selected = effectKeyName.equals(eff.name, ignoreCase = true),
                                onClick = { effectKeyName = eff.name },
                                label = { Text(eff.name.lowercase().replace("_", " ")) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enabled for Users")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Featured in Carousel")
                        Switch(checked = featured, onCheckedChange = { featured = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Requires Face Tracking")
                        Switch(checked = requiresFace, onCheckedChange = { requiresFace = it })
                    }
                    SmartTextField(
                        value = minApi,
                        onValueChange = { minApi = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = "Min Android API (24-36)",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SmartTextField(
                        value = compatNote,
                        onValueChange = { compatNote = it },
                        label = "Compatibility / Release Note",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save Filter",
                    onClick = {
                        onSaveFilter(
                            draft.copy(
                                key = effectKeyName,
                                name = name,
                                category = category,
                                iconEmoji = emoji.ifBlank { "✨" },
                                enabled = enabled,
                                featured = featured,
                                requiresFaceTracking = requiresFace,
                                version = if (draft.id.isBlank()) 1L else version + 1L,
                                minApiLevel = (minApi.toLongOrNull() ?: 24L).coerceIn(24L, 36L),
                                compatibilityNote = compatNote
                            )
                        )
                        editingConfig = null
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.testTag("admin_filter_save_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { editingConfig = null }) { Text("Cancel") }
            }
        )
    }
}

private fun CameraFilterDefinition.toConfig(enabledOverride: Boolean = enabled): CameraFilterConfig =
    CameraFilterConfig(
        id = id,
        key = effectKey.name,
        name = name,
        category = category.id,
        iconEmoji = iconEmoji,
        enabled = enabledOverride,
        featured = featured,
        requiresFaceTracking = requiresFaceTracking,
        supportsIntensity = supportsIntensity,
        version = version,
        minApiLevel = minApiLevel.toLong(),
        compatibilityNote = compatibilityNote
    )

package com.example.ui.social

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.data.remote.CompressedMediaResult
import com.example.data.remote.MediaCompressionHelper
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CoralRed
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.PeachAccent
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SoftCreamBg
import com.example.ui.theme.SunshineYellow
import java.util.Locale
import java.util.UUID

private val EDITOR_STICKER_PALETTE = listOf("✨", "🔥", "❤️", "🎓", "📸", "🎉", "😎", "🌟")
private val EDITOR_TEXT_COLORS = listOf(
    Color.White,
    Color(0xFF292929),
    CoralRed,
    SunshineYellow,
    PeachAccent,
    Color(0xFF2CB579)
)

@Composable
fun MediaPreviewEditorScreen(
    draft: CapturedMediaDraft,
    friends: List<UserProfile>,
    onDiscardBack: () -> Unit,
    onSendSnap: (targetFriend: UserProfile, media: CompressedMediaResult, caption: String) -> Unit,
    onPostStory: (caption: String, visibility: String, media: CompressedMediaResult) -> Unit,
    onSaveMemory: (title: String, caption: String, collection: String, media: CompressedMediaResult) -> Unit,
    onPostFeed: (caption: String, visibility: String, media: CompressedMediaResult) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    BackHandler(onBack = onDiscardBack)

    var postFilter by remember(draft) { mutableStateOf(draft.postFilter) }
    var postOverlay by remember(draft) { mutableStateOf(draft.postOverlay) }
    var cropPreset by remember(draft) { mutableStateOf(CropAspectPreset.ORIGINAL) }
    var brightness by remember(draft) { mutableFloatStateOf(0f) } // -0.35..0.35
    var contrast by remember(draft) { mutableFloatStateOf(1f) }   // 0.65..1.55
    var saturation by remember(draft) { mutableFloatStateOf(1f) } // 0.0..1.8
    var filterIntensity by remember(draft) { mutableFloatStateOf(draft.filterIntensity) }
    var overlayText by remember(draft) { mutableStateOf("") }
    var overlayTextColor by remember(draft) { mutableStateOf(Color.White) }
    var stickers by remember(draft) { mutableStateOf<List<MediaStickerItem>>(emptyList()) }
    var caption by remember(draft) { mutableStateOf("") }

    var activeTool by remember { mutableStateOf("filters") } // "filters" | "overlays" | "adjust" | "crop" | "text" | "stickers"
    var previewSize by remember { mutableStateOf(IntSize(1, 1)) }
    var showFriendSendDialog by remember { mutableStateOf(false) }
    var audienceDialogTarget by remember { mutableStateOf<String?>(null) } // "story" | "feed"
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val croppedSourceBitmap = remember(draft.bitmap, cropPreset) {
        val src = draft.bitmap ?: return@remember null
        PhotoFilterPipeline.cropBitmapToAspect(src, cropPreset)
    }

    val composeFilter = remember(draft.filter, filterIntensity, brightness, contrast, saturation, postFilter) {
        PhotoFilterPipeline.toComposeColorFilter(
            filter = draft.filter,
            intensity = filterIntensity,
            brightnessDelta = brightness,
            contrastScale = contrast,
            saturationScale = saturation,
            postFilter = postFilter
        )
    }

    fun stepPostFilter(delta: Int) {
        val list = PostCaptureFilterPreset.entries
        val idx = list.indexOf(postFilter).coerceAtLeast(0)
        val next = list[(idx + delta + list.size) % list.size]
        postFilter = next
        statusMessage = if (next == PostCaptureFilterPreset.NONE) {
            "Post-capture filter cleared"
        } else {
            "Post-capture filter: ${next.label}"
        }
    }

    fun exportFinalMedia(): CompressedMediaResult? {
        draft.videoBytesResult?.let { return it }
        val src = draft.bitmap ?: return null
        val baked = PhotoFilterPipeline.applyFullPipelineToBitmap(
            source = src,
            filter = draft.filter,
            intensity = filterIntensity,
            cropPreset = cropPreset,
            brightnessDelta = brightness,
            contrastScale = contrast,
            saturationScale = saturation,
            customGreetingSubtext = draft.customGreetingNote,
            editorOverlayText = overlayText,
            editorTextColor = overlayTextColor.toArgb(),
            stickers = stickers,
            postFilter = postFilter,
            postOverlay = postOverlay
        )
        return MediaCompressionHelper.encodeBitmapToBase64(
            original = baked,
            fileName = "snap_${System.currentTimeMillis()}.jpg"
        ).getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("media_preview_editor_screen")
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDiscardBack,
                modifier = Modifier.testTag("editor_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to camera")
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Preview & Edit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                val postSuffix = if (postFilter != PostCaptureFilterPreset.NONE) " + ${postFilter.label}" else ""
                Text(
                    text = "${draft.filter.iconEmoji} ${draft.filter.name}$postSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(
                onClick = {
                    postFilter = PostCaptureFilterPreset.NONE
                    postOverlay = PostCaptureOverlayPreset.NONE
                    cropPreset = CropAspectPreset.ORIGINAL
                    brightness = 0f
                    contrast = 1f
                    saturation = 1f
                    filterIntensity = draft.filterIntensity
                    overlayText = ""
                    stickers = emptyList()
                    statusMessage = "Edits reset"
                },
                modifier = Modifier.testTag("editor_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset edits")
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag("editor_main_scroll"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Media Preview Surface (Normal aspect ratio — swipe left/right changes Post-Capture Filter)
            Surface(
                shape = RoundedCornerShape(SmartRadius.xl),
                color = Color(0xFF1E1A1A),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp)
                    .testTag("editor_preview_surface")
            ) {
                if (draft.videoBytesResult != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = SunshineYellow,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = draft.videoBytesResult.fileName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Short Video Clip (${draft.videoBytesResult.sizeBytes / 1024} KB)",
                            style = MaterialTheme.typography.bodySmall,
                            color = PeachAccent
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Add a caption and choose where to share below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                } else {
                    var cumulativeSwipeX by remember { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { previewSize = it }
                            .pointerInput(activeTool, stickers.size, previewSize) {
                                if (activeTool == "stickers" && stickers.isNotEmpty()) {
                                    detectDragGestures { change, dragAmount ->
                                        if (previewSize.width > 0 && previewSize.height > 0) {
                                            change.consume()
                                            val last = stickers.last()
                                            val nextX = (last.normX + dragAmount.x / previewSize.width.toFloat()).coerceIn(0.1f, 0.9f)
                                            val nextY = (last.normY + dragAmount.y / previewSize.height.toFloat()).coerceIn(0.1f, 0.9f)
                                            stickers = stickers.dropLast(1) + last.copy(normX = nextX, normY = nextY)
                                        }
                                    }
                                } else {
                                    detectHorizontalDragGestures(
                                        onDragStart = { cumulativeSwipeX = 0f },
                                        onHorizontalDrag = { _, dragAmount -> cumulativeSwipeX += dragAmount },
                                        onDragEnd = {
                                            if (cumulativeSwipeX <= -65f) {
                                                stepPostFilter(1)
                                            } else if (cumulativeSwipeX >= 65f) {
                                                stepPostFilter(-1)
                                            }
                                            cumulativeSwipeX = 0f
                                        }
                                    )
                                }
                            }
                    ) {
                        if (croppedSourceBitmap != null) {
                            Image(
                                bitmap = croppedSourceBitmap.asImageBitmap(),
                                contentDescription = "Edited photo preview",
                                contentScale = ContentScale.Fit,
                                colorFilter = composeFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawIntoCanvas { canvas ->
                                PhotoFilterPipeline.drawEffectOverlayOnCanvas(
                                    canvas = canvas.nativeCanvas,
                                    width = size.width,
                                    height = size.height,
                                    effectKey = draft.filter.effectKey,
                                    intensity = filterIntensity,
                                    face = null,
                                    locale = Locale.getDefault(),
                                    customGreetingSubtext = draft.customGreetingNote
                                )
                                val ovKey = postOverlay.effectKey
                                if (ovKey != null && ovKey != draft.filter.effectKey) {
                                    PhotoFilterPipeline.drawEffectOverlayOnCanvas(
                                        canvas = canvas.nativeCanvas,
                                        width = size.width,
                                        height = size.height,
                                        effectKey = ovKey,
                                        intensity = 1f,
                                        face = null,
                                        locale = Locale.getDefault(),
                                        customGreetingSubtext = draft.customGreetingNote
                                    )
                                }
                                PhotoFilterPipeline.drawEditorAnnotations(
                                    canvas = canvas.nativeCanvas,
                                    width = size.width,
                                    height = size.height,
                                    overlayText = overlayText,
                                    textColor = overlayTextColor.toArgb(),
                                    stickers = stickers
                                )
                            }
                        }

                        // Subtle swipe hint badge on top-right
                        Surface(
                            color = Color.Black.copy(alpha = 0.52f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "Swipe ↔ Filter: ${postFilter.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("editor_post_filter_badge")
                            )
                        }
                    }
                }
            }

            if (statusMessage != null) {
                StatusPill(statusMessage.orEmpty(), ext.mintProgress)
            }

            // Tool selector chips for photos
            if (!draft.isVideo) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTool == "filters",
                        onClick = { activeTool = "filters" },
                        leadingIcon = { Icon(Icons.Filled.FilterVintage, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Filters") },
                        modifier = Modifier.testTag("editor_tool_filters")
                    )
                    FilterChip(
                        selected = activeTool == "overlays",
                        onClick = { activeTool = "overlays" },
                        leadingIcon = { Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Overlays") },
                        modifier = Modifier.testTag("editor_tool_overlays")
                    )
                    FilterChip(
                        selected = activeTool == "adjust",
                        onClick = { activeTool = "adjust" },
                        leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Adjust") },
                        modifier = Modifier.testTag("editor_tool_adjust")
                    )
                    FilterChip(
                        selected = activeTool == "crop",
                        onClick = { activeTool = "crop" },
                        leadingIcon = { Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Crop") },
                        modifier = Modifier.testTag("editor_tool_crop")
                    )
                    FilterChip(
                        selected = activeTool == "text",
                        onClick = { activeTool = "text" },
                        leadingIcon = { Icon(Icons.Filled.TextFields, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Text") },
                        modifier = Modifier.testTag("editor_tool_text")
                    )
                    FilterChip(
                        selected = activeTool == "stickers",
                        onClick = { activeTool = "stickers" },
                        leadingIcon = { Icon(Icons.Filled.EmojiEmotions, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Stickers") },
                        modifier = Modifier.testTag("editor_tool_stickers")
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    when (activeTool) {
                        "filters" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Post-Capture Color Filters (swipe photo left/right or tap below):",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PostCaptureFilterPreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = postFilter == preset,
                                            onClick = {
                                                postFilter = preset
                                                statusMessage = if (preset == PostCaptureFilterPreset.NONE) {
                                                    "Post-capture filter removed"
                                                } else {
                                                    "Applied ${preset.label} grading"
                                                }
                                            },
                                            label = { Text("${preset.emoji} ${preset.label}") },
                                            modifier = Modifier.testTag("post_filter_${preset.id}")
                                        )
                                    }
                                }
                            }
                        }

                        "overlays" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Post-Capture Graphic Overlays (timestamps, greetings & frames):",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PostCaptureOverlayPreset.entries.forEach { overlay ->
                                        FilterChip(
                                            selected = postOverlay == overlay,
                                            onClick = { postOverlay = overlay },
                                            label = { Text(overlay.label) },
                                            modifier = Modifier.testTag("post_overlay_${overlay.id}")
                                        )
                                    }
                                }
                            }
                        }

                        "adjust" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (draft.filter.supportsIntensity && draft.filter.matrix != null) {
                                    EditorSliderRow(
                                        label = "Live Lens Strength",
                                        valueLabel = "${(filterIntensity * 100).toInt()}%",
                                        value = filterIntensity,
                                        range = 0f..1f,
                                        onChange = { filterIntensity = it }
                                    )
                                }
                                EditorSliderRow(
                                    label = "Brightness",
                                    valueLabel = String.format(Locale.US, "%+.2f", brightness),
                                    value = brightness,
                                    range = -0.35f..0.35f,
                                    onChange = { brightness = it }
                                )
                                EditorSliderRow(
                                    label = "Contrast",
                                    valueLabel = String.format(Locale.US, "%.2fx", contrast),
                                    value = contrast,
                                    range = 0.65f..1.55f,
                                    onChange = { contrast = it }
                                )
                                EditorSliderRow(
                                    label = "Saturation",
                                    valueLabel = String.format(Locale.US, "%.2fx", saturation),
                                    value = saturation,
                                    range = 0f..1.8f,
                                    onChange = { saturation = it }
                                )
                            }
                        }

                        "crop" -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CropAspectPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = cropPreset == preset,
                                        onClick = { cropPreset = preset },
                                        label = { Text(preset.label) },
                                        modifier = Modifier.testTag("crop_preset_${preset.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        "text" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SmartTextField(
                                    value = overlayText,
                                    onValueChange = { if (it.length <= 48) overlayText = it },
                                    label = "Text overlay on photo",
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("editor_overlay_text_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    EDITOR_TEXT_COLORS.forEach { color ->
                                        val selected = overlayTextColor == color
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                                .border(
                                                    width = if (selected) 3.dp else 1.dp,
                                                    color = if (selected) CoralRed else MaterialTheme.colorScheme.outline,
                                                    shape = CircleShape
                                                )
                                                .clickable { overlayTextColor = color },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    Icons.Filled.Check,
                                                    contentDescription = "Selected text color",
                                                    tint = if (color == Color.White || color == SunshineYellow) Color.Black else Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "stickers" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Tap a sticker to place it; drag preview to move the latest sticker.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EDITOR_STICKER_PALETTE.forEachIndexed { index, emoji ->
                                        Surface(
                                            onClick = {
                                                val offset = (stickers.size % 5) * 0.08f
                                                stickers = stickers + MediaStickerItem(
                                                    id = UUID.randomUUID().toString(),
                                                    emoji = emoji,
                                                    normX = (0.36f + offset).coerceIn(0.15f, 0.85f),
                                                    normY = (0.38f + offset * 0.7f).coerceIn(0.15f, 0.85f)
                                                )
                                            },
                                            shape = CircleShape,
                                            color = SoftCreamBg,
                                            border = BorderStroke(1.dp, PeachAccent),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("editor_sticker_$index")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(emoji, fontSize = 22.sp)
                                            }
                                        }
                                    }
                                }
                                if (stickers.isNotEmpty()) {
                                    TextButton(
                                        onClick = { stickers = stickers.dropLast(1) },
                                        modifier = Modifier.testTag("editor_remove_last_sticker")
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Remove last sticker (${stickers.size})")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SmartTextField(
                value = caption,
                onValueChange = { caption = it },
                label = "Caption for Snap, Story, Feed, or Memory...",
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_caption_input")
            )

            // Explicit Sharing / Saving Actions (No Auto-Send)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SmartPrimaryButton(
                    text = "Send Snap",
                    onClick = { showFriendSendDialog = true },
                    icon = Icons.AutoMirrored.Filled.Send,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_send_snap_button")
                )
                SmartSecondaryButton(
                    text = "24h Story",
                    onClick = { audienceDialogTarget = "story" },
                    icon = Icons.Filled.AutoAwesome,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_post_story_button")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SmartSecondaryButton(
                    text = "Save Memory",
                    onClick = {
                        val media = exportFinalMedia()
                        if (media != null) {
                            onSaveMemory(
                                caption.ifBlank { "${draft.filter.name} Snap" },
                                caption,
                                "Personal",
                                media
                            )
                        } else {
                            statusMessage = "Unable to encode media within inline size limit."
                        }
                    },
                    icon = Icons.Filled.BookmarkAdd,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_save_memory_button")
                )
                SmartSecondaryButton(
                    text = "Post Feed",
                    onClick = { audienceDialogTarget = "feed" },
                    icon = Icons.Filled.DynamicFeed,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_post_feed_button")
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showFriendSendDialog) {
        AlertDialog(
            onDismissRequest = { showFriendSendDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Send Snap to Friend", fontWeight = FontWeight.Bold) },
            text = {
                if (friends.isEmpty()) {
                    Text("Add friends in the Friends tab first to send direct Snaps.")
                } else {
                    LazyColumn(modifier = Modifier.height(240.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(friends, key = { it.userId }) { friend ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    val media = exportFinalMedia()
                                    if (media != null) {
                                        onSendSnap(friend, media, caption)
                                    } else {
                                        statusMessage = "Unable to encode media."
                                    }
                                    showFriendSendDialog = false
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    UserAvatar(friend.displayName, friend.avatarData, size = 38.dp, online = friend.online)
                                    Column {
                                        Text(friend.displayName, fontWeight = FontWeight.SemiBold)
                                        Text("@${friend.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFriendSendDialog = false }) { Text("Close") } }
        )
    }

    val target = audienceDialogTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { audienceDialogTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = {
                Text(
                    if (target == "story") "Share to 24h Story" else "Publish to Feed",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = if (target == "story") {
                        listOf("friends" to "All Friends", "close_friends" to "Close Friends")
                    } else {
                        listOf("friends" to "Friends", "close_friends" to "Close Friends", "public" to "Public Explore")
                    }
                    options.forEach { (vis, label) ->
                        SmartSecondaryButton(
                            text = label,
                            onClick = {
                                val media = exportFinalMedia()
                                if (media != null) {
                                    if (target == "story") {
                                        onPostStory(caption.ifBlank { "Studio Story" }, vis, media)
                                    } else {
                                        onPostFeed(caption.ifBlank { "Shared from Camera Studio" }, vis, media)
                                    }
                                } else {
                                    statusMessage = "Unable to encode media."
                                }
                                audienceDialogTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { audienceDialogTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun EditorSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CoralRed,
                activeTrackColor = PeachAccent,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

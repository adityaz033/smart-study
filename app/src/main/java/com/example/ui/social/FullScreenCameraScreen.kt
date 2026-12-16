package com.example.ui.social

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCapture.FLASH_MODE_AUTO
import androidx.camera.core.ImageCapture.FLASH_MODE_OFF
import androidx.camera.core.ImageCapture.FLASH_MODE_ON
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.UserProfile
import com.example.data.remote.MediaCompressionHelper
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CoralRed
import com.example.ui.theme.PeachAccent
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SunshineYellow
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenCameraScreen(
    availableFilters: List<CameraFilterDefinition>,
    favoriteFilterIds: Set<String>,
    onToggleFavoriteFilter: (String) -> Unit,
    onClose: () -> Unit,
    onMediaReadyForEditor: (CapturedMediaDraft) -> Unit,
    myProfile: UserProfile? = null,
    recentFilterIds: List<String> = emptyList(),
    onRecordRecentFilter: (String) -> Unit = {},
    initialShowGrid: Boolean = false,
    initialLightweightMode: Boolean? = null,
    onSaveCameraPrefs: (showGrid: Boolean, lightweightMode: Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val capabilities = remember(context) { CameraCapabilityDetector.detect(context) }

    BackHandler(onBack = onClose)

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    var useFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember { mutableIntStateOf(FLASH_MODE_OFF) }
    var isVideoMode by remember { mutableStateOf(false) }
    var timerOption by remember { mutableStateOf(CameraTimerOption.OFF) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var showGrid by remember(initialShowGrid) { mutableStateOf(initialShowGrid) }
    var showCameraSettings by remember { mutableStateOf(false) }
    var showLensDiscovery by remember { mutableStateOf(false) }
    var lightweightMode by remember(initialLightweightMode, capabilities.isLowEndDevice) {
        mutableStateOf(initialLightweightMode ?: capabilities.isLowEndDevice)
    }

    var selectedCategory by remember { mutableStateOf(CameraFilterCategory.ALL) }
    var selectedFilter by remember(availableFilters) {
        mutableStateOf(availableFilters.firstOrNull { it.effectKey == CameraEffectKey.ORIGINAL } ?: CameraFilterLibrary.DEFAULT_FILTERS.first())
    }
    var filterIntensity by remember { mutableFloatStateOf(1f) }
    var greetingSubtext by remember { mutableStateOf("") }
    var liveClockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var detectedFace by remember { mutableStateOf<DetectedFaceNorm?>(null) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(1f) }

    var cameraUnavailable by remember { mutableStateOf(!capabilities.hasAnyCamera) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCaptureRef by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    fun activateFilter(next: CameraFilterDefinition) {
        selectedFilter = next
        statusNotice = null
        if (next.effectKey != CameraEffectKey.ORIGINAL) {
            onRecordRecentFilter(next.id)
        }
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose {
            activeRecording?.stop()
            analysisExecutor.shutdown()
        }
    }

    // Live device clock tick when Date/Time or Date-Stamp Frame lens is selected
    LaunchedEffect(selectedFilter.category, selectedFilter.effectKey) {
        if (selectedFilter.category == CameraFilterCategory.DATE_TIME ||
            selectedFilter.effectKey == CameraEffectKey.FRAME_DATE_STAMP
        ) {
            while (true) {
                liveClockMillis = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    LaunchedEffect(activeRecording) {
        if (activeRecording != null) {
            recordingSeconds = 0
            while (activeRecording != null && recordingSeconds < 8) {
                delay(1000L)
                recordingSeconds++
            }
            if (activeRecording != null && recordingSeconds >= 8) {
                activeRecording?.stop()
            }
        } else {
            recordingSeconds = 0
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
        if (!granted) {
            statusNotice = "Camera permission declined — use Gallery or Studio Snap below."
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPerm = granted
        if (!granted) {
            statusNotice = "Mic declined — video will record without audio."
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.startsWith("video/")) {
                MediaCompressionHelper.readSmallFileToBase64(context, uri, listOf("video/"))
                    .onSuccess { res ->
                        onMediaReadyForEditor(
                            CapturedMediaDraft(
                                videoBytesResult = res,
                                filter = selectedFilter,
                                filterIntensity = filterIntensity,
                                customGreetingNote = greetingSubtext
                            )
                        )
                    }
                    .onFailure { statusNotice = it.message ?: "Selected video exceeds inline limit." }
            } else {
                try {
                    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    if (bmp != null) {
                        onMediaReadyForEditor(
                            CapturedMediaDraft(
                                bitmap = bmp,
                                filter = selectedFilter,
                                filterIntensity = filterIntensity,
                                customGreetingNote = greetingSubtext
                            )
                        )
                    } else {
                        statusNotice = "Unable to decode selected photo."
                    }
                } catch (e: Exception) {
                    statusNotice = e.message ?: "Gallery load failed."
                }
            }
        }
    }

    fun executePhotoCapture() {
        val capture = imageCaptureRef
        if (hasCameraPerm && !cameraUnavailable && capture != null) {
            val outFile = File(context.cacheDir, "cam_${System.currentTimeMillis()}.jpg")
            val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
            capture.flashMode = if (useFrontCamera) FLASH_MODE_OFF else flashMode
            capture.takePicture(
                opts,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        val bmp = BitmapFactory.decodeFile(outFile.absolutePath) ?: createStudioFallbackBitmap()
                        onMediaReadyForEditor(
                            CapturedMediaDraft(
                                bitmap = bmp,
                                filter = selectedFilter,
                                filterIntensity = filterIntensity,
                                customGreetingNote = greetingSubtext
                            )
                        )
                    }

                    override fun onError(exception: ImageCaptureException) {
                        onMediaReadyForEditor(
                            CapturedMediaDraft(
                                bitmap = createStudioFallbackBitmap(),
                                filter = selectedFilter,
                                filterIntensity = filterIntensity,
                                customGreetingNote = greetingSubtext
                            )
                        )
                    }
                }
            )
        } else {
            onMediaReadyForEditor(
                CapturedMediaDraft(
                    bitmap = createStudioFallbackBitmap(),
                    filter = selectedFilter,
                    filterIntensity = filterIntensity,
                    customGreetingNote = greetingSubtext
                )
            )
        }
    }

    fun toggleVideoRecording() {
        val existing = activeRecording
        if (existing != null) {
            existing.stop()
            return
        }
        val vc = videoCaptureRef
        if (!hasCameraPerm || cameraUnavailable || vc == null) {
            statusNotice = "Live video recording requires camera hardware & permission. You can pick a clip from Gallery."
            return
        }
        val videoFile = File(context.cacheDir, "vid_${System.currentTimeMillis()}.mp4")
        val outputOpts = FileOutputOptions.Builder(videoFile).build()
        var pending = vc.output.prepareRecording(context, outputOpts)
        if (hasMicPerm) {
            pending = pending.withAudioEnabled()
        }
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            if (event is VideoRecordEvent.Finalize) {
                activeRecording = null
                if (event.hasError()) {
                    statusNotice = "Video capture stopped (code ${event.error}). Try a shorter clip or Gallery."
                } else {
                    val uri = android.net.Uri.fromFile(videoFile)
                    MediaCompressionHelper.readSmallFileToBase64(context, uri, listOf("video/"))
                        .onSuccess { res ->
                            onMediaReadyForEditor(
                                CapturedMediaDraft(
                                    videoBytesResult = res,
                                    filter = selectedFilter,
                                    filterIntensity = filterIntensity,
                                    customGreetingNote = greetingSubtext
                                )
                            )
                        }
                        .onFailure { err ->
                            statusNotice = err.message ?: "Recorded clip exceeded 280 KB inline limit."
                        }
                }
            }
        }
    }

    // Timer countdown handler
    LaunchedEffect(countdownRemaining) {
        if (countdownRemaining > 0) {
            delay(1000L)
            if (countdownRemaining == 1) {
                countdownRemaining = 0
                if (isVideoMode) toggleVideoRecording() else executePhotoCapture()
            } else {
                countdownRemaining -= 1
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(cameraRef, maxZoomRatio) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (maxZoomRatio > 1f) {
                        val next = (zoomRatio * zoom).coerceIn(1f, maxZoomRatio)
                        zoomRatio = next
                        cameraRef?.cameraControl?.setZoomRatio(next)
                    }
                }
            }
            .testTag("full_screen_camera_root")
    ) {
        // 1. FULL-SCREEN CAMERA PREVIEW (NORMAL ASPECT RATIO, NEVER CIRCULAR) OR STUDIO FALLBACK
        if (hasCameraPerm && !cameraUnavailable) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                update = { previewView ->
                    try {
                        val future = ProcessCameraProvider.getInstance(context)
                        future.addListener({
                            try {
                                val provider = future.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val imgCapture = ImageCapture.Builder()
                                    .setFlashMode(if (useFrontCamera) FLASH_MODE_OFF else flashMode)
                                    .build()
                                imageCaptureRef = imgCapture

                                val recorder = Recorder.Builder()
                                    .setQualitySelector(QualitySelector.from(Quality.LOWEST))
                                    .build()
                                val vidCapture = VideoCapture.withOutput(recorder)
                                videoCaptureRef = vidCapture

                                val selector = if (useFrontCamera) {
                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                } else {
                                    CameraSelector.DEFAULT_BACK_CAMERA
                                }

                                provider.unbindAll()
                                val needsFace = selectedFilter.requiresFaceTracking &&
                                    capabilities.supportsFaceDetection &&
                                    !lightweightMode

                                val boundCamera = if (needsFace) {
                                    var lastAnalyzeAt = 0L
                                    val analyzer = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .apply {
                                            setAnalyzer(analysisExecutor) { proxy ->
                                                val now = System.currentTimeMillis()
                                                if (now - lastAnalyzeAt >= 180L) {
                                                    lastAnalyzeAt = now
                                                    val rawBmp = runCatching { proxy.toBitmap() }.getOrNull()
                                                    if (rawBmp != null) {
                                                        val small = Bitmap.createScaledBitmap(rawBmp, 160, 120, false)
                                                        if (small !== rawBmp) rawBmp.recycle()
                                                        detectedFace = CameraCapabilityDetector.detectPrimaryFace(
                                                            bitmap = small,
                                                            mirrorHorizontally = useFrontCamera
                                                        )
                                                        small.recycle()
                                                    }
                                                }
                                                proxy.close()
                                            }
                                        }
                                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCapture, vidCapture, analyzer)
                                } else {
                                    detectedFace = null
                                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCapture, vidCapture)
                                }
                                cameraRef = boundCamera
                                maxZoomRatio = (boundCamera.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f).coerceAtLeast(1f)
                            } catch (_: Exception) {
                                cameraUnavailable = true
                            }
                        }, ContextCompat.getMainExecutor(context))
                    } catch (_: Exception) {
                        cameraUnavailable = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2B2124), Color(0xFF47252B), Color(0xFF292929))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = SunshineYellow,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = if (!hasCameraPerm) "Camera Access Ready" else "Studio Canvas Mode",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (!hasCameraPerm) {
                            "Grant camera access to use live lenses, filters, zoom, and video — or pick media from Gallery."
                        } else {
                            "No physical camera lens detected on this device. Tap Shutter to create a filtered Studio Snap or pick from Gallery."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    if (!hasCameraPerm) {
                        SmartPrimaryButton(
                            text = "Enable Camera",
                            onClick = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                            icon = Icons.Filled.CameraAlt,
                            modifier = Modifier.testTag("camera_permission_button")
                        )
                    }
                }
            }
        }

        // 2. LIVE LENS COLOR TINT + OVERLAY CANVAS + OPTIONAL 3x3 GRID
        val tintOverlayColor = remember(selectedFilter.effectKey, filterIntensity) {
            livePreviewTintForEffect(selectedFilter.effectKey, filterIntensity)
        }
        if (tintOverlayColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tintOverlayColor)
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (showGrid) {
                val lineColor = Color.White.copy(alpha = 0.28f)
                drawLine(lineColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), strokeWidth = 1.5f)
                drawLine(lineColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), strokeWidth = 1.5f)
                drawLine(lineColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), strokeWidth = 1.5f)
                drawLine(lineColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), strokeWidth = 1.5f)
            }
            if (selectedFilter.effectKey != CameraEffectKey.ORIGINAL) {
                drawIntoCanvas { canvas ->
                    PhotoFilterPipeline.drawEffectOverlayOnCanvas(
                        canvas = canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        effectKey = selectedFilter.effectKey,
                        intensity = filterIntensity,
                        face = detectedFace,
                        nowMillis = liveClockMillis,
                        locale = Locale.getDefault(),
                        customGreetingSubtext = greetingSubtext,
                        isLowEndDevice = lightweightMode
                    )
                }
            }
        }

        // 3. TOP SAFE-AREA CONTROLS: Avatar + Close, Search Lenses, Flash, Flip, Settings
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .testTag("camera_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close camera", tint = Color.White)
                    }
                    if (myProfile != null) {
                        UserAvatar(
                            displayName = myProfile.displayName.ifBlank { "S" },
                            avatarBase64 = myProfile.avatarData,
                            size = 36.dp,
                            online = true
                        )
                    }
                    IconButton(
                        onClick = { showLensDiscovery = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .testTag("camera_search_lenses_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search & discover lenses", tint = Color.White)
                    }
                }

                // Active lens badge / recording indicator
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.54f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = if (activeRecording != null) {
                            "● REC 00:0$recordingSeconds"
                        } else {
                            "${selectedFilter.iconEmoji} ${selectedFilter.name}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (activeRecording != null) CoralRed else Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            if (useFrontCamera || !capabilities.hasFlashUnit) {
                                statusNotice = if (useFrontCamera) "Flash applies to rear camera." else "No flash hardware on this device."
                            } else {
                                flashMode = when (flashMode) {
                                    FLASH_MODE_OFF -> FLASH_MODE_ON
                                    FLASH_MODE_ON -> FLASH_MODE_AUTO
                                    else -> FLASH_MODE_OFF
                                }
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .testTag("camera_flash_button")
                    ) {
                        Icon(
                            imageVector = when (flashMode) {
                                FLASH_MODE_ON -> Icons.Filled.FlashOn
                                FLASH_MODE_AUTO -> Icons.Filled.FlashAuto
                                else -> Icons.Filled.FlashOff
                            },
                            contentDescription = "Toggle flash",
                            tint = if (flashMode == FLASH_MODE_OFF) Color.White else SunshineYellow
                        )
                    }

                    IconButton(
                        onClick = {
                            useFrontCamera = !useFrontCamera
                            detectedFace = null
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .testTag("camera_flip_button")
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch front or back camera", tint = Color.White)
                    }

                    IconButton(
                        onClick = { showCameraSettings = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .testTag("camera_settings_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = "Camera settings", tint = Color.White)
                    }
                }
            }

            // Honest status notice for AR tracking fallback / hardware capabilities / recording notices
            val activeNotice = statusNotice ?: when {
                selectedFilter.requiresFaceTracking && lightweightMode ->
                    "Lightweight mode: centered overlay active"
                selectedFilter.requiresFaceTracking && detectedFace == null && hasCameraPerm && !cameraUnavailable ->
                    "Looking for face — centered overlay fallback active"
                else -> null
            }
            if (activeNotice != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = activeNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = SunshineYellow,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // 4. TIMER COUNTDOWN OVERLAY
        if (countdownRemaining > 0) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = CoralRed.copy(alpha = 0.88f),
                    modifier = Modifier.size(110.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = countdownRemaining.toString(),
                            fontSize = 48.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // 5. BOTTOM SAFE-AREA: ZOOM SLIDER + SNAPCHAT-STYLE CIRCULAR LENS CAROUSEL + SHUTTER / GALLERY / TIMER
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 10.dp, top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (maxZoomRatio > 1.05f && hasCameraPerm && !cameraUnavailable) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1fx", zoomRatio),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = zoomRatio,
                        onValueChange = { next ->
                            zoomRatio = next
                            cameraRef?.cameraControl?.setZoomRatio(next)
                        },
                        valueRange = 1f..maxZoomRatio,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = PeachAccent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("camera_zoom_slider")
                    )
                }
            }

            CameraFilterCarousel(
                filters = availableFilters,
                selectedCategory = selectedCategory,
                selectedFilter = selectedFilter,
                favoriteFilterIds = favoriteFilterIds,
                recentFilterIds = recentFilterIds,
                filterIntensity = filterIntensity,
                onSelectCategory = { selectedCategory = it },
                onSelectFilter = { activateFilter(it) },
                onToggleFavorite = onToggleFavoriteFilter,
                onIntensityChange = { filterIntensity = it },
                onResetToOriginal = {
                    val original = availableFilters.firstOrNull { it.effectKey == CameraEffectKey.ORIGINAL }
                        ?: CameraFilterLibrary.DEFAULT_FILTERS.first()
                    selectedFilter = original
                    statusNotice = null
                },
                onOpenLensSearch = { showLensDiscovery = true }
            )

            // Photo / Video mode switch row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !isVideoMode,
                    onClick = { isVideoMode = false },
                    label = { Text("Photo") },
                    modifier = Modifier.testTag("camera_mode_photo")
                )
                Spacer(Modifier.width(10.dp))
                FilterChip(
                    selected = isVideoMode,
                    onClick = {
                        isVideoMode = true
                        if (!hasMicPerm) {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    label = { Text("Video") },
                    modifier = Modifier.testTag("camera_mode_video")
                )
            }

            // Capture Row: Gallery | Center Shutter (Tap Photo / Hold or Video Toggle) | Timer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .testTag("camera_gallery_picker_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = "Pick from Gallery", tint = Color.White)
                }

                // Shutter Button: Tap takes photo (or toggles video in Video mode); Long-press starts video recording
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .border(4.dp, if (activeRecording != null) CoralRed else Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(if (isVideoMode || activeRecording != null) CoralRed else SunshineYellow)
                        .combinedClickable(
                            onClick = {
                                if (activeRecording != null) {
                                    toggleVideoRecording()
                                } else if (timerOption != CameraTimerOption.OFF) {
                                    countdownRemaining = timerOption.seconds
                                } else if (isVideoMode) {
                                    toggleVideoRecording()
                                } else {
                                    executePhotoCapture()
                                }
                            },
                            onLongClick = {
                                if (!isVideoMode) {
                                    isVideoMode = true
                                    if (!hasMicPerm) {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                                toggleVideoRecording()
                            }
                        )
                        .testTag("camera_shutter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            activeRecording != null -> Icons.Filled.Stop
                            isVideoMode -> Icons.Filled.Videocam
                            else -> Icons.Filled.CameraAlt
                        },
                        contentDescription = if (isVideoMode) "Record video (hold or tap)" else "Take photo (hold for video)",
                        tint = if (isVideoMode || activeRecording != null) Color.White else Color(0xFF292929),
                        modifier = Modifier.size(30.dp)
                    )
                }

                IconButton(
                    onClick = {
                        timerOption = when (timerOption) {
                            CameraTimerOption.OFF -> CameraTimerOption.THREE_SEC
                            CameraTimerOption.THREE_SEC -> CameraTimerOption.TEN_SEC
                            CameraTimerOption.TEN_SEC -> CameraTimerOption.OFF
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .testTag("camera_timer_button")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.Timer,
                            contentDescription = "Capture timer ${timerOption.label}",
                            tint = if (timerOption == CameraTimerOption.OFF) Color.White else SunshineYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = timerOption.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (timerOption == CameraTimerOption.OFF) Color.White else SunshineYellow
                        )
                    }
                }
            }
        }
    }

    // Lens Search & Discovery Modal
    if (showLensDiscovery) {
        var query by remember { mutableStateOf("") }
        var modalCat by remember { mutableStateOf(CameraFilterCategory.ALL) }
        val modalItems = remember(availableFilters, query, modalCat, favoriteFilterIds, recentFilterIds) {
            val catFiltered = CameraFilterLibrary.filterForCategory(
                filters = availableFilters,
                category = modalCat,
                favoriteIds = favoriteFilterIds,
                recentIds = recentFilterIds
            )
            CameraFilterLibrary.searchFilters(catFiltered, query)
        }
        AlertDialog(
            onDismissRequest = { showLensDiscovery = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Discover Camera Lenses", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmartTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = "Search lenses (e.g. Golden, Cat, Time, Mood)...",
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lens_search_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CameraFilterCategory.entries, key = { it.id }) { cat ->
                            FilterChip(
                                selected = modalCat == cat,
                                onClick = { modalCat = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(modalItems, key = { it.id }) { lens ->
                            val isFav = lens.id in favoriteFilterIds
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lens_search_item_${lens.id}"),
                                onClick = {
                                    activateFilter(lens)
                                    selectedCategory = CameraFilterCategory.ALL
                                    showLensDiscovery = false
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Color(lens.accentHex).copy(alpha = 0.24f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lens.iconEmoji, fontSize = 18.sp)
                                        }
                                        Column {
                                            Text(lens.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                lens.category.label + if (lens.requiresFaceTracking) " • Face AR" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onToggleFavoriteFilter(lens.id) }) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "Favorite ${lens.name}",
                                            tint = if (isFav) CoralRed else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLensDiscovery = false }) { Text("Close") }
            }
        )
    }

    if (showCameraSettings) {
        AlertDialog(
            onDismissRequest = { showCameraSettings = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Camera Studio Settings", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.GridOn, contentDescription = null)
                            Text("3x3 Composition Grid")
                        }
                        Switch(
                            checked = showGrid,
                            onCheckedChange = {
                                showGrid = it
                                onSaveCameraPrefs(it, lightweightMode)
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Lightweight Mode", fontWeight = FontWeight.Medium)
                            Text(
                                "Disables real-time face detector & film grain on low-RAM devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = lightweightMode,
                            onCheckedChange = {
                                lightweightMode = it
                                onSaveCameraPrefs(showGrid, it)
                            }
                        )
                    }
                    SmartTextField(
                        value = greetingSubtext,
                        onValueChange = { if (it.length <= 32) greetingSubtext = it },
                        label = "Greeting Lens Subtitle (Optional)",
                        placeholder = "e.g. Exam Prep Day!",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill("${availableFilters.size} Live Lenses Available", CoralRed)
                            Text(
                                text = "Device Capability: ${capabilities.arSupportNote} Flash=${capabilities.hasFlashUnit}, API=${capabilities.apiLevel}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCameraSettings = false }) { Text("Done") }
            }
        )
    }
}

private fun livePreviewTintForEffect(effectKey: CameraEffectKey, intensity: Float): Color {
    val alpha = (0.15f * intensity.coerceIn(0f, 1f))
    return when (effectKey) {
        CameraEffectKey.WARM,
        CameraEffectKey.WARM_SKIN,
        CameraEffectKey.GOLDEN_HOUR,
        CameraEffectKey.SEASONAL_AUTUMN,
        CameraEffectKey.AR_STUDY_CROWN,
        CameraEffectKey.GREET_GOOD_MORNING,
        CameraEffectKey.GREET_BIRTHDAY -> Color(0xFFFF9B50).copy(alpha = alpha)
        CameraEffectKey.COOL,
        CameraEffectKey.AR_HOLO_FRAME,
        CameraEffectKey.AR_WORLD_CUBE,
        CameraEffectKey.GREET_GOOD_NIGHT -> Color(0xFF4ECDC4).copy(alpha = alpha)
        CameraEffectKey.CINEMATIC -> Color(0xFF1D4E5F).copy(alpha = alpha * 1.15f)
        CameraEffectKey.DARK_AESTHETIC,
        CameraEffectKey.DT_DARK_TIMESTAMP -> Color(0xFF1A1625).copy(alpha = alpha * 1.45f)
        CameraEffectKey.MONOCHROME -> Color(0xFF5A5A60).copy(alpha = alpha * 1.1f)
        CameraEffectKey.VINTAGE,
        CameraEffectKey.FRAME_VINTAGE,
        CameraEffectKey.FRAME_RETRO -> Color(0xFFD99A4E).copy(alpha = alpha)
        CameraEffectKey.SOFT_GLOW,
        CameraEffectKey.DREAMY_HAZE,
        CameraEffectKey.PASTEL_DREAM,
        CameraEffectKey.SEASONAL_SPRING,
        CameraEffectKey.AR_WORLD_SPARKS,
        CameraEffectKey.AR_BEAUTY_SMOOTH,
        CameraEffectKey.AR_MAKEUP_ROSY -> Color(0xFFFFC1CC).copy(alpha = alpha)
        else -> Color.Transparent
    }
}

private fun createStudioFallbackBitmap(): Bitmap {
    val bmp = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 720f, 960f,
            intArrayOf(
                android.graphics.Color.parseColor("#FF5C62"),
                android.graphics.Color.parseColor("#FFB58A"),
                android.graphics.Color.parseColor("#FFD95A")
            ),
            null,
            Shader.TileMode.CLAMP
        )
    }
    c.drawRect(0f, 0f, 720f, 960f, p)
    return bmp
}

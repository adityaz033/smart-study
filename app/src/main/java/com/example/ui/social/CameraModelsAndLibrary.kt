package com.example.ui.social

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.FaceDetector
import android.os.Build
import com.example.data.model.CameraFilterConfig
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CameraFilterCategory(val id: String, val label: String) {
    ALL("all", "For You"),
    TRENDING("trending", "Trending"),
    RECENT("recent", "Recent"),
    FAVORITES("favorites", "Favorites"),
    AESTHETIC("aesthetic", "Aesthetic"),
    BEAUTY("beauty", "Beauty"),
    PORTRAIT("portrait", "Portrait"),
    FACE_AR("face_ar", "Funny & AR"),
    CREATIVE("creative", "Creative"),
    CINEMATIC("cinematic", "Cinematic"),
    VINTAGE("vintage", "Vintage"),
    DATE_TIME("date_time", "Date & Time"),
    GREETING("greeting", "Holidays"),
    SEASONAL("seasonal", "Seasonal"),
    FRAME("frame", "Frames"),
    PROFESSIONAL("professional", "Pro");

    companion object {
        fun fromId(raw: String): CameraFilterCategory =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: PROFESSIONAL
    }
}

enum class CameraEffectKey {
    ORIGINAL,
    NATURAL,
    WARM,
    COOL,
    CINEMATIC,
    VINTAGE,
    PORTRAIT,
    SOFT_GLOW,
    FILM_GRAIN,
    DARK_AESTHETIC,
    GOLDEN_HOUR,
    PASTEL_DREAM,
    DREAMY_HAZE,
    MONOCHROME,
    WARM_SKIN,

    // Face & AR / World
    AR_CAT_WHISKERS,
    AR_BUNNY_EARS,
    AR_PIXEL_SHADES,
    AR_GOOFY_BLUSH,
    AR_BEAUTY_SMOOTH,
    AR_MAKEUP_ROSY,
    AR_GLOW_HALO,
    AR_HOLO_FRAME,
    AR_STUDY_CROWN,
    AR_WORLD_CUBE,
    AR_WORLD_SPARKS,

    // Date & Time (live device clock + locale)
    DT_LIVE_TIME,
    DT_CURRENT_DATE,
    DT_DAY_MONTH,
    DT_WEEKDAY,
    DT_YEAR_STAMP,
    DT_TIMESTAMP_CARD,
    DT_DARK_TIMESTAMP,
    DT_MINIMAL_TIMESTAMP,

    // Greetings & Seasonal
    GREET_GOOD_MORNING,
    GREET_GOOD_NIGHT,
    GREET_HELLO,
    GREET_BIRTHDAY,
    GREET_WEEKEND,
    GREET_CELEBRATION,
    SEASONAL_SPRING,
    SEASONAL_AUTUMN,

    // Frames
    FRAME_MINIMAL,
    FRAME_RETRO,
    FRAME_VINTAGE,
    FRAME_DATE_STAMP,
    FRAME_PASTEL
}

/**
 * Post-capture visual color grading presets applied in [MediaPreviewEditorScreen]
 * independently from the live camera lens captured in [CapturedMediaDraft.filter].
 */
enum class PostCaptureFilterPreset(
    val id: String,
    val label: String,
    val emoji: String,
    val matrix: FloatArray?
) {
    NONE("post_none", "None", "⭕", null),
    WARM_GLOW(
        "post_warm", "Warmth", "☀️",
        floatArrayOf(
            1.14f, 0.04f, 0f, 0f, 10f,
            0.02f, 1.05f, 0f, 0f, 4f,
            0f, 0f, 0.90f, 0f, -5f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    COOL_BREEZE(
        "post_cool", "Cool", "❄️",
        floatArrayOf(
            0.91f, 0f, 0.04f, 0f, -4f,
            0.03f, 1.07f, 0.05f, 0f, 5f,
            0.05f, 0.05f, 1.16f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    DARK_AESTHETIC(
        "post_dark", "Moody", "🌑",
        floatArrayOf(
            1.18f, 0f, 0.02f, 0f, -24f,
            0f, 1.15f, 0.03f, 0f, -24f,
            0.03f, 0.03f, 1.22f, 0f, -18f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    VIVID_POP(
        "post_vivid", "Vivid", "🌈",
        floatArrayOf(
            1.24f, -0.06f, -0.04f, 0f, 4f,
            -0.04f, 1.24f, -0.04f, 0f, 4f,
            -0.04f, -0.04f, 1.26f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    GOLDEN_FILM(
        "post_golden", "Golden", "🌇",
        floatArrayOf(
            1.20f, 0.08f, 0f, 0f, 14f,
            0.04f, 1.08f, 0f, 0f, 6f,
            0f, 0f, 0.84f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    MONO_CLASSIC(
        "post_mono", "Noir", "🎞️",
        floatArrayOf(
            0.33f, 0.59f, 0.11f, 0f, -8f,
            0.33f, 0.59f, 0.11f, 0f, -8f,
            0.33f, 0.59f, 0.11f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    SOFT_PASTEL(
        "post_pastel", "Pastel", "🌸",
        floatArrayOf(
            1.08f, 0.04f, 0.04f, 0f, 16f,
            0.03f, 1.06f, 0.04f, 0f, 14f,
            0.04f, 0.04f, 1.10f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

/**
 * Post-capture layered graphic overlays (timestamps, dates, greetings, frames)
 * applied independently on captured photos in [MediaPreviewEditorScreen].
 */
enum class PostCaptureOverlayPreset(
    val id: String,
    val label: String,
    val effectKey: CameraEffectKey?
) {
    NONE("ov_none", "No Overlay", null),
    MINIMAL_TIMESTAMP("ov_min_time", "Minimal Clock", CameraEffectKey.DT_MINIMAL_TIMESTAMP),
    DARK_TIMESTAMP("ov_dark_time", "Dark Stamp", CameraEffectKey.DT_DARK_TIMESTAMP),
    DATE_BADGE("ov_date", "Date Stamp", CameraEffectKey.DT_TIMESTAMP_CARD),
    GOOD_MORNING("ov_morning", "Good Morning", CameraEffectKey.GREET_GOOD_MORNING),
    STUDY_WIN("ov_win", "Study Win", CameraEffectKey.GREET_CELEBRATION),
    CLEAN_FRAME("ov_clean_frame", "Clean Border", CameraEffectKey.FRAME_MINIMAL),
    RETRO_FRAME("ov_retro_frame", "Retro Frame", CameraEffectKey.FRAME_RETRO),
    PASTEL_FRAME("ov_pastel_frame", "Pastel Frame", CameraEffectKey.FRAME_PASTEL)
}

data class CameraFilterDefinition(
    val id: String,
    val effectKey: CameraEffectKey,
    val name: String,
    val category: CameraFilterCategory,
    val iconEmoji: String,
    val matrix: FloatArray? = null,
    val requiresFaceTracking: Boolean = false,
    val supportsIntensity: Boolean = true,
    val enabled: Boolean = true,
    val featured: Boolean = false,
    val version: Long = 1L,
    val minApiLevel: Int = 24,
    val compatibilityNote: String = "",
    val tags: Set<CameraFilterCategory> = setOf(category),
    val accentHex: Long = 0xFFFF5C62
) {
    fun matchesCategory(target: CameraFilterCategory): Boolean =
        target == CameraFilterCategory.ALL || category == target || target in tags

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CameraFilterDefinition) return false
        return id == other.id &&
            effectKey == other.effectKey &&
            name == other.name &&
            category == other.category &&
            enabled == other.enabled &&
            featured == other.featured &&
            version == other.version
    }

    override fun hashCode(): Int = id.hashCode() * 31 + version.hashCode()
}

data class DetectedFaceNorm(
    val centerX: Float,
    val centerY: Float,
    val eyeDistance: Float,
    val confidence: Float
)

data class DeviceCameraCapabilities(
    val hasAnyCamera: Boolean,
    val hasFlashUnit: Boolean,
    val supportsFaceDetection: Boolean,
    val isLowEndDevice: Boolean,
    val apiLevel: Int,
    val arSupportNote: String
)

enum class CameraTimerOption(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    THREE_SEC(3, "3s"),
    TEN_SEC(10, "10s")
}

enum class CropAspectPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    SQUARE_1_1("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    STORY_9_16("9:16", 9f / 16f)
}

object CameraCapabilityDetector {
    fun detect(context: Context): DeviceCameraCapabilities {
        val pm = context.packageManager
        val hasCamera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val hasFlash = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val maxHeapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
        val lowEnd = isLowRam || maxHeapMb in 1L..192L
        val supportsFace = hasCamera && !lowEnd
        val note = when {
            !hasCamera -> "No physical camera hardware detected — Studio & Gallery modes active."
            lowEnd -> "Low-RAM optimization active — lightweight 2D lenses enabled."
            else -> "Live Android face landmark tracking enabled for Face & AR lenses."
        }
        return DeviceCameraCapabilities(
            hasAnyCamera = hasCamera,
            hasFlashUnit = hasFlash,
            supportsFaceDetection = supportsFace,
            isLowEndDevice = lowEnd,
            apiLevel = Build.VERSION.SDK_INT,
            arSupportNote = note
        )
    }

    /**
     * Lightweight real face detector using Android framework [FaceDetector] on a downscaled RGB_565 frame.
     * Returns normalized coordinates in [0f..1f] relative to the frame.
     */
    fun detectPrimaryFace(bitmap: Bitmap, mirrorHorizontally: Boolean = false): DetectedFaceNorm? {
        if (bitmap.width < 16 || bitmap.height < 16) return null
        val evenWidth = if (bitmap.width % 2 == 0) bitmap.width else bitmap.width - 1
        if (evenWidth < 16) return null
        val rgb565 = if (bitmap.config == Bitmap.Config.RGB_565 && bitmap.width == evenWidth) {
            bitmap
        } else {
            val scaled = Bitmap.createScaledBitmap(bitmap, evenWidth, bitmap.height, false)
            val converted = scaled.copy(Bitmap.Config.RGB_565, false)
            if (scaled !== bitmap) scaled.recycle()
            converted
        } ?: return null

        return try {
            val detector = FaceDetector(rgb565.width, rgb565.height, 1)
            val faces = arrayOfNulls<FaceDetector.Face>(1)
            val count = detector.findFaces(rgb565, faces)
            val face = if (count > 0) faces[0] else null
            if (face == null || face.confidence() < 0.25f) {
                null
            } else {
                val mid = android.graphics.PointF()
                face.getMidPoint(mid)
                val rawNormX = (mid.x / rgb565.width.toFloat()).coerceIn(0.1f, 0.9f)
                val normX = if (mirrorHorizontally) (1f - rawNormX) else rawNormX
                val normY = (mid.y / rgb565.height.toFloat()).coerceIn(0.1f, 0.9f)
                val eyeDistNorm = (face.eyesDistance() / rgb565.width.toFloat()).coerceIn(0.06f, 0.5f)
                DetectedFaceNorm(
                    centerX = normX,
                    centerY = normY,
                    eyeDistance = eyeDistNorm,
                    confidence = face.confidence()
                )
            }
        } catch (_: Exception) {
            null
        } finally {
            if (rgb565 !== bitmap && !rgb565.isRecycled) {
                rgb565.recycle()
            }
        }
    }
}

object LiveFilterClockFormatter {
    fun formatDateTimeText(
        effectKey: CameraEffectKey,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault()
    ): String {
        val date = Date(nowMillis)
        return when (effectKey) {
            CameraEffectKey.DT_LIVE_TIME ->
                SimpleDateFormat("hh:mm a", locale).format(date)
            CameraEffectKey.DT_CURRENT_DATE ->
                DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(date)
            CameraEffectKey.DT_DAY_MONTH ->
                SimpleDateFormat("dd MMM", locale).format(date)
            CameraEffectKey.DT_WEEKDAY ->
                SimpleDateFormat("EEEE", locale).format(date)
            CameraEffectKey.DT_YEAR_STAMP ->
                SimpleDateFormat("yyyy", locale).format(date)
            CameraEffectKey.DT_TIMESTAMP_CARD,
            CameraEffectKey.DT_DARK_TIMESTAMP -> {
                val dayMonth = SimpleDateFormat("EEE, dd MMM", locale).format(date)
                val time = SimpleDateFormat("hh:mm a", locale).format(date)
                "$dayMonth • $time"
            }
            CameraEffectKey.DT_MINIMAL_TIMESTAMP ->
                SimpleDateFormat("HH:mm • dd.MM.yy", locale).format(date)
            CameraEffectKey.FRAME_DATE_STAMP ->
                SimpleDateFormat("dd MMM yy", locale).format(date)
            else -> ""
        }
    }

    fun greetingHeadline(effectKey: CameraEffectKey): String = when (effectKey) {
        CameraEffectKey.GREET_GOOD_MORNING -> "Good Morning ☀️"
        CameraEffectKey.GREET_GOOD_NIGHT -> "Good Night 🌙"
        CameraEffectKey.GREET_HELLO -> "Hello! 👋"
        CameraEffectKey.GREET_BIRTHDAY -> "Happy Birthday! 🎂"
        CameraEffectKey.GREET_WEEKEND -> "Weekend Vibes ✨"
        CameraEffectKey.GREET_CELEBRATION -> "Focus & Celebrate! 🎓"
        CameraEffectKey.SEASONAL_SPRING -> "Spring Bloom 🌸"
        CameraEffectKey.SEASONAL_AUTUMN -> "Autumn Gold 🍂"
        else -> ""
    }
}

object CameraFilterLibrary {

    private val MATRIX_NATURAL = floatArrayOf(
        1.05f, 0.02f, 0f, 0f, 4f,
        0f, 1.06f, 0.02f, 0f, 4f,
        0f, 0.02f, 1.03f, 0f, 2f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_WARM = floatArrayOf(
        1.18f, 0.06f, 0f, 0f, 14f,
        0.02f, 1.07f, 0f, 0f, 6f,
        0f, 0f, 0.88f, 0f, -6f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_COOL = floatArrayOf(
        0.90f, 0f, 0.05f, 0f, -4f,
        0.04f, 1.08f, 0.06f, 0f, 6f,
        0.06f, 0.06f, 1.18f, 0f, 12f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_CINEMATIC = floatArrayOf(
        1.22f, 0.04f, -0.04f, 0f, -10f,
        0.02f, 1.10f, 0.04f, 0f, -6f,
        -0.02f, 0.08f, 1.16f, 0f, -4f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_VINTAGE = floatArrayOf(
        0.94f, 0.14f, 0.05f, 0f, 10f,
        0.08f, 0.88f, 0.06f, 0f, 8f,
        0.04f, 0.08f, 0.72f, 0f, 4f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_PORTRAIT = floatArrayOf(
        1.09f, 0.04f, 0.02f, 0f, 10f,
        0.02f, 1.06f, 0.02f, 0f, 8f,
        0.02f, 0.02f, 1.02f, 0f, 6f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_SOFT_GLOW = floatArrayOf(
        1.10f, 0.05f, 0.04f, 0f, 14f,
        0.04f, 1.08f, 0.04f, 0f, 12f,
        0.04f, 0.04f, 1.09f, 0f, 12f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_FILM_GRAIN = floatArrayOf(
        1.15f, 0.02f, 0f, 0f, -8f,
        0.02f, 1.12f, 0.02f, 0f, -8f,
        0f, 0.02f, 1.08f, 0f, -6f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_BEAUTY_SMOOTH = floatArrayOf(
        1.08f, 0.04f, 0.02f, 0f, 14f,
        0.02f, 1.06f, 0.02f, 0f, 12f,
        0.02f, 0.02f, 1.04f, 0f, 10f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_ROSY_MAKEUP = floatArrayOf(
        1.16f, 0.04f, 0.03f, 0f, 12f,
        0f, 1.00f, 0.02f, 0f, 4f,
        0.04f, 0.02f, 1.06f, 0f, 6f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_DARK_AESTHETIC = floatArrayOf(
        1.16f, 0.02f, 0.04f, 0f, -26f,
        0f, 1.14f, 0.04f, 0f, -26f,
        0.04f, 0.04f, 1.22f, 0f, -20f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_GOLDEN_HOUR = floatArrayOf(
        1.24f, 0.08f, 0f, 0f, 16f,
        0.04f, 1.10f, 0f, 0f, 8f,
        0f, 0f, 0.84f, 0f, -8f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_PASTEL_DREAM = floatArrayOf(
        1.06f, 0.05f, 0.04f, 0f, 18f,
        0.04f, 1.04f, 0.05f, 0f, 15f,
        0.05f, 0.05f, 1.10f, 0f, 20f,
        0f, 0f, 0f, 1f, 0f
    )
    private val MATRIX_MONOCHROME = floatArrayOf(
        0.33f, 0.59f, 0.11f, 0f, -4f,
        0.33f, 0.59f, 0.11f, 0f, -4f,
        0.33f, 0.59f, 0.11f, 0f, -4f,
        0f, 0f, 0f, 1f, 0f
    )

    val DEFAULT_FILTERS: List<CameraFilterDefinition> = listOf(
        // Always start with Original
        CameraFilterDefinition(
            id = "pro_original",
            effectKey = CameraEffectKey.ORIGINAL,
            name = "Original",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "⭕",
            matrix = null,
            supportsIntensity = false,
            tags = setOf(CameraFilterCategory.PROFESSIONAL),
            accentHex = 0xFFFFFFFF
        ),

        // Aesthetic & Mood Lenses
        CameraFilterDefinition(
            id = "aes_dark_mood",
            effectKey = CameraEffectKey.DARK_AESTHETIC,
            name = "Dark Mood",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "🖤",
            matrix = MATRIX_DARK_AESTHETIC,
            featured = true,
            tags = setOf(CameraFilterCategory.AESTHETIC, CameraFilterCategory.TRENDING, CameraFilterCategory.CINEMATIC),
            accentHex = 0xFF3E3A47
        ),
        CameraFilterDefinition(
            id = "aes_golden_hour",
            effectKey = CameraEffectKey.GOLDEN_HOUR,
            name = "Golden Hour",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "🌇",
            matrix = MATRIX_GOLDEN_HOUR,
            featured = true,
            tags = setOf(CameraFilterCategory.AESTHETIC, CameraFilterCategory.TRENDING, CameraFilterCategory.PORTRAIT),
            accentHex = 0xFFFF9B50
        ),
        CameraFilterDefinition(
            id = "aes_pastel_dream",
            effectKey = CameraEffectKey.PASTEL_DREAM,
            name = "Pastel",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "🌷",
            matrix = MATRIX_PASTEL_DREAM,
            featured = true,
            tags = setOf(CameraFilterCategory.AESTHETIC, CameraFilterCategory.CREATIVE, CameraFilterCategory.BEAUTY),
            accentHex = 0xFFFFB5C8
        ),
        CameraFilterDefinition(
            id = "aes_dreamy_haze",
            effectKey = CameraEffectKey.DREAMY_HAZE,
            name = "Dreamy",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "☁️",
            matrix = MATRIX_SOFT_GLOW,
            tags = setOf(CameraFilterCategory.AESTHETIC, CameraFilterCategory.PORTRAIT),
            accentHex = 0xFFFFE0E8
        ),
        CameraFilterDefinition(
            id = "aes_monochrome",
            effectKey = CameraEffectKey.MONOCHROME,
            name = "Mono B&W",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "🎞️",
            matrix = MATRIX_MONOCHROME,
            tags = setOf(CameraFilterCategory.AESTHETIC, CameraFilterCategory.CINEMATIC, CameraFilterCategory.VINTAGE, CameraFilterCategory.PROFESSIONAL),
            accentHex = 0xFF6B6B73
        ),

        // Professional / Cinematic / Vintage / Portrait
        CameraFilterDefinition(
            id = "pro_natural",
            effectKey = CameraEffectKey.NATURAL,
            name = "Natural Light",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "🌿",
            matrix = MATRIX_NATURAL,
            featured = true,
            tags = setOf(CameraFilterCategory.PROFESSIONAL, CameraFilterCategory.AESTHETIC, CameraFilterCategory.PORTRAIT),
            accentHex = 0xFF4ECDC4
        ),
        CameraFilterDefinition(
            id = "pro_warm",
            effectKey = CameraEffectKey.WARM,
            name = "Warm Film",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "☀️",
            matrix = MATRIX_WARM,
            featured = true,
            tags = setOf(CameraFilterCategory.PROFESSIONAL, CameraFilterCategory.AESTHETIC, CameraFilterCategory.VINTAGE),
            accentHex = 0xFFFFB58A
        ),
        CameraFilterDefinition(
            id = "pro_cool",
            effectKey = CameraEffectKey.COOL,
            name = "Cool Pro",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "❄️",
            matrix = MATRIX_COOL,
            tags = setOf(CameraFilterCategory.PROFESSIONAL, CameraFilterCategory.CINEMATIC),
            accentHex = 0xFF56CCF2
        ),
        CameraFilterDefinition(
            id = "pro_cinematic",
            effectKey = CameraEffectKey.CINEMATIC,
            name = "Cinematic",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "🎬",
            matrix = MATRIX_CINEMATIC,
            featured = true,
            tags = setOf(CameraFilterCategory.PROFESSIONAL, CameraFilterCategory.CINEMATIC, CameraFilterCategory.TRENDING),
            accentHex = 0xFF2D6A7B
        ),
        CameraFilterDefinition(
            id = "pro_vintage",
            effectKey = CameraEffectKey.VINTAGE,
            name = "Vintage",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "🕰️",
            matrix = MATRIX_VINTAGE,
            tags = setOf(CameraFilterCategory.PROFESSIONAL, CameraFilterCategory.VINTAGE),
            accentHex = 0xFFD99A4E
        ),
        CameraFilterDefinition(
            id = "pro_portrait",
            effectKey = CameraEffectKey.PORTRAIT,
            name = "Clean Portrait",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "👤",
            matrix = MATRIX_PORTRAIT,
            tags = setOf(CameraFilterCategory.PROFESSIONAL, CameraFilterCategory.PORTRAIT, CameraFilterCategory.BEAUTY),
            accentHex = 0xFFFFC1A6
        ),
        CameraFilterDefinition(
            id = "pro_soft_glow",
            effectKey = CameraEffectKey.SOFT_GLOW,
            name = "Soft Glow",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "✨",
            matrix = MATRIX_SOFT_GLOW,
            tags = setOf(CameraFilterCategory.PROFESSIONAL, CameraFilterCategory.BEAUTY, CameraFilterCategory.AESTHETIC),
            accentHex = 0xFFFFD95A
        ),
        CameraFilterDefinition(
            id = "pro_film_grain",
            effectKey = CameraEffectKey.FILM_GRAIN,
            name = "35mm Grain",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "📽️",
            matrix = MATRIX_FILM_GRAIN,
            tags = setOf(CameraFilterCategory.PROFESSIONAL, CameraFilterCategory.VINTAGE, CameraFilterCategory.CINEMATIC),
            accentHex = 0xFF9C7A54
        ),
        CameraFilterDefinition(
            id = "aes_warm_skin",
            effectKey = CameraEffectKey.WARM_SKIN,
            name = "Warm Glow",
            category = CameraFilterCategory.PROFESSIONAL,
            iconEmoji = "🫶",
            matrix = MATRIX_PORTRAIT,
            tags = setOf(CameraFilterCategory.BEAUTY, CameraFilterCategory.PORTRAIT),
            accentHex = 0xFFFFA585
        ),

        // Face, Beauty & Fun AR Lenses
        CameraFilterDefinition(
            id = "ar_beauty_smooth",
            effectKey = CameraEffectKey.AR_BEAUTY_SMOOTH,
            name = "Natural Beauty",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "🌸",
            matrix = MATRIX_BEAUTY_SMOOTH,
            requiresFaceTracking = true,
            featured = true,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.BEAUTY, CameraFilterCategory.PORTRAIT, CameraFilterCategory.TRENDING),
            accentHex = 0xFFFFB5C8
        ),
        CameraFilterDefinition(
            id = "ar_makeup_rosy",
            effectKey = CameraEffectKey.AR_MAKEUP_ROSY,
            name = "Soft Makeup",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "💄",
            matrix = MATRIX_ROSY_MAKEUP,
            requiresFaceTracking = true,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.BEAUTY),
            accentHex = 0xFFFF5C62
        ),
        CameraFilterDefinition(
            id = "ar_cat_whiskers",
            effectKey = CameraEffectKey.AR_CAT_WHISKERS,
            name = "Cat Whiskers",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "🐱",
            matrix = null,
            requiresFaceTracking = true,
            featured = true,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.TRENDING, CameraFilterCategory.CREATIVE),
            accentHex = 0xFFFF8F6B
        ),
        CameraFilterDefinition(
            id = "ar_bunny_ears",
            effectKey = CameraEffectKey.AR_BUNNY_EARS,
            name = "Bunny Ears",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "🐰",
            matrix = null,
            requiresFaceTracking = true,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.CREATIVE),
            accentHex = 0xFFFFE0E8
        ),
        CameraFilterDefinition(
            id = "ar_pixel_glasses",
            effectKey = CameraEffectKey.AR_PIXEL_SHADES,
            name = "Pixel Shades",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "🕶️",
            matrix = null,
            requiresFaceTracking = true,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.CREATIVE),
            accentHex = 0xFFFFD95A
        ),
        CameraFilterDefinition(
            id = "ar_starry_blush",
            effectKey = CameraEffectKey.AR_GOOFY_BLUSH,
            name = "Starry Blush",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "🌟",
            matrix = null,
            requiresFaceTracking = true,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.BEAUTY),
            accentHex = 0xFFFF9B50
        ),
        CameraFilterDefinition(
            id = "ar_glow_halo",
            effectKey = CameraEffectKey.AR_GLOW_HALO,
            name = "Neon Halo",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "💫",
            matrix = MATRIX_SOFT_GLOW,
            requiresFaceTracking = true,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.CREATIVE),
            accentHex = 0xFFFFD95A
        ),
        CameraFilterDefinition(
            id = "ar_study_crown",
            effectKey = CameraEffectKey.AR_STUDY_CROWN,
            name = "Spark Crown",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "👑",
            matrix = MATRIX_WARM,
            requiresFaceTracking = true,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.TRENDING),
            accentHex = 0xFFFFD95A
        ),
        CameraFilterDefinition(
            id = "ar_holo_frame",
            effectKey = CameraEffectKey.AR_HOLO_FRAME,
            name = "Holo Scene",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "🧊",
            matrix = MATRIX_COOL,
            requiresFaceTracking = false,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.CREATIVE, CameraFilterCategory.AESTHETIC),
            accentHex = 0xFF4ECDC4
        ),
        CameraFilterDefinition(
            id = "ar_3d_cube",
            effectKey = CameraEffectKey.AR_WORLD_CUBE,
            name = "3D Focus Cube",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "💠",
            matrix = MATRIX_NATURAL,
            requiresFaceTracking = false,
            featured = true,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.CREATIVE, CameraFilterCategory.TRENDING),
            accentHex = 0xFF56CCF2
        ),
        CameraFilterDefinition(
            id = "ar_world_sparks",
            effectKey = CameraEffectKey.AR_WORLD_SPARKS,
            name = "Ambient Sparks",
            category = CameraFilterCategory.FACE_AR,
            iconEmoji = "🪄",
            matrix = MATRIX_PASTEL_DREAM,
            requiresFaceTracking = false,
            tags = setOf(CameraFilterCategory.FACE_AR, CameraFilterCategory.CREATIVE, CameraFilterCategory.AESTHETIC),
            accentHex = 0xFFFF7AA2
        ),

        // Date & Time Lenses (dynamic live clock)
        CameraFilterDefinition(
            id = "dt_live_time",
            effectKey = CameraEffectKey.DT_LIVE_TIME,
            name = "Live Time",
            category = CameraFilterCategory.DATE_TIME,
            iconEmoji = "🕒",
            matrix = null,
            featured = true,
            tags = setOf(CameraFilterCategory.DATE_TIME, CameraFilterCategory.TRENDING),
            accentHex = 0xFFFFB58A
        ),
        CameraFilterDefinition(
            id = "dt_current_date",
            effectKey = CameraEffectKey.DT_CURRENT_DATE,
            name = "Today's Date",
            category = CameraFilterCategory.DATE_TIME,
            iconEmoji = "📅",
            matrix = null,
            tags = setOf(CameraFilterCategory.DATE_TIME),
            accentHex = 0xFFFFD95A
        ),
        CameraFilterDefinition(
            id = "dt_day_month",
            effectKey = CameraEffectKey.DT_DAY_MONTH,
            name = "Day & Month",
            category = CameraFilterCategory.DATE_TIME,
            iconEmoji = "🗓️",
            matrix = null,
            tags = setOf(CameraFilterCategory.DATE_TIME),
            accentHex = 0xFFFFB58A
        ),
        CameraFilterDefinition(
            id = "dt_weekday",
            effectKey = CameraEffectKey.DT_WEEKDAY,
            name = "Weekday",
            category = CameraFilterCategory.DATE_TIME,
            iconEmoji = "📆",
            matrix = null,
            tags = setOf(CameraFilterCategory.DATE_TIME),
            accentHex = 0xFF4ECDC4
        ),
        CameraFilterDefinition(
            id = "dt_year_stamp",
            effectKey = CameraEffectKey.DT_YEAR_STAMP,
            name = "Year",
            category = CameraFilterCategory.DATE_TIME,
            iconEmoji = "🎯",
            matrix = null,
            tags = setOf(CameraFilterCategory.DATE_TIME),
            accentHex = 0xFFFF5C62
        ),
        CameraFilterDefinition(
            id = "dt_timestamp_card",
            effectKey = CameraEffectKey.DT_TIMESTAMP_CARD,
            name = "Timestamp",
            category = CameraFilterCategory.DATE_TIME,
            iconEmoji = "⏱️",
            matrix = MATRIX_NATURAL,
            featured = true,
            tags = setOf(CameraFilterCategory.DATE_TIME, CameraFilterCategory.AESTHETIC),
            accentHex = 0xFFFF9B50
        ),
        CameraFilterDefinition(
            id = "dt_dark_stamp",
            effectKey = CameraEffectKey.DT_DARK_TIMESTAMP,
            name = "Dark Stamp",
            category = CameraFilterCategory.DATE_TIME,
            iconEmoji = "🌑",
            matrix = MATRIX_DARK_AESTHETIC,
            tags = setOf(CameraFilterCategory.DATE_TIME, CameraFilterCategory.AESTHETIC),
            accentHex = 0xFF3E3A47
        ),
        CameraFilterDefinition(
            id = "dt_minimal_stamp",
            effectKey = CameraEffectKey.DT_MINIMAL_TIMESTAMP,
            name = "Minimal Clock",
            category = CameraFilterCategory.DATE_TIME,
            iconEmoji = "⌚",
            matrix = MATRIX_NATURAL,
            tags = setOf(CameraFilterCategory.DATE_TIME, CameraFilterCategory.PROFESSIONAL),
            accentHex = 0xFF7B8794
        ),

        // Greetings, Holidays & Seasonal Lenses
        CameraFilterDefinition(
            id = "greet_morning",
            effectKey = CameraEffectKey.GREET_GOOD_MORNING,
            name = "Good Morning",
            category = CameraFilterCategory.GREETING,
            iconEmoji = "🌅",
            matrix = MATRIX_WARM,
            featured = true,
            tags = setOf(CameraFilterCategory.GREETING, CameraFilterCategory.SEASONAL),
            accentHex = 0xFFFF9B50
        ),
        CameraFilterDefinition(
            id = "greet_night",
            effectKey = CameraEffectKey.GREET_GOOD_NIGHT,
            name = "Good Night",
            category = CameraFilterCategory.GREETING,
            iconEmoji = "🌙",
            matrix = MATRIX_COOL,
            tags = setOf(CameraFilterCategory.GREETING),
            accentHex = 0xFF3A4F7A
        ),
        CameraFilterDefinition(
            id = "greet_hello",
            effectKey = CameraEffectKey.GREET_HELLO,
            name = "Hello",
            category = CameraFilterCategory.GREETING,
            iconEmoji = "👋",
            matrix = MATRIX_NATURAL,
            tags = setOf(CameraFilterCategory.GREETING, CameraFilterCategory.CREATIVE),
            accentHex = 0xFFFFB58A
        ),
        CameraFilterDefinition(
            id = "greet_birthday",
            effectKey = CameraEffectKey.GREET_BIRTHDAY,
            name = "Birthday",
            category = CameraFilterCategory.GREETING,
            iconEmoji = "🎂",
            matrix = MATRIX_WARM,
            tags = setOf(CameraFilterCategory.GREETING, CameraFilterCategory.CREATIVE),
            accentHex = 0xFFFF5C62
        ),
        CameraFilterDefinition(
            id = "greet_weekend",
            effectKey = CameraEffectKey.GREET_WEEKEND,
            name = "Weekend",
            category = CameraFilterCategory.GREETING,
            iconEmoji = "🏖️",
            matrix = MATRIX_SOFT_GLOW,
            tags = setOf(CameraFilterCategory.GREETING, CameraFilterCategory.SEASONAL),
            accentHex = 0xFFFFD95A
        ),
        CameraFilterDefinition(
            id = "greet_celebration",
            effectKey = CameraEffectKey.GREET_CELEBRATION,
            name = "Study Win",
            category = CameraFilterCategory.GREETING,
            iconEmoji = "🎓",
            matrix = MATRIX_NATURAL,
            tags = setOf(CameraFilterCategory.GREETING),
            accentHex = 0xFF2CB579
        ),
        CameraFilterDefinition(
            id = "seas_spring_bloom",
            effectKey = CameraEffectKey.SEASONAL_SPRING,
            name = "Spring Bloom",
            category = CameraFilterCategory.GREETING,
            iconEmoji = "🌺",
            matrix = MATRIX_PASTEL_DREAM,
            tags = setOf(CameraFilterCategory.SEASONAL, CameraFilterCategory.GREETING, CameraFilterCategory.AESTHETIC),
            accentHex = 0xFFFF7AA2
        ),
        CameraFilterDefinition(
            id = "seas_autumn_gold",
            effectKey = CameraEffectKey.SEASONAL_AUTUMN,
            name = "Autumn Gold",
            category = CameraFilterCategory.GREETING,
            iconEmoji = "🍂",
            matrix = MATRIX_GOLDEN_HOUR,
            tags = setOf(CameraFilterCategory.SEASONAL, CameraFilterCategory.GREETING, CameraFilterCategory.VINTAGE),
            accentHex = 0xFFD97724
        ),

        // Frame Lenses
        CameraFilterDefinition(
            id = "frame_minimal",
            effectKey = CameraEffectKey.FRAME_MINIMAL,
            name = "Minimal Border",
            category = CameraFilterCategory.FRAME,
            iconEmoji = "⬜",
            matrix = null,
            tags = setOf(CameraFilterCategory.FRAME, CameraFilterCategory.AESTHETIC),
            accentHex = 0xFFFFF6EC
        ),
        CameraFilterDefinition(
            id = "frame_retro",
            effectKey = CameraEffectKey.FRAME_RETRO,
            name = "Retro Border",
            category = CameraFilterCategory.FRAME,
            iconEmoji = "🎞️",
            matrix = MATRIX_WARM,
            tags = setOf(CameraFilterCategory.FRAME, CameraFilterCategory.VINTAGE),
            accentHex = 0xFFD99A4E
        ),
        CameraFilterDefinition(
            id = "frame_vintage",
            effectKey = CameraEffectKey.FRAME_VINTAGE,
            name = "Vintage Film",
            category = CameraFilterCategory.FRAME,
            iconEmoji = "📷",
            matrix = MATRIX_VINTAGE,
            tags = setOf(CameraFilterCategory.FRAME, CameraFilterCategory.VINTAGE),
            accentHex = 0xFFB68142
        ),
        CameraFilterDefinition(
            id = "frame_date_stamp",
            effectKey = CameraEffectKey.FRAME_DATE_STAMP,
            name = "Date Frame",
            category = CameraFilterCategory.FRAME,
            iconEmoji = "🏷️",
            matrix = MATRIX_NATURAL,
            featured = true,
            tags = setOf(CameraFilterCategory.FRAME, CameraFilterCategory.DATE_TIME),
            accentHex = 0xFFFF9B50
        ),
        CameraFilterDefinition(
            id = "frame_pastel",
            effectKey = CameraEffectKey.FRAME_PASTEL,
            name = "Pastel Frame",
            category = CameraFilterCategory.FRAME,
            iconEmoji = "🎀",
            matrix = MATRIX_SOFT_GLOW,
            featured = true,
            tags = setOf(CameraFilterCategory.FRAME, CameraFilterCategory.AESTHETIC, CameraFilterCategory.CREATIVE),
            accentHex = 0xFFFFB5C8
        )
    )

    fun resolveEffectKey(rawKey: String): CameraEffectKey {
        val norm = rawKey.trim().uppercase().replace("-", "_")
        return CameraEffectKey.entries.firstOrNull { it.name == norm }
            ?: DEFAULT_FILTERS.firstOrNull { it.id.equals(rawKey, ignoreCase = true) }?.effectKey
            ?: CameraEffectKey.NATURAL
    }

    /**
     * Merges built-in filters with dynamic Firestore [CameraFilterConfig] overrides & custom entries.
     * Filters disabled by Admin or incompatible with the current Android API level are filtered out for users.
     */
    fun mergeWithRemoteConfigs(
        remoteConfigs: List<CameraFilterConfig>,
        apiLevel: Int = Build.VERSION.SDK_INT,
        includeDisabled: Boolean = false
    ): List<CameraFilterDefinition> {
        val byId = DEFAULT_FILTERS.associateBy { it.id }.toMutableMap()
        remoteConfigs.forEach { cfg ->
            val id = cfg.id.ifBlank { cfg.key }.trim()
            if (id.isNotBlank()) {
                val base = byId[id]
                val resolvedEffect = resolveEffectKey(cfg.key.ifBlank { base?.effectKey?.name ?: "NATURAL" })
                val cat = CameraFilterCategory.fromId(cfg.category.ifBlank { base?.category?.id ?: "professional" })
                byId[id] = CameraFilterDefinition(
                    id = id,
                    effectKey = resolvedEffect,
                    name = cfg.name.ifBlank { base?.name ?: "Filter" },
                    category = cat,
                    iconEmoji = cfg.iconEmoji.ifBlank { base?.iconEmoji ?: "✨" },
                    matrix = base?.matrix ?: matrixForEffect(resolvedEffect),
                    requiresFaceTracking = cfg.requiresFaceTracking,
                    supportsIntensity = cfg.supportsIntensity,
                    enabled = cfg.enabled,
                    featured = cfg.featured,
                    version = cfg.version.coerceAtLeast(1L),
                    minApiLevel = cfg.minApiLevel.toInt().coerceAtLeast(24),
                    compatibilityNote = cfg.compatibilityNote,
                    tags = (base?.tags ?: emptySet()) + cat,
                    accentHex = base?.accentHex ?: 0xFFFF5C62
                )
            }
        }
        return byId.values
            .filter { def ->
                (includeDisabled || def.enabled) && (includeDisabled || apiLevel >= def.minApiLevel)
            }
            .sortedWith(
                compareByDescending<CameraFilterDefinition> { it.effectKey == CameraEffectKey.ORIGINAL }
                    .thenByDescending { it.featured }
                    .thenBy { DEFAULT_FILTERS.indexOfFirst { d -> d.id == it.id }.let { idx -> if (idx >= 0) idx else 999 } }
                    .thenBy { it.name }
            )
    }

    fun matrixForEffect(effectKey: CameraEffectKey): FloatArray? =
        DEFAULT_FILTERS.firstOrNull { it.effectKey == effectKey }?.matrix

    fun filterForCategory(
        filters: List<CameraFilterDefinition>,
        category: CameraFilterCategory,
        favoriteIds: Set<String>,
        recentIds: List<String> = emptyList()
    ): List<CameraFilterDefinition> = when (category) {
        CameraFilterCategory.ALL -> filters
        CameraFilterCategory.FAVORITES -> {
            val orig = filters.firstOrNull { it.effectKey == CameraEffectKey.ORIGINAL }
            val favs = filters.filter { it.id in favoriteIds && it.effectKey != CameraEffectKey.ORIGINAL }
            listOfNotNull(orig) + favs
        }
        CameraFilterCategory.RECENT -> {
            val orig = filters.firstOrNull { it.effectKey == CameraEffectKey.ORIGINAL }
            val byId = filters.associateBy { it.id }
            val orderedRecent = recentIds.mapNotNull { byId[it] }.filter { it.effectKey != CameraEffectKey.ORIGINAL }
            listOfNotNull(orig) + orderedRecent
        }
        else -> {
            val orig = filters.firstOrNull { it.effectKey == CameraEffectKey.ORIGINAL }
            val cat = filters.filter { it.matchesCategory(category) && it.effectKey != CameraEffectKey.ORIGINAL }
            listOfNotNull(orig) + cat
        }
    }

    fun searchFilters(
        filters: List<CameraFilterDefinition>,
        query: String
    ): List<CameraFilterDefinition> {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) return filters
        return filters.filter { def ->
            def.name.lowercase().contains(clean) ||
                def.category.label.lowercase().contains(clean) ||
                def.tags.any { it.label.lowercase().contains(clean) }
        }
    }

    fun scaleColorMatrix(matrix: FloatArray?, intensity: Float): FloatArray? {
        if (matrix == null) return null
        val t = intensity.coerceIn(0f, 1f)
        if (t <= 0.01f) return null
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        return FloatArray(20) { i ->
            identity[i] + (matrix[i] - identity[i]) * t
        }
    }

    fun buildAdjustedMatrix(
        baseMatrix: FloatArray?,
        intensity: Float,
        brightnessDelta: Float = 0f,
        contrastScale: Float = 1f,
        saturationScale: Float = 1f,
        postMatrix: FloatArray? = null
    ): FloatArray? {
        val scaledBase = scaleColorMatrix(baseMatrix, intensity)
        val hasAdjust = kotlin.math.abs(brightnessDelta) > 0.005f ||
            kotlin.math.abs(contrastScale - 1f) > 0.005f ||
            kotlin.math.abs(saturationScale - 1f) > 0.005f
        if (scaledBase == null && postMatrix == null && !hasAdjust) return null

        val cm = android.graphics.ColorMatrix()
        if (scaledBase != null) {
            cm.set(scaledBase)
        }
        if (postMatrix != null) {
            cm.postConcat(android.graphics.ColorMatrix(postMatrix))
        }
        if (kotlin.math.abs(saturationScale - 1f) > 0.005f) {
            val sat = android.graphics.ColorMatrix()
            sat.setSaturation(saturationScale.coerceIn(0f, 2f))
            cm.postConcat(sat)
        }
        if (kotlin.math.abs(contrastScale - 1f) > 0.005f || kotlin.math.abs(brightnessDelta) > 0.005f) {
            val c = contrastScale.coerceIn(0.4f, 1.8f)
            val translate = (-0.5f * c + 0.5f) * 255f + (brightnessDelta.coerceIn(-0.5f, 0.5f) * 160f)
            val bc = android.graphics.ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, translate,
                    0f, c, 0f, 0f, translate,
                    0f, 0f, c, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.postConcat(bc)
        }
        return cm.array.copyOf()
    }
}

data class MediaStickerItem(
    val id: String,
    val emoji: String,
    val normX: Float = 0.5f,
    val normY: Float = 0.5f
)

data class CapturedMediaDraft(
    val bitmap: Bitmap? = null,
    val videoBytesResult: com.example.data.remote.CompressedMediaResult? = null,
    val filter: CameraFilterDefinition = CameraFilterLibrary.DEFAULT_FILTERS.first(),
    val filterIntensity: Float = 1f,
    val customGreetingNote: String = "",
    val postFilter: PostCaptureFilterPreset = PostCaptureFilterPreset.NONE,
    val postOverlay: PostCaptureOverlayPreset = PostCaptureOverlayPreset.NONE
) {
    val isVideo: Boolean get() = videoBytesResult != null
}

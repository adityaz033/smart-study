package com.example.ui.social

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import java.util.Locale

/**
 * Legacy photography filter enum retained for compatibility with existing callers/tests.
 */
enum class PhotoFilterPreset(
    val displayName: String,
    val matrix: FloatArray
) {
    ORIGINAL(
        displayName = "Original",
        matrix = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    SOLAR_GLOW(
        displayName = "Solar Glow",
        matrix = floatArrayOf(
            1.18f, 0.05f, 0f, 0f, 14f,
            0.03f, 1.08f, 0f, 0f, 6f,
            0f, 0f, 0.88f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    NOIR_INK(
        displayName = "Noir Ink",
        matrix = floatArrayOf(
            0.33f, 0.59f, 0.11f, 0f, -10f,
            0.33f, 0.59f, 0.11f, 0f, -10f,
            0.33f, 0.59f, 0.11f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    COOL_MINT(
        displayName = "Cool Mint",
        matrix = floatArrayOf(
            0.90f, 0f, 0.05f, 0f, -4f,
            0.04f, 1.12f, 0.06f, 0f, 8f,
            0.06f, 0.06f, 1.16f, 0f, 12f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    SUNSET_POP(
        displayName = "Sunset Pop",
        matrix = floatArrayOf(
            1.22f, 0.06f, 0f, 0f, 12f,
            0f, 0.96f, 0.04f, 0f, 0f,
            0.06f, 0f, 1.08f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    CRISP_CONTRAST(
        displayName = "Crisp",
        matrix = floatArrayOf(
            1.28f, 0f, 0f, 0f, -24f,
            0f, 1.28f, 0f, 0f, -24f,
            0f, 0f, 1.28f, 0f, -24f,
            0f, 0f, 0f, 1f, 0f
        )
    );

    fun toComposeColorFilter(): ColorFilter? =
        if (this == ORIGINAL) null else ColorFilter.colorMatrix(ComposeColorMatrix(matrix))
}

enum class ArStickerOverlay(val displayName: String) {
    NONE("None"),
    SPARK_CROWN("Spark Crown"),
    NEON_FRAME("Neon Frame"),
    SMART_SHADES("Focus Shades"),
    HALO_SPARKS("Holo Sparks")
}

object PhotoFilterPipeline {

    fun toComposeColorFilter(
        filter: CameraFilterDefinition,
        intensity: Float = 1f,
        brightnessDelta: Float = 0f,
        contrastScale: Float = 1f,
        saturationScale: Float = 1f,
        postFilter: PostCaptureFilterPreset = PostCaptureFilterPreset.NONE
    ): ColorFilter? {
        val matrix = CameraFilterLibrary.buildAdjustedMatrix(
            baseMatrix = filter.matrix,
            intensity = intensity,
            brightnessDelta = brightnessDelta,
            contrastScale = contrastScale,
            saturationScale = saturationScale,
            postMatrix = postFilter.matrix
        ) ?: return null
        return ColorFilter.colorMatrix(ComposeColorMatrix(matrix))
    }

    fun cropBitmapToAspect(source: Bitmap, preset: CropAspectPreset): Bitmap {
        val ratio = preset.ratio ?: return source
        val srcW = source.width
        val srcH = source.height
        if (srcW <= 1 || srcH <= 1) return source
        val currentRatio = srcW.toFloat() / srcH.toFloat()
        val (targetW, targetH) = if (currentRatio > ratio) {
            ((srcH * ratio).toInt().coerceAtLeast(1)) to srcH
        } else {
            srcW to ((srcW / ratio).toInt().coerceAtLeast(1))
        }
        val left = ((srcW - targetW) / 2).coerceAtLeast(0)
        val top = ((srcH - targetH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, left, top, targetW.coerceAtMost(srcW), targetH.coerceAtMost(srcH))
    }

    fun applyFullPipelineToBitmap(
        source: Bitmap,
        filter: CameraFilterDefinition,
        intensity: Float = 1f,
        face: DetectedFaceNorm? = null,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
        cropPreset: CropAspectPreset = CropAspectPreset.ORIGINAL,
        brightnessDelta: Float = 0f,
        contrastScale: Float = 1f,
        saturationScale: Float = 1f,
        customGreetingSubtext: String = "",
        editorOverlayText: String = "",
        editorTextColor: Int = android.graphics.Color.WHITE,
        stickers: List<MediaStickerItem> = emptyList(),
        isLowEndDevice: Boolean = false,
        postFilter: PostCaptureFilterPreset = PostCaptureFilterPreset.NONE,
        postOverlay: PostCaptureOverlayPreset = PostCaptureOverlayPreset.NONE
    ): Bitmap {
        val cropped = cropBitmapToAspect(source, cropPreset)
        val width = cropped.width.coerceAtLeast(1)
        val height = cropped.height.coerceAtLeast(1)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val matrix = CameraFilterLibrary.buildAdjustedMatrix(
            baseMatrix = filter.matrix,
            intensity = intensity,
            brightnessDelta = brightnessDelta,
            contrastScale = contrastScale,
            saturationScale = saturationScale,
            postMatrix = postFilter.matrix
        )
        if (matrix != null) {
            paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(matrix))
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        if (cropped !== source && !cropped.isRecycled) {
            cropped.recycle()
        }

        drawEffectOverlayOnCanvas(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            effectKey = filter.effectKey,
            intensity = intensity,
            face = face,
            nowMillis = nowMillis,
            locale = locale,
            customGreetingSubtext = customGreetingSubtext,
            isLowEndDevice = isLowEndDevice
        )

        val postEffect = postOverlay.effectKey
        if (postEffect != null && postEffect != filter.effectKey) {
            drawEffectOverlayOnCanvas(
                canvas = canvas,
                width = width.toFloat(),
                height = height.toFloat(),
                effectKey = postEffect,
                intensity = 1f,
                face = null,
                nowMillis = nowMillis,
                locale = locale,
                customGreetingSubtext = customGreetingSubtext,
                isLowEndDevice = isLowEndDevice
            )
        }

        drawEditorAnnotations(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            overlayText = editorOverlayText,
            textColor = editorTextColor,
            stickers = stickers
        )

        return output
    }

    fun applyFilterAndOverlayToBitmap(
        source: Bitmap,
        filter: PhotoFilterPreset,
        overlay: ArStickerOverlay
    ): Bitmap {
        val width = source.width.coerceAtLeast(1)
        val height = source.height.coerceAtLeast(1)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (filter != PhotoFilterPreset.ORIGINAL) {
            paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(filter.matrix))
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        draw2DOverlayOnCanvas(canvas, width.toFloat(), height.toFloat(), overlay)
        return output
    }

    fun drawEffectOverlayOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        effectKey: CameraEffectKey,
        intensity: Float = 1f,
        face: DetectedFaceNorm? = null,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
        customGreetingSubtext: String = "",
        isLowEndDevice: Boolean = false
    ) {
        if (width <= 2f || height <= 2f) return
        val unit = (minOf(width, height) * 0.012f).coerceAtLeast(1.5f)
        val alphaFactor = intensity.coerceIn(0.15f, 1f)

        val faceCx = (face?.centerX ?: 0.5f) * width
        val faceCy = (face?.centerY ?: 0.43f) * height
        val faceEyeSpan = (face?.eyeDistance ?: 0.24f) * width

        when (effectKey) {
            CameraEffectKey.ORIGINAL,
            CameraEffectKey.NATURAL,
            CameraEffectKey.WARM,
            CameraEffectKey.COOL,
            CameraEffectKey.CINEMATIC,
            CameraEffectKey.VINTAGE,
            CameraEffectKey.PORTRAIT,
            CameraEffectKey.MONOCHROME,
            CameraEffectKey.WARM_SKIN -> Unit

            CameraEffectKey.DARK_AESTHETIC -> {
                val radius = maxOf(width, height) * 0.72f
                val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.5f,
                        height * 0.5f,
                        radius.coerceAtLeast(1f),
                        intArrayOf(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.argb((110 * alphaFactor).toInt(), 12, 10, 18)
                        ),
                        floatArrayOf(0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width, height, vignette)
            }

            CameraEffectKey.GOLDEN_HOUR -> {
                val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.85f,
                        height * 0.16f,
                        (minOf(width, height) * 0.65f).coerceAtLeast(1f),
                        intArrayOf(
                            android.graphics.Color.argb((95 * alphaFactor).toInt(), 255, 217, 90),
                            android.graphics.Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width, height, sun)
            }

            CameraEffectKey.PASTEL_DREAM -> {
                val wash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = android.graphics.Color.argb((32 * alphaFactor).toInt(), 255, 195, 220)
                }
                canvas.drawRect(0f, 0f, width, height, wash)
            }

            CameraEffectKey.SOFT_GLOW,
            CameraEffectKey.DREAMY_HAZE,
            CameraEffectKey.AR_BEAUTY_SMOOTH -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = android.graphics.Color.argb((38 * alphaFactor).toInt(), 255, 224, 232)
                }
                canvas.drawRect(0f, 0f, width, height, glow)
            }

            CameraEffectKey.FILM_GRAIN -> {
                if (!isLowEndDevice) {
                    val grain = Paint().apply {
                        color = android.graphics.Color.argb((42 * alphaFactor).toInt(), 255, 255, 255)
                        strokeWidth = (unit * 0.35f).coerceAtLeast(1f)
                    }
                    var seed = 17L
                    val step = (minOf(width, height) / 14f).coerceAtLeast(12f)
                    var y = step * 0.5f
                    while (y < height) {
                        var x = step * 0.5f
                        while (x < width) {
                            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
                            val ox = ((seed % 11) - 5) * unit * 0.3f
                            val oy = (((seed / 13) % 11) - 5) * unit * 0.3f
                            canvas.drawPoint(x + ox, y + oy, grain)
                            x += step
                        }
                        y += step
                    }
                }
            }

            // --- A. FACE & AR ---
            CameraEffectKey.AR_CAT_WHISKERS -> {
                val earFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#FFB58A")
                    alpha = (230 * alphaFactor).toInt()
                }
                val earStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 1.1f
                    color = android.graphics.Color.parseColor("#FF5C62")
                    alpha = (240 * alphaFactor).toInt()
                }
                val earTopY = faceCy - faceEyeSpan * 1.45f
                val earBaseY = faceCy - faceEyeSpan * 0.68f
                val earHalfW = faceEyeSpan * 0.32f
                listOf(-faceEyeSpan * 0.68f, faceEyeSpan * 0.68f).forEach { dx ->
                    val ex = faceCx + dx
                    val path = Path().apply {
                        moveTo(ex - earHalfW, earBaseY)
                        lineTo(ex, earTopY)
                        lineTo(ex + earHalfW, earBaseY)
                        close()
                    }
                    canvas.drawPath(path, earFill)
                    canvas.drawPath(path, earStroke)
                }
                val noseY = faceCy + faceEyeSpan * 0.36f
                val nose = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#FF5C62")
                    alpha = (235 * alphaFactor).toInt()
                }
                canvas.drawCircle(faceCx, noseY, unit * 1.7f, nose)
                val whisker = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    strokeWidth = unit * 0.85f
                    alpha = (225 * alphaFactor).toInt()
                }
                for (side in listOf(-1f, 1f)) {
                    val sx = faceCx + side * faceEyeSpan * 0.35f
                    val ex = faceCx + side * faceEyeSpan * 1.15f
                    canvas.drawLine(sx, noseY - unit, ex, noseY - unit * 3f, whisker)
                    canvas.drawLine(sx, noseY + unit * 0.5f, ex, noseY + unit * 0.5f, whisker)
                    canvas.drawLine(sx, noseY + unit * 2f, ex, noseY + unit * 4f, whisker)
                }
            }

            CameraEffectKey.AR_BUNNY_EARS -> {
                val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#FFFDF9")
                    alpha = (235 * alphaFactor).toInt()
                }
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#FFE0E8")
                    alpha = (240 * alphaFactor).toInt()
                }
                val earH = faceEyeSpan * 1.35f
                val earW = faceEyeSpan * 0.42f
                listOf(-faceEyeSpan * 0.45f, faceEyeSpan * 0.45f).forEach { dx ->
                    val cxEar = faceCx + dx
                    val bottomY = faceCy - faceEyeSpan * 0.55f
                    val topY = bottomY - earH
                    canvas.drawOval(RectF(cxEar - earW * 0.5f, topY, cxEar + earW * 0.5f, bottomY), outer)
                    canvas.drawOval(RectF(cxEar - earW * 0.28f, topY + earH * 0.14f, cxEar + earW * 0.28f, bottomY - earH * 0.08f), inner)
                }
            }

            CameraEffectKey.AR_PIXEL_SHADES -> {
                val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 1.6f
                    color = android.graphics.Color.parseColor("#FFD95A")
                    alpha = (240 * alphaFactor).toInt()
                }
                val lens = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = android.graphics.Color.argb((190 * alphaFactor).toInt(), 36, 36, 40)
                }
                val wLens = faceEyeSpan * 0.72f
                val hLens = wLens * 0.58f
                val gap = faceEyeSpan * 0.14f
                val leftRect = RectF(faceCx - gap - wLens, faceCy - hLens * 0.5f, faceCx - gap, faceCy + hLens * 0.5f)
                val rightRect = RectF(faceCx + gap, faceCy - hLens * 0.5f, faceCx + gap + wLens, faceCy + hLens * 0.5f)
                canvas.drawRoundRect(leftRect, unit * 1.4f, unit * 1.4f, lens)
                canvas.drawRoundRect(rightRect, unit * 1.4f, unit * 1.4f, lens)
                canvas.drawRoundRect(leftRect, unit * 1.4f, unit * 1.4f, rim)
                canvas.drawRoundRect(rightRect, unit * 1.4f, unit * 1.4f, rim)
                canvas.drawLine(leftRect.right, faceCy, rightRect.left, faceCy, rim)
            }

            CameraEffectKey.AR_GOOFY_BLUSH,
            CameraEffectKey.AR_MAKEUP_ROSY -> {
                val cheek = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#FF5C62")
                    alpha = (95 * alphaFactor).toInt()
                }
                val cyCheek = faceCy + faceEyeSpan * 0.36f
                val rCheek = faceEyeSpan * 0.28f
                canvas.drawCircle(faceCx - faceEyeSpan * 0.62f, cyCheek, rCheek, cheek)
                canvas.drawCircle(faceCx + faceEyeSpan * 0.62f, cyCheek, rCheek, cheek)
                if (effectKey == CameraEffectKey.AR_GOOFY_BLUSH) {
                    val star = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.parseColor("#FFD95A")
                        alpha = (230 * alphaFactor).toInt()
                    }
                    canvas.drawCircle(faceCx - faceEyeSpan * 0.62f, cyCheek - unit * 0.4f, unit * 1.4f, star)
                    canvas.drawCircle(faceCx + faceEyeSpan * 0.62f, cyCheek - unit * 0.4f, unit * 1.4f, star)
                }
            }

            CameraEffectKey.AR_GLOW_HALO -> {
                val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 1.7f
                    color = android.graphics.Color.parseColor("#FFD95A")
                    alpha = (235 * alphaFactor).toInt()
                }
                val haloTop = (faceCy - faceEyeSpan * 1.15f).coerceAtLeast(unit * 4f)
                canvas.drawOval(
                    RectF(faceCx - faceEyeSpan * 0.9f, haloTop, faceCx + faceEyeSpan * 0.9f, haloTop + faceEyeSpan * 0.32f),
                    halo
                )
            }

            CameraEffectKey.AR_HOLO_FRAME -> {
                val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 2.2f
                    color = android.graphics.Color.parseColor("#FF5C62")
                    alpha = (225 * alphaFactor).toInt()
                }
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 1.2f
                    color = android.graphics.Color.parseColor("#FFD95A")
                    alpha = (225 * alphaFactor).toInt()
                }
                val pad = unit * 3.5f
                canvas.drawRoundRect(RectF(pad, pad, width - pad, height - pad), unit * 4f, unit * 4f, outer)
                canvas.drawRoundRect(RectF(pad * 1.7f, pad * 1.7f, width - pad * 1.7f, height - pad * 1.7f), unit * 3f, unit * 3f, inner)
            }

            CameraEffectKey.AR_WORLD_CUBE -> {
                val cx = width * 0.5f
                val cy = height * 0.32f
                val r = minOf(width, height) * 0.14f
                val topFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb((140 * alphaFactor).toInt(), 255, 217, 90)
                }
                val leftFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb((135 * alphaFactor).toInt(), 255, 92, 98)
                }
                val rightFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb((135 * alphaFactor).toInt(), 78, 205, 196)
                }
                val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 1.1f
                    color = android.graphics.Color.WHITE
                    alpha = (230 * alphaFactor).toInt()
                }
                val topFace = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.88f, cy - r * 0.45f)
                    lineTo(cx, cy)
                    lineTo(cx - r * 0.88f, cy - r * 0.45f)
                    close()
                }
                val leftFace = Path().apply {
                    moveTo(cx - r * 0.88f, cy - r * 0.45f)
                    lineTo(cx, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r * 0.88f, cy + r * 0.55f)
                    close()
                }
                val rightFace = Path().apply {
                    moveTo(cx, cy)
                    lineTo(cx + r * 0.88f, cy - r * 0.45f)
                    lineTo(cx + r * 0.88f, cy + r * 0.55f)
                    lineTo(cx, cy + r)
                    close()
                }
                canvas.drawPath(topFace, topFill)
                canvas.drawPath(leftFace, leftFill)
                canvas.drawPath(rightFace, rightFill)
                canvas.drawPath(topFace, edge)
                canvas.drawPath(leftFace, edge)
                canvas.drawPath(rightFace, edge)
            }

            CameraEffectKey.AR_WORLD_SPARKS -> {
                val spark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#FFD95A")
                    alpha = (225 * alphaFactor).toInt()
                }
                val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 1.1f
                    color = android.graphics.Color.parseColor("#FFE0E8")
                    alpha = (200 * alphaFactor).toInt()
                }
                listOf(
                    Triple(0.18f, 0.24f, 1.8f),
                    Triple(0.82f, 0.28f, 2.2f),
                    Triple(0.24f, 0.68f, 1.6f),
                    Triple(0.76f, 0.62f, 2.0f)
                ).forEach { (nx, ny, mult) ->
                    val px = width * nx
                    val py = height * ny
                    val s = unit * mult
                    canvas.drawCircle(px, py, s * 0.65f, spark)
                    canvas.drawCircle(px, py, s * 1.7f, ring)
                }
            }

            CameraEffectKey.AR_STUDY_CROWN -> {
                val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = android.graphics.Color.parseColor("#FFD95A")
                    alpha = (240 * alphaFactor).toInt()
                }
                val crownBase = (faceCy - faceEyeSpan * 0.85f).coerceAtLeast(unit * 10f)
                val crownTop = (crownBase - faceEyeSpan * 0.45f).coerceAtLeast(unit * 3f)
                val span = faceEyeSpan * 0.85f
                val path = Path().apply {
                    moveTo(faceCx - span, crownBase)
                    lineTo(faceCx - span * 0.72f, crownTop + unit * 1.8f)
                    lineTo(faceCx - span * 0.30f, crownBase - unit * 3.5f)
                    lineTo(faceCx, crownTop)
                    lineTo(faceCx + span * 0.30f, crownBase - unit * 3.5f)
                    lineTo(faceCx + span * 0.72f, crownTop + unit * 1.8f)
                    lineTo(faceCx + span, crownBase)
                    close()
                }
                canvas.drawPath(path, gold)
            }

            // --- B. DATE & TIME ---
            CameraEffectKey.DT_LIVE_TIME,
            CameraEffectKey.DT_CURRENT_DATE,
            CameraEffectKey.DT_DAY_MONTH,
            CameraEffectKey.DT_WEEKDAY,
            CameraEffectKey.DT_YEAR_STAMP,
            CameraEffectKey.DT_TIMESTAMP_CARD -> {
                val stamp = LiveFilterClockFormatter.formatDateTimeText(effectKey, nowMillis, locale)
                drawPillBadge(
                    canvas = canvas,
                    centerX = width * 0.5f,
                    centerY = height * 0.83f,
                    text = stamp,
                    textSizePx = (minOf(width, height) * 0.055f).coerceIn(14f, 48f),
                    bgColor = android.graphics.Color.argb(185, 255, 253, 249),
                    textColor = android.graphics.Color.parseColor("#292929"),
                    borderColor = android.graphics.Color.parseColor("#FF5C62"),
                    unit = unit
                )
            }

            CameraEffectKey.DT_DARK_TIMESTAMP -> {
                val stamp = LiveFilterClockFormatter.formatDateTimeText(effectKey, nowMillis, locale)
                drawPillBadge(
                    canvas = canvas,
                    centerX = width * 0.5f,
                    centerY = height * 0.84f,
                    text = stamp,
                    textSizePx = (minOf(width, height) * 0.048f).coerceIn(13f, 42f),
                    bgColor = android.graphics.Color.argb(200, 20, 18, 24),
                    textColor = android.graphics.Color.parseColor("#FFD95A"),
                    borderColor = android.graphics.Color.argb(140, 255, 255, 255),
                    unit = unit
                )
            }

            CameraEffectKey.DT_MINIMAL_TIMESTAMP -> {
                val stamp = LiveFilterClockFormatter.formatDateTimeText(effectKey, nowMillis, locale)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textSize = (minOf(width, height) * 0.042f).coerceIn(12f, 34f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                    setShadowLayer(4f, 1f, 2f, android.graphics.Color.argb(180, 0, 0, 0))
                }
                canvas.drawText(stamp, width - unit * 4f, height - unit * 4f, tp)
            }

            // --- C. GREETINGS & SEASONAL ---
            CameraEffectKey.GREET_GOOD_MORNING,
            CameraEffectKey.GREET_GOOD_NIGHT,
            CameraEffectKey.GREET_HELLO,
            CameraEffectKey.GREET_BIRTHDAY,
            CameraEffectKey.GREET_WEEKEND,
            CameraEffectKey.GREET_CELEBRATION,
            CameraEffectKey.SEASONAL_SPRING,
            CameraEffectKey.SEASONAL_AUTUMN -> {
                val headline = LiveFilterClockFormatter.greetingHeadline(effectKey)
                val fullText = if (customGreetingSubtext.isNotBlank()) {
                    "$headline • ${customGreetingSubtext.trim()}"
                } else headline
                val (bg, fg, border) = when (effectKey) {
                    CameraEffectKey.GREET_GOOD_NIGHT -> Triple(
                        android.graphics.Color.argb(200, 41, 41, 41),
                        android.graphics.Color.parseColor("#FFD95A"),
                        android.graphics.Color.parseColor("#FFB58A")
                    )
                    CameraEffectKey.GREET_BIRTHDAY,
                    CameraEffectKey.SEASONAL_SPRING -> Triple(
                        android.graphics.Color.argb(225, 255, 224, 232),
                        android.graphics.Color.parseColor("#9E1F2A"),
                        android.graphics.Color.parseColor("#FF5C62")
                    )
                    CameraEffectKey.SEASONAL_AUTUMN -> Triple(
                        android.graphics.Color.argb(225, 255, 240, 220),
                        android.graphics.Color.parseColor("#8A420E"),
                        android.graphics.Color.parseColor("#FF9B50")
                    )
                    else -> Triple(
                        android.graphics.Color.argb(220, 255, 246, 236),
                        android.graphics.Color.parseColor("#292929"),
                        android.graphics.Color.parseColor("#FFB58A")
                    )
                }
                drawPillBadge(
                    canvas = canvas,
                    centerX = width * 0.5f,
                    centerY = height * 0.16f,
                    text = fullText,
                    textSizePx = (minOf(width, height) * 0.048f).coerceIn(13f, 42f),
                    bgColor = bg,
                    textColor = fg,
                    borderColor = border,
                    unit = unit
                )
            }

            // --- D. FRAMES ---
            CameraEffectKey.FRAME_MINIMAL -> {
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 4f
                    color = android.graphics.Color.parseColor("#FFFDF9")
                }
                canvas.drawRect(unit * 2f, unit * 2f, width - unit * 2f, height - unit * 2f, border)
            }

            CameraEffectKey.FRAME_RETRO -> {
                val pad = unit * 3f
                val bottomExtra = unit * 8f
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 4.5f
                    color = android.graphics.Color.parseColor("#FFF6EC")
                }
                canvas.drawRect(pad * 0.5f, pad * 0.5f, width - pad * 0.5f, height - pad * 0.5f, bg)
                val bottomBar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#FFF6EC")
                }
                canvas.drawRect(0f, height - bottomExtra, width, height, bottomBar)
                val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#292929")
                    textSize = (bottomExtra * 0.48f).coerceAtLeast(10f)
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.MONOSPACE
                }
                canvas.drawText("SMART STUDY • RETRO", width * 0.5f, height - bottomExtra * 0.34f, captionPaint)
            }

            CameraEffectKey.FRAME_VINTAGE -> {
                val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 3.8f
                    color = android.graphics.Color.parseColor("#FFD95A")
                    alpha = (210 * alphaFactor).toInt()
                }
                canvas.drawRoundRect(
                    RectF(unit * 2.5f, unit * 2.5f, width - unit * 2.5f, height - unit * 2.5f),
                    unit * 2.5f,
                    unit * 2.5f,
                    frame
                )
            }

            CameraEffectKey.FRAME_DATE_STAMP -> {
                val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 2.5f
                    color = android.graphics.Color.parseColor("#FFFDF9")
                }
                canvas.drawRect(unit * 1.5f, unit * 1.5f, width - unit * 1.5f, height - unit * 1.5f, frame)
                val stamp = LiveFilterClockFormatter.formatDateTimeText(CameraEffectKey.FRAME_DATE_STAMP, nowMillis, locale)
                val led = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#FF9B50")
                    textSize = (minOf(width, height) * 0.044f).coerceIn(11f, 36f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(stamp, width - unit * 4f, height - unit * 4f, led)
            }

            CameraEffectKey.FRAME_PASTEL -> {
                val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 4.5f
                    color = android.graphics.Color.parseColor("#FFE0E8")
                }
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 1.6f
                    color = android.graphics.Color.parseColor("#FF5C62")
                }
                val pad = unit * 2.5f
                canvas.drawRoundRect(RectF(pad, pad, width - pad, height - pad), unit * 4f, unit * 4f, outer)
                canvas.drawRoundRect(RectF(pad * 1.8f, pad * 1.8f, width - pad * 1.8f, height - pad * 1.8f), unit * 3f, unit * 3f, inner)
            }
        }
    }

    private fun drawPillBadge(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        text: String,
        textSizePx: Float,
        bgColor: Int,
        textColor: Int,
        borderColor: Int,
        unit: Float
    ) {
        if (text.isBlank()) return
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = textSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val textW = tp.measureText(text)
        val padH = textSizePx * 0.9f
        val padV = textSizePx * 0.55f
        val halfW = (textW * 0.5f + padH).coerceAtMost(centerX * 0.9f)
        val halfH = textSizePx * 0.5f + padV
        val rect = RectF(centerX - halfW, centerY - halfH, centerX + halfW, centerY + halfH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = unit * 0.75f
            color = borderColor
        }
        canvas.drawRoundRect(rect, halfH, halfH, bgPaint)
        canvas.drawRoundRect(rect, halfH, halfH, strokePaint)
        val fm = tp.fontMetrics
        val baseline = centerY - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(text, centerX, baseline, tp)
    }

    fun drawEditorAnnotations(
        canvas: Canvas,
        width: Float,
        height: Float,
        overlayText: String,
        textColor: Int,
        stickers: List<MediaStickerItem>
    ) {
        val stickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = (minOf(width, height) * 0.11f).coerceIn(18f, 96f)
            textAlign = Paint.Align.CENTER
        }
        stickers.forEach { item ->
            canvas.drawText(item.emoji, item.normX * width, item.normY * height, stickerPaint)
        }
        val cleanText = overlayText.trim()
        if (cleanText.isNotBlank()) {
            val unit = (minOf(width, height) * 0.012f).coerceAtLeast(1.5f)
            drawPillBadge(
                canvas = canvas,
                centerX = width * 0.5f,
                centerY = height * 0.5f,
                text = cleanText,
                textSizePx = (minOf(width, height) * 0.06f).coerceIn(14f, 52f),
                bgColor = android.graphics.Color.argb(175, 25, 25, 28),
                textColor = textColor,
                borderColor = android.graphics.Color.argb(120, 255, 255, 255),
                unit = unit
            )
        }
    }

    fun draw2DOverlayOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        overlay: ArStickerOverlay
    ) {
        val mapped = when (overlay) {
            ArStickerOverlay.NONE -> return
            ArStickerOverlay.SPARK_CROWN -> CameraEffectKey.AR_STUDY_CROWN
            ArStickerOverlay.NEON_FRAME -> CameraEffectKey.AR_HOLO_FRAME
            ArStickerOverlay.SMART_SHADES -> CameraEffectKey.AR_PIXEL_SHADES
            ArStickerOverlay.HALO_SPARKS -> CameraEffectKey.AR_GLOW_HALO
        }
        drawEffectOverlayOnCanvas(canvas, width, height, mapped)
    }
}

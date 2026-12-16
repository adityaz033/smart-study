package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class CompressedMediaResult(
    val base64Data: String,
    val mimeType: String,
    val fileName: String,
    val sizeBytes: Long
)

object MediaCompressionHelper {
    const val MAX_INLINE_BYTES = 280_000L // Safe under 1MB Firestore limit for ₹0 Spark mode

    fun encodeBitmapToBase64(
        original: Bitmap,
        fileName: String = "photo.jpg",
        maxDim: Int = 720,
        maxBytes: Int = 200_000
    ): Result<CompressedMediaResult> {
        return try {
            val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
            val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
            val scaled = if (targetW != original.width || targetH != original.height) {
                original.scale(targetW, targetH)
            } else {
                original
            }

            var quality = 82
            var bytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                bytes = out.toByteArray()
                quality -= 12
            } while (bytes.size > maxBytes && quality >= 25)

            if (bytes.size > maxBytes) {
                return Result.failure(IllegalArgumentException("Compressed image exceeds ${maxBytes / 1024} KB free-tier limit"))
            }

            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            Result.success(CompressedMediaResult(b64, "image/jpeg", fileName, bytes.size.toLong()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun compressImageToBase64(context: Context, uri: Uri, maxDim: Int = 720, maxBytes: Int = 200_000): Result<CompressedMediaResult> {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalArgumentException("Unable to read selected image"))
            val original = inputStream.use { BitmapFactory.decodeStream(it) }
                ?: return Result.failure(IllegalArgumentException("Invalid image format"))
            val name = queryFileName(context, uri) ?: "photo.jpg"
            encodeBitmapToBase64(original, fileName = name, maxDim = maxDim, maxBytes = maxBytes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun readSmallFileToBase64(context: Context, uri: Uri, allowedPrefix: List<String>): Result<CompressedMediaResult> {
        return try {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            if (allowedPrefix.none { mime.startsWith(it) || mime == it }) {
                return Result.failure(IllegalArgumentException("Unsupported file type: $mime"))
            }
            val name = queryFileName(context, uri) ?: "attachment"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalArgumentException("Unable to read file"))
            if (bytes.size > MAX_INLINE_BYTES) {
                return Result.failure(
                    IllegalArgumentException(
                        "File is ${bytes.size / 1024} KB. Free-tier ₹0 inline limit is ${MAX_INLINE_BYTES / 1024} KB (enable Firebase Storage for larger files)."
                    )
                )
            }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            Result.success(CompressedMediaResult(b64, mime, name, bytes.size.toLong()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun copyPdfToPrivateStorage(context: Context, uri: Uri, targetId: String): Result<Pair<String, String>> {
        return try {
            val name = queryFileName(context, uri) ?: "StudyDocument.pdf"
            val dir = File(context.filesDir, "saved_pdfs").apply { mkdirs() }
            val dest = File(dir, "$targetId.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(IllegalArgumentException("Cannot open selected PDF"))
            Result.success(name to dest.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64Bitmap(base64Data: String): Bitmap? {
        if (base64Data.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64Data, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}

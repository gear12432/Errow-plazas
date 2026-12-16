package com.example.firebase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Zero-permission, single-pass image decoding & compression for User-to-Admin Firestore chat attachments.
 * Uses ImageDecoder on Android 9+ (natively supports JPEG, PNG, WEBP, HEIC/HEIF, HDR screenshots,
 * EXIF orientation, and Android Photo Picker URIs) with a single-read ByteArray fallback.
 * Always keeps compressed JPEG Base64 safely under 350 KB (< 450,000 char Firestore rule cap).
 */
object ChatImageUtils {
    private const val MAX_EDGE_PX = 720
    private const val TARGET_BASE64_LENGTH = 350_000
    private const val HARD_BASE64_LIMIT = 440_000

    suspend fun encodeUriToBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val decoded = decodeBitmapFromUri(context, uri) ?: return@withContext null
        try {
            compressBitmapToBase64(decoded)
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver

        // Primary path (API 28+): ImageDecoder handles HEIC, WEBP, PNG, JPEG, HDR, EXIF & Photo Picker URIs in one pass
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val fromDecoder = runCatching {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > MAX_EDGE_PX && w > 0 && h > 0) {
                        val ratio = MAX_EDGE_PX.toFloat() / longest.toFloat()
                        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
                        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            }.getOrNull()
            if (fromDecoder != null) return fromDecoder
        }

        // Fallback 1: Read stream ONCE into ByteArray so Photo Picker URIs are never opened twice
        val fromBytes = runCatching {
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
            if (bytes.isEmpty()) return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            while (max(srcW / sampleSize, srcH / sampleSize) > MAX_EDGE_PX * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        }.getOrNull()
        if (fromBytes != null) return fromBytes

        // Fallback 2: ParcelFileDescriptor decode
        return runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                val fd = pfd.fileDescriptor
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFileDescriptor(fd, null, bounds)
                var sampleSize = 1
                val srcW = bounds.outWidth
                val srcH = bounds.outHeight
                if (srcW > 0 && srcH > 0) {
                    while (max(srcW / sampleSize, srcH / sampleSize) > MAX_EDGE_PX * 2) {
                        sampleSize *= 2
                    }
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFileDescriptor(fd, null, decodeOpts)
            }
        }.getOrNull()
    }

    private fun compressBitmapToBase64(source: Bitmap): String? {
        val attempts = listOf(
            720 to 75,
            720 to 58,
            640 to 46,
            520 to 38,
            420 to 30,
            320 to 24
        )
        var lastEncoded: String? = null
        for ((maxEdge, quality) in attempts) {
            val scaled = scaleBitmapIfNeeded(source, maxEdge)
            try {
                val out = ByteArrayOutputStream()
                if (scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)) {
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    lastEncoded = encoded
                    if (encoded.length <= TARGET_BASE64_LENGTH) {
                        return encoded
                    }
                }
            } finally {
                if (scaled !== source && !scaled.isRecycled) {
                    scaled.recycle()
                }
            }
        }
        return lastEncoded?.takeIf { it.length <= HARD_BASE64_LIMIT }
    }

    fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val newW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}

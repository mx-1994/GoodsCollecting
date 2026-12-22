package com.goodscollecting.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.goodscollecting.app.model.CropRectPx
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Zero-permission, app-private storage for cropped circular wish card icons (256x256 WebP).
 * Uses Android's built-in ImageDecoder + LruCache (zero Glide/Coil dependencies).
 */
class CardIconStorage(context: Context) {
    private val iconDir = File(context.applicationContext.filesDir, ICON_DIR_NAME).apply {
        if (!exists()) mkdirs()
    }
    private val resolver = context.applicationContext.contentResolver

    private val bitmapCache = object : LruCache<String, ImageBitmap>(MAX_CACHE_ENTRIES) {}

    fun decodeForCropping(uri: Uri, maxSidePx: Int = 1080): Bitmap? = runCatching {
        val source = ImageDecoder.createSource(resolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcW = info.size.width
            val srcH = info.size.height
            val longest = max(srcW, srcH)
            if (longest > maxSidePx && maxSidePx > 0) {
                val ratio = maxSidePx.toFloat() / longest.toFloat()
                decoder.setTargetSize(
                    (srcW * ratio).roundToInt().coerceAtLeast(1),
                    (srcH * ratio).roundToInt().coerceAtLeast(1)
                )
            }
        }
    }.getOrNull()

    fun saveCroppedIcon(source: Bitmap, cropRect: CropRectPx): String {
        if (!iconDir.exists()) iconDir.mkdirs()

        val output = Bitmap.createBitmap(OUTPUT_SIZE_PX, OUTPUT_SIZE_PX, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val src = Rect(cropRect.left, cropRect.top, cropRect.right, cropRect.bottom)
            val dst = Rect(0, 0, OUTPUT_SIZE_PX, OUTPUT_SIZE_PX)
            canvas.drawBitmap(source, src, dst, paint)

            val fileName = "icon_${UUID.randomUUID().toString().replace("-", "").take(16)}.webp"
            val targetFile = File(iconDir, fileName)
            FileOutputStream(targetFile).use { fos ->
                output.compress(Bitmap.CompressFormat.WEBP_LOSSY, WEBP_QUALITY, fos)
            }
            bitmapCache.put(fileName, output.asImageBitmap())
            return fileName
        } catch (e: Throwable) {
            output.recycle()
            throw e
        }
    }

    fun loadImageBitmap(fileName: String?): ImageBitmap? {
        if (fileName.isNullOrBlank()) return null
        bitmapCache.get(fileName)?.let { return it }

        val file = resolveSafeFile(fileName) ?: return null
        if (!file.exists()) return null

        val decoded = runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        }.getOrNull() ?: return null

        bitmapCache.put(fileName, decoded)
        return decoded
    }

    fun readIconBytes(fileName: String?): ByteArray? {
        val file = resolveSafeFile(fileName) ?: return null
        if (!file.exists() || file.length() > MAX_IMPORT_BYTES) return null
        return runCatching { file.readBytes() }.getOrNull()
    }

    fun saveImportedIconBytes(bytes: ByteArray): String? {
        if (bytes.isEmpty() || bytes.size > MAX_IMPORT_BYTES) return null
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return try {
            val side = minOf(decoded.width, decoded.height)
            val left = (decoded.width - side) / 2
            val top = (decoded.height - side) / 2
            saveCroppedIcon(decoded, CropRectPx(left, top, left + side, top + side))
        } finally {
            decoded.recycle()
        }
    }

    fun deleteIcon(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        bitmapCache.remove(fileName)
        resolveSafeFile(fileName)?.let { file ->
            if (file.exists()) runCatching { file.delete() }
        }
    }

    fun pruneUnusedIcons(activeFileNames: Set<String>) {
        if (!iconDir.exists()) return
        iconDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in activeFileNames) {
                bitmapCache.remove(file.name)
                runCatching { file.delete() }
            }
        }
    }

    private fun resolveSafeFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        // Guard against path traversal; only allow single-segment filenames inside iconDir
        if (fileName.contains('/') || fileName.contains('\\') || fileName.contains("..")) return null
        return File(iconDir, fileName)
    }

    companion object {
        private const val ICON_DIR_NAME = "card_icons"
        private const val OUTPUT_SIZE_PX = 256
        private const val WEBP_QUALITY = 88
        private const val MAX_CACHE_ENTRIES = 24
        private const val MAX_IMPORT_BYTES = 512 * 1024
    }
}

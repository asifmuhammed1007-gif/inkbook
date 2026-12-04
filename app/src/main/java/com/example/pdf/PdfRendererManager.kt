package com.example.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class PdfRendererManager {
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private val mutex = Mutex()

    // Cache rendered pages by key: "pageIndex_scale"
    private val maxMemory = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSize = maxMemory / 6
    private val bitmapCache = object : LruCache<String, Bitmap>(cacheSize) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    var pageCount: Int = 0
        private set

    private val pageDimensions = mutableMapOf<Int, Pair<Int, Int>>()

    suspend fun openFile(file: File): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            closeInternal()
            try {
                if (!file.exists() || file.length() == 0L) {
                    return@withContext false
                }
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                fileDescriptor = pfd
                val newRenderer = PdfRenderer(pfd)
                renderer = newRenderer
                pageCount = newRenderer.pageCount

                pageDimensions.clear()
                for (i in 0 until pageCount) {
                    val page = newRenderer.openPage(i)
                    pageDimensions[i] = Pair(page.width, page.height)
                    page.close()
                }
                bitmapCache.evictAll()
                true
            } catch (e: Exception) {
                e.printStackTrace()
                closeInternal()
                false
            }
        }
    }

    fun getPageDimensions(pageIndex: Int): Pair<Int, Int> {
        return pageDimensions[pageIndex] ?: Pair(595, 842) // A4 default fallback
    }

    suspend fun renderPage(pageIndex: Int, targetWidth: Int, targetHeight: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (pageIndex < 0 || pageIndex >= pageCount) return@withContext null
        val cacheKey = "${pageIndex}_${targetWidth}x${targetHeight}"
        bitmapCache.get(cacheKey)?.let { return@withContext it }

        mutex.withLock {
            // Check cache again after lock
            bitmapCache.get(cacheKey)?.let { return@withContext it }

            val r = renderer ?: return@withContext null
            var page: PdfRenderer.Page? = null
            try {
                page = r.openPage(pageIndex)
                val width = if (targetWidth > 0) targetWidth else page.width
                val height = if (targetHeight > 0) targetHeight else page.height

                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                // Default background white
                bitmap.eraseColor(Color.WHITE)

                val matrix = Matrix()
                matrix.setScale(width.toFloat() / page.width.toFloat(), height.toFloat() / page.height.toFloat())

                page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmapCache.put(cacheKey, bitmap)
                bitmap
            } catch (e: Exception) {
                e.printStackTrace()
                null
            } finally {
                try {
                    page?.close()
                } catch (_: Exception) {}
            }
        }
    }

    fun clearCache() {
        bitmapCache.evictAll()
    }

    private fun closeInternal() {
        try {
            renderer?.close()
        } catch (_: Exception) {}
        try {
            fileDescriptor?.close()
        } catch (_: Exception) {}
        renderer = null
        fileDescriptor = null
        pageCount = 0
        bitmapCache.evictAll()
        pageDimensions.clear()
    }

    suspend fun close() = withContext(Dispatchers.IO) {
        mutex.withLock {
            closeInternal()
        }
    }
}

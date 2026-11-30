package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.UUID

data class MetadataFinding(
    val tag: String,
    val originalValue: String
)

data class UrlSanitizationResult(
    val originalUrl: String,
    val cleanUrl: String,
    val removedParams: List<Pair<String, String>>
)

data class SanitizedFileOutput(
    val file: File,
    val mimeType: String,
    val findingsStripped: List<MetadataFinding>,
    val cleanBytes: ByteArray
)

class SanitizerEngine(private val context: Context) {

    private val exifSensitiveTags = listOf(
        ExifInterface.TAG_GPS_LATITUDE to "GPS Latitude",
        ExifInterface.TAG_GPS_LONGITUDE to "GPS Longitude",
        ExifInterface.TAG_GPS_ALTITUDE to "GPS Altitude",
        ExifInterface.TAG_GPS_DATESTAMP to "GPS Date",
        ExifInterface.TAG_GPS_TIMESTAMP to "GPS Time",
        ExifInterface.TAG_MAKE to "Device Manufacturer",
        ExifInterface.TAG_MODEL to "Device Model",
        ExifInterface.TAG_SOFTWARE to "OS / Software",
        ExifInterface.TAG_DATETIME to "Capture Timestamp",
        ExifInterface.TAG_DATETIME_ORIGINAL to "Original Timestamp",
        ExifInterface.TAG_DATETIME_DIGITIZED to "Digitized Timestamp",
        ExifInterface.TAG_BODY_SERIAL_NUMBER to "Camera Serial",
        ExifInterface.TAG_LENS_SERIAL_NUMBER to "Lens Serial",
        ExifInterface.TAG_CAMERA_OWNER_NAME to "Owner Name",
        ExifInterface.TAG_ARTIST to "Author / Artist",
        ExifInterface.TAG_COPYRIGHT to "Copyright",
        ExifInterface.TAG_IMAGE_UNIQUE_ID to "Image Unique ID",
        ExifInterface.TAG_USER_COMMENT to "User Comment"
    )

    fun extractAndCleanUrls(inputText: String): UrlSanitizationResult = cleanUrls(inputText)

    companion object {
        private val trackerExactParams = setOf(
            "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid",
            "igshid", "igsh", "si", "ref", "ref_src", "ref_url",
            "mc_cid", "mc_eid", "yclid", "mkt_tok", "_hsenc", "_hsmi",
            "spm", "scid", "s_kwcid", "wickedid", "oly_anon_id", "oly_enc_id",
            "vero_id", "rb_clickid", "twclid", "ttclid", "li_fat_id",
            "share_source", "tracking_id", "s", "t"
        )

        fun cleanUrls(inputText: String): UrlSanitizationResult {
            val urlRegex = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)
            val match = urlRegex.find(inputText.trim())
            val rawUrl = match?.value ?: inputText.trim()
            if (!rawUrl.startsWith("http://", ignoreCase = true) &&
                !rawUrl.startsWith("https://", ignoreCase = true)
            ) {
                return UrlSanitizationResult(inputText, inputText, emptyList())
            }

            val removed = mutableListOf<Pair<String, String>>()
            val cleanedSingleUrl = try {
                val uri = URI(rawUrl)
                val query = uri.rawQuery
                if (query.isNullOrBlank()) {
                    rawUrl
                } else {
                    val keptParams = mutableListOf<String>()
                    for (pair in query.split("&")) {
                        if (pair.isBlank()) continue
                        val idx = pair.indexOf('=')
                        val key = if (idx >= 0) pair.substring(0, idx) else pair
                        val value = if (idx >= 0) pair.substring(idx + 1) else ""
                        val lowerKey = key.lowercase()
                        val isTracker = lowerKey.startsWith("utm_") ||
                            lowerKey.startsWith("hsa_") ||
                            lowerKey.startsWith("mtm_") ||
                            lowerKey.startsWith("pk_") ||
                            lowerKey in trackerExactParams
                        if (isTracker) {
                            removed.add(key to value)
                        } else {
                            keptParams.add(pair)
                        }
                    }
                    val newQuery = if (keptParams.isEmpty()) null else keptParams.joinToString("&")
                    URI(uri.scheme, uri.authority, uri.path, newQuery, uri.fragment).toString()
                }
            } catch (_: Exception) {
                rawUrl
            }

            val finalText = if (match != null && inputText.trim() != rawUrl) {
                inputText.replace(rawUrl, cleanedSingleUrl)
            } else {
                cleanedSingleUrl
            }
            return UrlSanitizationResult(
                originalUrl = inputText,
                cleanUrl = finalText,
                removedParams = removed
            )
        }
    }

    suspend fun inspectImageExif(uri: Uri): List<MetadataFinding> = withContext(Dispatchers.IO) {
        val findings = mutableListOf<MetadataFinding>()
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                for ((tag, humanLabel) in exifSensitiveTags) {
                    val value = exif.getAttribute(tag)
                    if (!value.isNullOrBlank()) {
                        findings.add(MetadataFinding(humanLabel, value.take(48)))
                    }
                }
            }
        } catch (_: Exception) {
        }
        findings
    }

    suspend fun loadOrientedBitmap(uri: Uri, maxDim: Int = 2048): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val orientation = context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            }
            if (matrix.isIdentity) {
                rawBitmap
            } else {
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                    .also { if (it !== rawBitmap) rawBitmap.recycle() }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun sanitizeAndWriteImage(
        cleanBitmap: Bitmap,
        findings: List<MetadataFinding>,
        stripExif: Boolean
    ): SanitizedFileOutput = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "sanitized_exports").apply { mkdirs() }
        val outFile = File(dir, "vedax_clean_${UUID.randomUUID().toString().take(8)}.jpg")
        val baos = ByteArrayOutputStream()
        cleanBitmap.compress(Bitmap.CompressFormat.JPEG, 92, baos)
        val bytes = baos.toByteArray()
        FileOutputStream(outFile).use { it.write(bytes) }

        if (stripExif) {
            try {
                val exif = ExifInterface(outFile.absolutePath)
                for ((tag, _) in exifSensitiveTags) {
                    exif.setAttribute(tag, null)
                }
                exif.saveAttributes()
            } catch (_: Exception) {
            }
        }

        val finalBytes = outFile.readBytes()
        SanitizedFileOutput(
            file = outFile,
            mimeType = "image/jpeg",
            findingsStripped = findings,
            cleanBytes = finalBytes
        )
    }

    suspend fun inspectPdfMetadata(uri: Uri): List<MetadataFinding> = withContext(Dispatchers.IO) {
        val findings = mutableListOf<MetadataFinding>()
        try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(minOf(stream.available().coerceAtLeast(32768), 131072))
                val read = stream.read(buf)
                if (read > 0) String(buf, 0, read, Charsets.ISO_8859_1) else ""
            } ?: ""
            val keys = listOf("Author", "Creator", "Producer", "Title", "Subject", "CreationDate", "ModDate")
            for (k in keys) {
                val regex = Regex("""/$k\s*\(([^)]{1,64})\)""")
                regex.find(raw)?.let { m ->
                    findings.add(MetadataFinding("PDF $k", m.groupValues[1]))
                }
            }
        } catch (_: Exception) {
        }
        findings
    }

    suspend fun sanitizePdf(uri: Uri, findings: List<MetadataFinding>): SanitizedFileOutput? =
        withContext(Dispatchers.IO) {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext null
                renderer = PdfRenderer(pfd)
                val outDoc = PdfDocument()
                val pageCount = renderer.pageCount.coerceAtMost(20)
                for (i in 0 until pageCount) {
                    renderer.openPage(i).use { page ->
                        val scale = 2
                        val width = (page.width * scale).coerceAtMost(2480)
                        val height = (page.height * scale).coerceAtMost(3508)
                        val pageBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        Canvas(pageBitmap).drawColor(android.graphics.Color.WHITE)
                        page.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        val pageInfo = PdfDocument.PageInfo.Builder(width, height, i + 1).create()
                        val outPage = outDoc.startPage(pageInfo)
                        outPage.canvas.drawBitmap(pageBitmap, 0f, 0f, null)
                        outDoc.finishPage(outPage)
                        pageBitmap.recycle()
                    }
                }
                val dir = File(context.cacheDir, "sanitized_exports").apply { mkdirs() }
                val outFile = File(dir, "vedax_clean_${UUID.randomUUID().toString().take(8)}.pdf")
                FileOutputStream(outFile).use { outDoc.writeTo(it) }
                outDoc.close()
                val bytes = outFile.readBytes()
                SanitizedFileOutput(
                    file = outFile,
                    mimeType = "application/pdf",
                    findingsStripped = findings,
                    cleanBytes = bytes
                )
            } catch (_: Exception) {
                null
            } finally {
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
            }
        }

    fun getCacheBytesUsed(): Long {
        val dirs = listOf(
            File(context.cacheDir, "sanitized_exports"),
            File(context.cacheDir, "ghost_cache")
        )
        return dirs.sumOf { dir ->
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }
    }

    fun purgeAllTempCaches(olderThanMinutes: Int = 0): Int {
        val cutoff = if (olderThanMinutes <= 0) Long.MAX_VALUE else {
            System.currentTimeMillis() - olderThanMinutes * 60_000L
        }
        var deleted = 0
        val dirs = listOf(
            File(context.cacheDir, "sanitized_exports"),
            File(context.cacheDir, "ghost_cache")
        )
        for (dir in dirs) {
            dir.listFiles()?.forEach { f ->
                if (olderThanMinutes <= 0 || f.lastModified() < cutoff) {
                    if (f.delete()) deleted++
                }
            }
        }
        return deleted
    }
}

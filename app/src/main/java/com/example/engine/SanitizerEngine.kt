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

        fun isAllowedExternalUri(context: Context, uri: Uri): Boolean {
            val scheme = uri.scheme?.lowercase() ?: return false
            if (scheme == "content") {
                val ownAuthority = "${context.packageName}.fileprovider"
                return uri.authority != ownAuthority
            }
            if (scheme == "file") {
                val path = uri.path ?: return false
                return try {
                    val target = File(path).canonicalPath
                    val appRoots = listOfNotNull(
                        runCatching { context.filesDir.parentFile?.canonicalPath }.getOrNull(),
                        runCatching { context.filesDir.canonicalPath }.getOrNull(),
                        runCatching { context.cacheDir.canonicalPath }.getOrNull(),
                        runCatching { context.noBackupFilesDir.canonicalPath }.getOrNull()
                    ).distinct()
                    appRoots.none { root ->
                        target == root || target.startsWith(root + File.separator)
                    }
                } catch (_: Exception) {
                    false
                }
            }
            return false
        }

        fun cleanUrls(inputText: String): UrlSanitizationResult {
            val urlRegex = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)
            val matches = urlRegex.findAll(inputText).toList()
            if (matches.isEmpty()) {
                return UrlSanitizationResult(inputText, inputText, emptyList())
            }

            val removed = mutableListOf<Pair<String, String>>()
            val sb = StringBuilder()
            var cursor = 0
            for (match in matches) {
                sb.append(inputText, cursor, match.range.first)
                val rawUrl = match.value
                val cleaned = sanitizeSingleHttpUrl(rawUrl, removed)
                sb.append(cleaned)
                cursor = match.range.last + 1
            }
            sb.append(inputText, cursor, inputText.length)

            val finalText = if (matches.size == 1 && inputText.trim() == matches.first().value) {
                sb.toString().trim()
            } else {
                sb.toString()
            }
            return UrlSanitizationResult(
                originalUrl = inputText,
                cleanUrl = finalText,
                removedParams = removed
            )
        }

        private fun sanitizeSingleHttpUrl(
            rawUrl: String,
            removedOut: MutableList<Pair<String, String>>
        ): String {
            return try {
                val uri = URI(rawUrl)
                val scheme = uri.scheme?.lowercase()
                if (scheme != "http" && scheme != "https") return rawUrl

                val newQuery = stripTrackerPairs(uri.rawQuery, removedOut)
                val newFragment = sanitizeFragmentIfTrackerQuery(uri.rawFragment, removedOut)
                URI(uri.scheme, uri.authority, uri.path, newQuery, newFragment).toString()
            } catch (_: Exception) {
                rawUrl
            }
        }

        private fun isTrackerParamKey(key: String): Boolean {
            val lowerKey = key.lowercase()
            return lowerKey.startsWith("utm_") ||
                lowerKey.startsWith("hsa_") ||
                lowerKey.startsWith("mtm_") ||
                lowerKey.startsWith("pk_") ||
                lowerKey in trackerExactParams
        }

        private fun stripTrackerPairs(
            rawQuery: String?,
            removedOut: MutableList<Pair<String, String>>
        ): String? {
            if (rawQuery.isNullOrBlank()) return rawQuery
            val keptParams = mutableListOf<String>()
            for (pair in rawQuery.split("&")) {
                if (pair.isBlank()) continue
                val idx = pair.indexOf('=')
                val key = if (idx >= 0) pair.substring(0, idx) else pair
                val value = if (idx >= 0) pair.substring(idx + 1) else ""
                if (isTrackerParamKey(key)) {
                    removedOut.add(key to value)
                } else {
                    keptParams.add(pair)
                }
            }
            return if (keptParams.isEmpty()) null else keptParams.joinToString("&")
        }

        private fun sanitizeFragmentIfTrackerQuery(
            rawFragment: String?,
            removedOut: MutableList<Pair<String, String>>
        ): String? {
            if (rawFragment.isNullOrBlank() || !rawFragment.contains("=")) return rawFragment
            if (rawFragment.startsWith(":~:")) return rawFragment
            val pairs = rawFragment.split("&")
            if (pairs.none { pair ->
                    val key = pair.substringBefore('=')
                    isTrackerParamKey(key)
                }
            ) {
                return rawFragment
            }
            return stripTrackerPairs(rawFragment, removedOut)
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
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                return@withContext null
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
                val headBuf = ByteArray(65536)
                val headRead = stream.read(headBuf).coerceAtLeast(0)
                val headStr = String(headBuf, 0, headRead, Charsets.ISO_8859_1)

                // Read trailing 64KB chunk as well so PDF /Info trailers near EOF are inspected
                val tailRing = ByteArray(65536)
                var tailCount = 0
                val chunk = ByteArray(16384)
                var totalExtra = 0
                while (totalExtra < 8 * 1024 * 1024) {
                    val n = stream.read(chunk)
                    if (n <= 0) break
                    totalExtra += n
                    if (n >= tailRing.size) {
                        System.arraycopy(chunk, n - tailRing.size, tailRing, 0, tailRing.size)
                        tailCount = tailRing.size
                    } else {
                        val keep = (tailCount + n - tailRing.size).coerceAtLeast(0)
                        if (keep > 0) {
                            val existingKeep = tailCount - keep
                            System.arraycopy(tailRing, keep, tailRing, 0, existingKeep)
                            System.arraycopy(chunk, 0, tailRing, existingKeep, n)
                            tailCount = tailRing.size
                        } else {
                            System.arraycopy(chunk, 0, tailRing, tailCount, n)
                            tailCount += n
                        }
                    }
                }
                val tailStr = if (tailCount > 0) String(tailRing, 0, tailCount, Charsets.ISO_8859_1) else ""
                "$headStr\n$tailStr"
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
                if (pfd.statSize > 25L * 1024L * 1024L) return@withContext null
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

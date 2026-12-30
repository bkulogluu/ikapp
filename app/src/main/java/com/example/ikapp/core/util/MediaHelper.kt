package com.example.ikapp.core.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.media.ExifInterface
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class DoodleStrokePoint(val x: Float, val y: Float)

data class DoodleStroke(
    val points: List<DoodleStrokePoint>,
    val colorArgb: Int,
    /**
     * Dünya birimi cinsinden kalınlık (`1.0` = `1x` ölçekte görünüm alanının kısa kenarı).
     */
    val strokeWidth: Float
)

data class DoodleViewport(
    val containerWidth: Float,
    val containerHeight: Float,
    val scale: Float,
    val centerX: Float,
    val centerY: Float
)

object DoodleGeometry {
    fun computeAutoFitViewport(
        containerWidth: Float,
        containerHeight: Float,
        strokes: List<DoodleStroke>,
        eraserColorArgb: Int = MediaHelper.DOODLE_BG_COLOR,
        paddingFraction: Float = 0.06f
    ): DoodleViewport {
        val safeW = containerWidth.coerceAtLeast(1f)
        val safeH = containerHeight.coerceAtLeast(1f)
        val baseScale = kotlin.math.min(safeW, safeH)
        val visibleStrokes = strokes.filter { it.points.isNotEmpty() && it.colorArgb != eraserColorArgb }
        if (visibleStrokes.isEmpty()) {
            return DoodleViewport(safeW, safeH, scale = baseScale, centerX = 0f, centerY = 0f)
        }

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        visibleStrokes.forEach { stroke ->
            val halfW = stroke.strokeWidth * 0.5f
            stroke.points.forEach { pt ->
                if (pt.x - halfW < minX) minX = pt.x - halfW
                if (pt.x + halfW > maxX) maxX = pt.x + halfW
                if (pt.y - halfW < minY) minY = pt.y - halfW
                if (pt.y + halfW > maxY) maxY = pt.y + halfW
            }
        }

        val halfDefaultW = (safeW / 2f) / baseScale
        val halfDefaultH = (safeH / 2f) / baseScale
        if (
            minX >= -halfDefaultW &&
            maxX <= halfDefaultW &&
            minY >= -halfDefaultH &&
            maxY <= halfDefaultH
        ) {
            return DoodleViewport(safeW, safeH, scale = baseScale, centerX = 0f, centerY = 0f)
        }

        val contentW = (maxX - minX).coerceAtLeast(0.01f)
        val contentH = (maxY - minY).coerceAtLeast(0.01f)
        val usableFactor = (1f - paddingFraction * 2f).coerceIn(0.5f, 1f)
        val fitScale = kotlin.math.min(
            baseScale,
            kotlin.math.min((safeW * usableFactor) / contentW, (safeH * usableFactor) / contentH)
        ).coerceAtLeast(1f)

        return DoodleViewport(
            containerWidth = safeW,
            containerHeight = safeH,
            scale = fitScale,
            centerX = (minX + maxX) / 2f,
            centerY = (minY + maxY) / 2f
        )
    }

    fun screenToWorld(screenX: Float, screenY: Float, viewport: DoodleViewport): DoodleStrokePoint {
        val safeScale = viewport.scale.coerceAtLeast(1f)
        return DoodleStrokePoint(
            x = viewport.centerX + (screenX - viewport.containerWidth / 2f) / safeScale,
            y = viewport.centerY + (screenY - viewport.containerHeight / 2f) / safeScale
        )
    }

    fun worldToScreen(point: DoodleStrokePoint, viewport: DoodleViewport): Pair<Float, Float> {
        val sx = viewport.containerWidth / 2f + (point.x - viewport.centerX) * viewport.scale
        val sy = viewport.containerHeight / 2f + (point.y - viewport.centerY) * viewport.scale
        return sx to sy
    }
}

object MediaHelper {

    const val DOODLE_BG_COLOR = 0xFFFFF8FB.toInt()
    const val MAX_AUDIO_DURATION_SEC = 30
    const val MAX_AVATAR_BASE64_LEN = 100_000

    fun normalizeOptionalAvatarBase64(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.substringAfter("base64,", raw).trim()
        if (cleaned.isEmpty() || cleaned.length > MAX_AVATAR_BASE64_LEN) return null
        return cleaned
    }

    fun uriToAvatarBase64(
        context: Context,
        uri: Uri,
        targetSize: Int = 256,
        quality: Int = 78
    ): String? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return null

            var sampleSize = 1
            while (max(origW / sampleSize, origH / sampleSize) > targetSize * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val rotated = rotateByExifIfNeeded(context, uri, decoded)
            val minSide = kotlin.math.min(rotated.width, rotated.height).coerceAtLeast(1)
            val cropX = ((rotated.width - minSide) / 2).coerceAtLeast(0)
            val cropY = ((rotated.height - minSide) / 2).coerceAtLeast(0)
            val square = Bitmap.createBitmap(rotated, cropX, cropY, minSide, minSide)

            var base64 = compressBitmapToBase64(square, targetSize, quality, usePng = false)
            if (base64.length > 80_000) {
                base64 = compressBitmapToBase64(square, 200, 66, usePng = false)
            }
            normalizeOptionalAvatarBase64(base64)
        }.getOrNull()
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun compressBitmapToBase64(
        bitmap: Bitmap,
        maxDimension: Int,
        quality: Int,
        usePng: Boolean = false
    ): String {
        val scaled = scaleBitmapDown(bitmap, maxDimension)
        val out = ByteArrayOutputStream()
        if (usePng) {
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        } else {
            scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(30, 95), out)
        }
        val bytes = out.toByteArray()
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDimension || maxSide <= 0) return bitmap
        val ratio = maxDimension.toFloat() / maxSide.toFloat()
        val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    fun saveBitmapToFile(bitmap: Bitmap, targetFile: File, asPng: Boolean = true): Boolean {
        return runCatching {
            targetFile.parentFile?.mkdirs()
            FileOutputStream(targetFile).use { fos ->
                if (asPng) {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                } else {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                }
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Base64 fotoğrafı cihazın galerisine (Pictures/ikapp) JPEG olarak kaydeder.
     * Android 10+ (API 29+) için MediaStore kullanır (depolama izni gerekmez).
     */
    fun saveBase64ImageToGallery(
        context: Context,
        base64: String,
        filePrefix: String = "ikapp_photo"
    ): Boolean {
        val bitmap = decodeBase64ToBitmap(base64) ?: return false
        val safePrefix = filePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "ikapp_photo" }
        val fileName = "${safePrefix}_${System.currentTimeMillis()}.jpg"
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ikapp")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                try {
                    val saved = resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                    } ?: false
                    if (!saved) {
                        resolver.delete(uri, null, null)
                        return false
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    true
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "ikapp"
                ).apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) return false
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(file.absolutePath),
                    arrayOf("image/jpeg"),
                    null
                )
                true
            }
        }.getOrDefault(false)
    }

    fun uriToCompressedBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720,
        quality: Int = 72
    ): String? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return null

            var sampleSize = 1
            while (max(origW / sampleSize, origH / sampleSize) > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val rotated = rotateByExifIfNeeded(context, uri, decoded)
            val finalQuality = if (rotated.width * rotated.height > 720 * 720) 64 else quality
            var base64 = compressBitmapToBase64(rotated, maxDimension, finalQuality, usePng = false)
            if (base64.length > 260_000) {
                base64 = compressBitmapToBase64(rotated, 560, 58, usePng = false)
            }
            base64
        }.getOrNull()
    }

    private fun rotateByExifIfNeeded(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return runCatching {
            val orientation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    ExifInterface(input).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } else {
                ExifInterface.ORIENTATION_NORMAL
            }
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) return bitmap
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    fun createTempCaptureFile(context: Context): File {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        return File(dir, "ikapp_photo_${System.currentTimeMillis()}.jpg")
    }

    fun renderDoodleStrokesToBitmap(
        strokes: List<DoodleStroke>,
        outputWidth: Int = 480,
        outputHeight: Int = 360
    ): Bitmap {
        val safeW = outputWidth.coerceAtLeast(1)
        val safeH = outputHeight.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(DOODLE_BG_COLOR)

        val viewport = DoodleGeometry.computeAutoFitViewport(
            containerWidth = safeW.toFloat(),
            containerHeight = safeH.toFloat(),
            strokes = strokes,
            eraserColorArgb = DOODLE_BG_COLOR
        )

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            paint.color = stroke.colorArgb
            paint.strokeWidth = (stroke.strokeWidth * viewport.scale).coerceAtLeast(2f)
            if (stroke.points.size == 1) {
                val (sx, sy) = DoodleGeometry.worldToScreen(stroke.points.first(), viewport)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(sx, sy, paint.strokeWidth / 2f, paint)
                paint.style = Paint.Style.STROKE
            } else {
                val path = Path().apply {
                    val (firstX, firstY) = DoodleGeometry.worldToScreen(stroke.points.first(), viewport)
                    moveTo(firstX, firstY)
                    for (i in 1 until stroke.points.size) {
                        val (sx, sy) = DoodleGeometry.worldToScreen(stroke.points[i], viewport)
                        lineTo(sx, sy)
                    }
                }
                canvas.drawPath(path, paint)
            }
        }
        return bitmap
    }

    fun createSampleHeartDoodleBase64(): String {
        val w = 480f
        val h = 360f
        val bitmap = Bitmap.createBitmap(w.toInt(), h.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(DOODLE_BG_COLOR)

        val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEF7479.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val cx = w / 2f
        val cy = h / 2f + 6f
        val s = 92f
        val path = Path().apply {
            moveTo(cx, cy + s * 0.72f)
            cubicTo(cx - s * 1.3f, cy + s * 0.05f, cx - s * 1.05f, cy - s * 0.98f, cx, cy - s * 0.25f)
            cubicTo(cx + s * 1.05f, cy - s * 0.98f, cx + s * 1.3f, cy + s * 0.05f, cx, cy + s * 0.72f)
            close()
        }
        canvas.drawPath(path, heartPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF5B8C4.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx - 125f, cy - 60f, 10f, dotPaint)
        canvas.drawCircle(cx + 130f, cy - 45f, 8f, dotPaint)
        canvas.drawCircle(cx + 95f, cy + 75f, 7f, dotPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6E6478.toInt()
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("aklımdasın ♡", cx, h - 42f, textPaint)

        return compressBitmapToBase64(bitmap, 480, 82, usePng = true)
    }

    fun createSamplePhotoBase64(): String {
        val bitmap = Bitmap.createBitmap(540, 420, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bgPaint = Paint().apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 540f, 420f,
                intArrayOf(0xFFF3CBE6.toInt(), 0xFFFFDFC8.toInt(), 0xFFCFE2F7.toInt()),
                null,
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, 540f, 420f, bgPaint)

        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xDDFFF3CD.toInt() }
        canvas.drawCircle(270f, 185f, 76f, sunPaint)

        val cupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        canvas.drawRoundRect(210f, 235f, 330f, 330f, 22f, 22f, cupPaint)

        val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEF7479.toInt()
            textSize = 46f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("♡", 270f, 298f, heartPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF4B3E54.toInt()
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Kahve molasında seni düşündüm ☕", 270f, 378f, labelPaint)

        return compressBitmapToBase64(bitmap, 540, 76, usePng = false)
    }
}

class AudioRecorderController(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMillis: Long = 0L

    fun start(): Boolean {
        cancel()
        return runCatching {
            val file = File(context.cacheDir, "ikapp_voice_record.m4a")
            outputFile = file
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(22_050)
                setAudioEncodingBitRate(24_000)
                setMaxDuration(MediaHelper.MAX_AUDIO_DURATION_SEC * 1000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            startedAtMillis = System.currentTimeMillis()
            true
        }.getOrElse {
            cancel()
            false
        }
    }

    fun stopAndReadBase64(): Pair<String, Int>? {
        val mr = recorder ?: return null
        val file = outputFile ?: return null
        val durationSec = ((System.currentTimeMillis() - startedAtMillis) / 1000L)
            .toInt()
            .coerceIn(1, MediaHelper.MAX_AUDIO_DURATION_SEC)
        recorder = null
        runCatching {
            mr.stop()
        }
        runCatching {
            mr.release()
        }
        return runCatching {
            if (!file.exists() || file.length() <= 0L) return null
            val bytes = file.readBytes()
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length > 320_000) return null
            encoded to durationSec
        }.getOrNull()
    }

    fun cancel() {
        recorder?.let { mr ->
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        recorder = null
        outputFile?.let { runCatching { it.delete() } }
        outputFile = null
    }
}

class AudioPlayerController(private val context: Context) {
    private var player: MediaPlayer? = null
    private var currentId: String? = null

    fun play(
        id: String,
        audioBase64: String,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        runCatching {
            val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
            val safeName = id.replace(Regex("[^a-zA-Z0-9_-]"), "")
            val file = File(context.cacheDir, "ikapp_voice_play_$safeName.m4a")
            file.writeBytes(bytes)

            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    currentId = null
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    currentId = null
                    onError("Ses kaydı oynatılamadı.")
                    true
                }
                prepare()
                start()
            }
            player = mp
            currentId = id
        }.onFailure {
            currentId = null
            onError("Ses kaydı açılamadı.")
        }
    }

    fun stop() {
        player?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        player = null
        currentId = null
    }

    fun release() = stop()
}

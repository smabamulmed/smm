package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import androidx.exifinterface.media.ExifInterface
import com.example.R
import com.example.data.BoothFilter
import com.example.data.BoothLayout
import com.example.data.FrameFontStyle
import com.example.data.FramePattern
import com.example.data.FrameTemplateEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

object StripComposer {

    suspend fun loadOrientedBitmap(
        context: Context,
        pathOrUri: String,
        maxDimension: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val isUri = pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream(context, pathOrUri, isUri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val maxSrc = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxSrc / sampleSize > maxDimension * 1.5f) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = openStream(context, pathOrUri, isUri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@runCatching null

            val rotation = readExifRotation(context, pathOrUri, isUri)
            if (rotation == 0f) raw else rotateBitmap(raw, rotation)
        }.getOrNull()
    }

    private fun openStream(context: Context, source: String, isUri: Boolean): InputStream? {
        return if (isUri) {
            context.contentResolver.openInputStream(Uri.parse(source))
        } else {
            val f = File(source)
            if (f.exists()) f.inputStream() else null
        }
    }

    private fun readExifRotation(context: Context, source: String, isUri: Boolean): Float {
        return runCatching {
            openStream(context, source, isUri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    private fun rotateBitmap(src: Bitmap, degrees: Float): Bitmap {
        val m = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        if (rotated != src) src.recycle()
        return rotated
    }

    suspend fun mirrorBitmapIfNeeded(file: File, mirror: Boolean): File = withContext(Dispatchers.IO) {
        if (!mirror || !file.exists()) return@withContext file
        runCatching {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            val original = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching file
            val rotation = readExifRotation(context = null, path = file.absolutePath)
            val matrix = Matrix().apply {
                if (rotation != 0f) postRotate(rotation)
                postScale(-1f, 1f)
            }
            val flipped = Bitmap.createBitmap(original, 0, 0, original.width, original.height, matrix, true)
            if (flipped != original) original.recycle()
            file.outputStream().use { out ->
                flipped.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            flipped.recycle()
            file
        }.getOrDefault(file)
    }

    private fun readExifRotation(context: Context?, path: String): Float {
        return runCatching {
            val exif = ExifInterface(path)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
    }

    suspend fun composeStrip(
        context: Context,
        photos: List<String>,
        template: FrameTemplateEntity,
        layout: BoothLayout,
        filter: BoothFilter,
        eventTitle: String,
        eventSubtitle: String,
        eventDate: String,
        showDate: Boolean,
        outputWidth: Int = 1080,
    ): Bitmap = withContext(Dispatchers.IO) {
        val pattern = FramePattern.fromName(template.patternStyle)
        val fontStyle = FrameFontStyle.fromName(template.fontStyle)
        val bgColor = template.backgroundHex.toInt()
        val accentColor = template.accentHex.toInt()
        val textColor = template.textHex.toInt()

        val sidePad: Float
        val topPad: Float
        val footerHeight: Float
        val gap: Float
        val outputHeight: Int
        val slots: List<RectF>

        when (layout) {
            BoothLayout.STRIP_4 -> {
                sidePad = if (pattern == FramePattern.FILM) outputWidth * 0.13f else outputWidth * 0.08f
                topPad = outputWidth * 0.07f
                gap = outputWidth * 0.036f
                footerHeight = outputWidth * 0.34f
                val slotW = outputWidth - sidePad * 2f
                val slotH = slotW * 0.66f
                outputHeight = (topPad + slotH * 4f + gap * 3f + footerHeight).roundToInt()
                slots = List(4) { i ->
                    val y = topPad + i * (slotH + gap)
                    RectF(sidePad, y, sidePad + slotW, y + slotH)
                }
            }
            BoothLayout.GRID_2X2 -> {
                sidePad = if (pattern == FramePattern.FILM) outputWidth * 0.09f else outputWidth * 0.055f
                topPad = outputWidth * 0.06f
                gap = outputWidth * 0.032f
                footerHeight = outputWidth * 0.24f
                val slotW = (outputWidth - sidePad * 2f - gap) / 2f
                val slotH = slotW * 1.18f
                outputHeight = (topPad + slotH * 2f + gap + footerHeight).roundToInt()
                slots = List(4) { i ->
                    val col = i % 2
                    val row = i / 2
                    val x = sidePad + col * (slotW + gap)
                    val y = topPad + row * (slotH + gap)
                    RectF(x, y, x + slotW, y + slotH)
                }
            }
            BoothLayout.TRIPLE_3 -> {
                sidePad = if (pattern == FramePattern.FILM) outputWidth * 0.125f else outputWidth * 0.075f
                topPad = outputWidth * 0.07f
                gap = outputWidth * 0.038f
                footerHeight = outputWidth * 0.32f
                val slotW = outputWidth - sidePad * 2f
                val slotH = slotW * 0.72f
                outputHeight = (topPad + slotH * 3f + gap * 2f + footerHeight).roundToInt()
                slots = List(3) { i ->
                    val y = topPad + i * (slotH + gap)
                    RectF(sidePad, y, sidePad + slotW, y + slotH)
                }
            }
            BoothLayout.DUO_POLAROID -> {
                sidePad = if (pattern == FramePattern.FILM) outputWidth * 0.10f else outputWidth * 0.065f
                topPad = outputWidth * 0.065f
                gap = outputWidth * 0.038f
                footerHeight = outputWidth * 0.28f
                val slotW = outputWidth - sidePad * 2f
                val slotH = slotW * 0.68f
                outputHeight = (topPad + slotH * 2f + gap + footerHeight).roundToInt()
                slots = List(2) { i ->
                    val y = topPad + i * (slotH + gap)
                    RectF(sidePad, y, sidePad + slotW, y + slotH)
                }
            }
            BoothLayout.MINGLE_1 -> {
                sidePad = if (pattern == FramePattern.FILM) outputWidth * 0.10f else outputWidth * 0.065f
                topPad = outputWidth * 0.065f
                gap = 0f
                footerHeight = outputWidth * 0.26f
                val slotW = outputWidth - sidePad * 2f
                val slotH = slotW * 1.15f
                outputHeight = (topPad + slotH + footerHeight).roundToInt()
                slots = listOf(RectF(sidePad, topPad, sidePad + slotW, topPad + slotH))
            }
        }

        val bitmap = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(bgColor)

        // Decorative background pattern
        drawPattern(canvas, outputWidth.toFloat(), outputHeight.toFloat(), pattern, accentColor, textColor, slots)

        val cornerPx = template.cornerRadiusDp * (outputWidth / 340f)
        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(filter.toColorMatrix())
        }
        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accentColor and 0x00FFFFFF) or 0x26000000
        }

        val bitmaps = photos.map { path -> loadOrientedBitmap(context, path, maxDimension = 1080) }

        try {
            slots.forEachIndexed { index, rect ->
                val clipPath = Path().apply {
                    addRoundRect(rect, cornerPx, cornerPx, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipPath)

                val photoBmp = bitmaps.getOrNull(index) ?: bitmaps.firstOrNull { it != null }
                if (photoBmp != null) {
                    drawCenterCrop(canvas, photoBmp, rect, filterPaint)
                } else {
                    canvas.drawRect(rect, placeholderPaint)
                }
                canvas.restore()

                // Crisp hairline frame inside slot
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = outputWidth * 0.0025f
                    color = (textColor and 0x00FFFFFF) or 0x22000000
                }
                canvas.drawRoundRect(rect, cornerPx, cornerPx, strokePaint)
            }
        } finally {
            bitmaps.forEach { bmp ->
                if (bmp != null && !bmp.isRecycled) bmp.recycle()
            }
        }

        // Footer typography
        val footerTop = outputHeight - footerHeight
        drawFooter(
            canvas = canvas,
            width = outputWidth.toFloat(),
            footerTop = footerTop,
            footerHeight = footerHeight,
            title = eventTitle.ifBlank { template.eventTitle },
            subtitle = eventSubtitle.ifBlank { template.eventSubtitle },
            dateLabel = eventDate,
            showDate = showDate,
            textColor = textColor,
            accentColor = accentColor,
            fontStyle = fontStyle,
            context = context,
        )

        bitmap
    }

    private fun drawCenterCrop(canvas: Canvas, bmp: Bitmap, dst: RectF, paint: Paint) {
        val scale = max(dst.width() / bmp.width, dst.height() / bmp.height)
        val dx = dst.left + (dst.width() - bmp.width * scale) * 0.5f
        val dy = dst.top + (dst.height() - bmp.height * scale) * 0.5f
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        canvas.drawBitmap(bmp, matrix, paint)
    }

    private fun drawPattern(
        canvas: Canvas,
        width: Float,
        height: Float,
        pattern: FramePattern,
        accentColor: Int,
        textColor: Int,
        slots: List<RectF>,
    ) {
        when (pattern) {
            FramePattern.CLEAN -> Unit
            FramePattern.FILM -> {
                val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (textColor and 0x00FFFFFF) or 0x42000000
                }
                val holeW = width * 0.045f
                val holeH = width * 0.03f
                val step = width * 0.068f
                val leftX = width * 0.036f
                val rightX = width - leftX - holeW
                var y = width * 0.035f
                while (y + holeH < height - width * 0.03f) {
                    canvas.drawRoundRect(RectF(leftX, y, leftX + holeW, y + holeH), 6f, 6f, holePaint)
                    canvas.drawRoundRect(RectF(rightX, y, rightX + holeW, y + holeH), 6f, 6f, holePaint)
                    y += step
                }
            }
            FramePattern.DOTS -> {
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (accentColor and 0x00FFFFFF) or 0x3D000000
                }
                val radius = width * 0.011f
                val step = width * 0.072f
                var row = 0
                var y = step * 0.5f
                while (y < height) {
                    var x = if (row % 2 == 0) step * 0.5f else step
                    while (x < width) {
                        val insideSlot = slots.any { it.contains(x, y) }
                        if (!insideSlot) {
                            canvas.drawCircle(x, y, radius, dotPaint)
                        }
                        x += step
                    }
                    y += step * 0.85f
                    row++
                }
            }
            FramePattern.BORDER -> {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = width * 0.0045f
                    color = accentColor
                }
                val inset = width * 0.025f
                canvas.drawRoundRect(RectF(inset, inset, width - inset, height - inset), 18f, 18f, borderPaint)
                borderPaint.strokeWidth = width * 0.002f
                val inset2 = width * 0.036f
                canvas.drawRoundRect(RectF(inset2, inset2, width - inset2, height - inset2), 14f, 14f, borderPaint)
            }
            FramePattern.CORNERS -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = width * 0.01f
                    color = accentColor
                }
                val pad = width * 0.03f
                val len = width * 0.065f
                // Top-left
                canvas.drawLine(pad, pad, pad + len, pad, p)
                canvas.drawLine(pad, pad, pad, pad + len, p)
                // Top-right
                canvas.drawLine(width - pad, pad, width - pad - len, pad, p)
                canvas.drawLine(width - pad, pad, width - pad, pad + len, p)
                // Bottom-left
                canvas.drawLine(pad, height - pad, pad + len, height - pad, p)
                canvas.drawLine(pad, height - pad, pad, height - pad - len, p)
                // Bottom-right
                canvas.drawLine(width - pad, height - pad, width - pad - len, height - pad, p)
                canvas.drawLine(width - pad, height - pad, width - pad, height - pad - len, p)
            }
        }
    }

    private fun drawFooter(
        canvas: Canvas,
        width: Float,
        footerTop: Float,
        footerHeight: Float,
        title: String,
        subtitle: String,
        dateLabel: String,
        showDate: Boolean,
        textColor: Int,
        accentColor: Int,
        fontStyle: FrameFontStyle,
        context: Context,
    ) {
        val fontRes = when (fontStyle) {
            FrameFontStyle.MODERN -> R.font.space_grotesk
            FrameFontStyle.SERIF -> R.font.playfair_display
            FrameFontStyle.MONO -> R.font.jetbrains_mono
        }
        val bodyFontRes = R.font.plus_jakarta_sans
        val titleTypeface = runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val bodyTypeface = runCatching { ResourcesCompat.getFont(context, bodyFontRes) }.getOrNull() ?: Typeface.DEFAULT

        val centerX = width * 0.5f
        val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = width * 0.004f
            strokeCap = Paint.Cap.ROUND
        }
        val lineY = footerTop + footerHeight * 0.16f
        canvas.drawLine(centerX - width * 0.09f, lineY, centerX + width * 0.09f, lineY, accentLinePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(titleTypeface, Typeface.BOLD)
            textSize = width * if (fontStyle == FrameFontStyle.SERIF) 0.068f else 0.056f
            letterSpacing = if (fontStyle == FrameFontStyle.MONO) 0.12f else 0.06f
        }
        val titleY = footerTop + footerHeight * 0.45f
        canvas.drawText(title.take(26), centerX, titleY, titlePaint)

        if (subtitle.isNotBlank()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = (textColor and 0x00FFFFFF) or 0xB3000000.toInt()
                textAlign = Paint.Align.CENTER
                typeface = bodyTypeface
                textSize = width * 0.028f
                letterSpacing = 0.03f
            }
            canvas.drawText(subtitle.take(40), centerX, footerTop + footerHeight * 0.64f, subPaint)
        }

        if (showDate && dateLabel.isNotBlank()) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textAlign = Paint.Align.CENTER
                typeface = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: Typeface.MONOSPACE
                textSize = width * 0.024f
                letterSpacing = 0.10f
            }
            canvas.drawText(dateLabel, centerX, footerTop + footerHeight * 0.82f, datePaint)
        }
    }
}

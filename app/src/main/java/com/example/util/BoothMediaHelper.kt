package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.print.PrintHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object BoothMediaHelper {

    suspend fun saveInternalStrip(
        context: Context,
        bitmap: Bitmap,
        sessionCode: String,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "strips").apply { mkdirs() }
        val file = File(dir, "klipbooth_${sessionCode}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
        }
        file
    }

    suspend fun saveToDeviceGallery(
        context: Context,
        bitmap: Bitmap,
        displayName: String,
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "${displayName.replace(Regex("[^A-Za-z0-9_-]"), "_")}_${System.currentTimeMillis()}.jpg"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KlipBooth")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values,
                ) ?: return@runCatching null
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri
            } else {
                val picturesDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?.let { File(it, "KlipBooth") }
                    ?: File(context.filesDir, "strips")
                picturesDir.mkdirs()
                val file = File(picturesDir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }.getOrNull()
    }

    fun shareStripFile(context: Context, filePath: String, eventTitle: String) {
        val file = File(filePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$eventTitle • Dibuat dengan KlipBooth")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Strip Foto"))
    }

    suspend fun shareBitmap(context: Context, bitmap: Bitmap, eventTitle: String) {
        val shareFile = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "shared_strips").apply { mkdirs() }
            val file = File(dir, "share_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 93, out)
            }
            file
        }
        shareStripFile(context, shareFile.absolutePath, eventTitle)
    }

    fun printStrip(context: Context, bitmap: Bitmap, jobName: String) {
        if (PrintHelper.systemSupportsPrint()) {
            val printHelper = PrintHelper(context).apply {
                scaleMode = PrintHelper.SCALE_MODE_FIT
                colorMode = PrintHelper.COLOR_MODE_COLOR
            }
            printHelper.printBitmap(jobName, bitmap)
        }
    }

    fun printStripFromFile(context: Context, filePath: String, jobName: String): Boolean {
        val file = File(filePath)
        if (!file.exists()) return false
        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return false
        printStrip(context, bmp, jobName)
        return true
    }

    fun createTempCaptureFile(context: Context): File {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        return File(dir, "shot_${System.currentTimeMillis()}.jpg")
    }
}

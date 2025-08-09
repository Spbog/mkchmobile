package com.mkfunproj.mobilemkch.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream

object ImageUtil {
    fun downscaleJpeg(context: Context, uri: Uri, maxDim: Int = 1600, quality: Int = 85): File? {
        return runCatching {
            val source = if (Build.VERSION.SDK_INT >= 28) {
                ImageDecoder.createSource(context.contentResolver, uri)
            } else null
            val bmp: Bitmap = if (source != null) ImageDecoder.decodeBitmap(source) else MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            val ratio = bmp.width.toFloat() / bmp.height
            val (w, h) = if (bmp.width >= bmp.height) {
                val w = maxDim
                val h = (w / ratio).toInt()
                w to h
            } else {
                val h = maxDim
                val w = (h * ratio).toInt()
                w to h
            }
            val scaled = Bitmap.createScaledBitmap(bmp, w, h, true)
            val out = File(context.cacheDir, "scaled_${System.currentTimeMillis()}.jpg")
            FileOutputStream(out).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, fos)
            }
            out
        }.getOrNull()
    }
}



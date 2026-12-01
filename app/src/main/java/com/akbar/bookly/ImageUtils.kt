package com.akbar.bookly

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.Executors

object ImageUtils {

    private const val DEFAULT_MAX_SIDE = 1280
    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    // Proses di thread terpisah, hasil dikirim kembali ke thread utama
    fun prepareAsync(
        context: Context,
        uri: Uri,
        maxSide: Int = DEFAULT_MAX_SIDE,
        onSuccess: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        val app = context.applicationContext
        executor.execute {
            try {
                val file = prepare(app, uri, maxSide)
                main.post { onSuccess(file) }
            } catch (e: Exception) {
                main.post { onError(e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    private fun prepare(context: Context, uri: Uri, maxSide: Int): File {
        val resolver = context.contentResolver

        // 1) Baca ukuran saja
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Gambar tidak dapat dibaca")
        }

        // 2) Decode dengan skala kasar agar hemat memori
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: throw IOException("Gambar tidak dapat dibaca")

        // 3) Perbaiki arah rotasi dan perkecil ke batas maksimal
        val orientation = resolver.openInputStream(uri)?.use {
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
        }
        val longSide = maxOf(decoded.width, decoded.height)
        if (longSide > maxSide) {
            val s = maxSide / longSide.toFloat()
            matrix.postScale(s, s)
        }
        val result = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)

        // 4) Simpan sebagai JPEG
        val out = File(context.cacheDir, "upload_${System.currentTimeMillis()}.jpg")
        FileOutputStream(out).use { result.compress(Bitmap.CompressFormat.JPEG, 80, it) }

        if (result !== decoded) decoded.recycle()
        result.recycle()
        return out
    }
}
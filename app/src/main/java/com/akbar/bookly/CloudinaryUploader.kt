package com.akbar.bookly

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object CloudinaryUploader {

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun upload(file: File, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        executor.execute {
            try {
                val url = doUpload(file)
                main.post { onSuccess(url) }
            } catch (e: Exception) {
                main.post { onError(e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    private fun doUpload(file: File): String {
        if (CloudinaryConfig.CLOUD_NAME == "GANTI_CLOUD_NAME") {
            throw IOException("Cloud name belum diisi di CloudinaryConfig.kt")
        }

        val boundary = "BooklyBoundary${System.currentTimeMillis()}"
        val crlf = "\r\n"
        val endpoint = "https://api.cloudinary.com/v1_1/${CloudinaryConfig.CLOUD_NAME}/image/upload"

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 60_000
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }

        try {
            conn.outputStream.buffered().use { out ->
                fun write(s: String) = out.write(s.toByteArray(Charsets.UTF_8))

                write("--$boundary$crlf")
                write("Content-Disposition: form-data; name=\"upload_preset\"$crlf$crlf")
                write(CloudinaryConfig.UPLOAD_PRESET + crlf)

                write("--$boundary$crlf")
                write("Content-Disposition: form-data; name=\"file\"; filename=\"${file.name}\"$crlf")
                write("Content-Type: image/jpeg$crlf$crlf")
                file.inputStream().use { it.copyTo(out) }
                write(crlf)

                write("--$boundary--$crlf")
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val msg = try {
                    JSONObject(body).getJSONObject("error").getString("message")
                } catch (e: Exception) {
                    "HTTP $code"
                }
                throw IOException(msg)
            }
            return JSONObject(body).getString("secure_url")
        } finally {
            conn.disconnect()
        }
    }
}
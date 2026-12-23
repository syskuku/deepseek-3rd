package com.dschat.app.ui.theme

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * MiSans 字体按需下载（不打包进 APK）。
 * 字体文件由我们自己的 Cloudflare Worker 提供；官方 ZIP 支持 Range，
 * 但托管单个 TTF 更简单稳定，也避免客户端解析 ZIP64 偏移。
 */
object MiSansDownloader {
    const val URL = "https://ds.imikufans.com/ds3rd/MiSans-Regular.ttf?v=1"
    const val FILE_NAME = "MiSans-Regular.ttf"
    const val EXPECTED_SIZE = 8122324L
    const val EXPECTED_SHA256 = "9c120f0a849bc0aa5048daae2a3c0f6eecd828b5b33fce682a9622833f5feea6"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    suspend fun download(context: Context, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val dest = File(dir, FILE_NAME)
        if (isValid(dest)) {
            onProgress(1f)
            return@withContext dest
        }
        val tmp = File(dir, "$FILE_NAME.part")
        val request = Request.Builder()
            .url(URL)
            .header("User-Agent", "DeepSeek3rd/Android")
            .get()
            .build()
        try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("字体下载失败（HTTP ${resp.code}）")
                val length = resp.body?.contentLength()?.takeIf { it > 0 } ?: EXPECTED_SIZE
                val input = resp.body?.byteStream() ?: throw IOException("字体下载响应为空")
                var done = 0L
                tmp.outputStream().buffered().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        done += n
                        onProgress((done.toFloat() / length).coerceIn(0f, 1f))
                    }
                }
                if (done != EXPECTED_SIZE) throw IOException("字体文件大小不符，请重试")
                if (!isValid(tmp)) throw IOException("字体校验失败，请重试")
                if (dest.exists()) dest.delete()
                if (!tmp.renameTo(dest)) throw IOException("字体保存失败，请重试")
                onProgress(1f)
                dest
            }
        } catch (e: IOException) {
            tmp.delete()
            throw e
        } catch (e: Throwable) {
            tmp.delete()
            throw e
        }
    }

    private fun isValid(file: File): Boolean {
        if (!file.isFile || file.length() != EXPECTED_SIZE) return false
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    digest.update(buf, 0, n)
                }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            hash == EXPECTED_SHA256 && file.inputStream().use { it.read() == 0x00 && it.read() == 0x01 && it.read() == 0x00 && it.read() == 0x00 }
        }.getOrDefault(false)
    }
}

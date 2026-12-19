package com.example.articledownloader.scraper

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class ImageDownloader(private val client: OkHttpClient) {

    data class Downloaded(val data: ByteArray, val contentType: String?)

    fun download(url: String, referer: String, userAgent: String, cookie: String): Downloaded? {
        return try {
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Referer", referer)
                .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
            if (cookie.isNotBlank()) builder.header("Cookie", cookie)
            val response = client.newCall(builder.build()).execute()
            response.use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body ?: return null
                Downloaded(body.bytes(), resp.header("Content-Type"))
            }
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}

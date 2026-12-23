package com.pico.tracepaper.network

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder

data class ArticArtwork(
    val id: Int,
    val title: String,
    val artistDisplay: String,
    val imageId: String,
    val thumbnailUrl: String,
    val fullImageUrl: String,
    val muralImageUrl: String,
)

object ArticApiClient {
    private const val API_BASE = "https://api.artic.edu/api/v1/artworks/search"
    private const val DEFAULT_IIIF_URL = "https://www.artic.edu/iiif/2"
    private const val CONNECT_TIMEOUT_MS = 8000
    private const val READ_TIMEOUT_MS = 12000
    private const val USER_AGENT = "PicoTracePaper/1.0 (Android; PICO Spatial)"

    // In-memory search cache (up to 32 queries)
    private val searchCache = LruCache<String, List<ArticArtwork>>(32)

    // In-memory thumbnail bitmap cache (up to 12 MB)
    private val maxThumbCacheBytes = 12 * 1024 * 1024
    private val thumbnailCache = object : LruCache<String, Bitmap>(maxThumbCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun searchArtworks(
        keyword: String,
        limit: Int = 12,
    ): Result<List<ArticArtwork>> = withContext(Dispatchers.IO) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.success(emptyList())
        }
        val cacheKey = "${trimmed.lowercase()}#$limit"
        searchCache.get(cacheKey)?.let { cached ->
            return@withContext Result.success(cached)
        }

        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val queryUrl =
                "$API_BASE?q=$encoded&query[term][is_public_domain]=true" +
                    "&fields=id,title,artist_display,image_id&limit=$limit"

            val conn = (URL(queryUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code")
                }
                val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use {
                    it.readText()
                }
                val root = JSONObject(body)
                val iiifUrl = root.optJSONObject("config")
                    ?.optString("iiif_url")
                    ?.takeIf { it.isNotBlank() }
                    ?.trimEnd('/')
                    ?: DEFAULT_IIIF_URL

                val dataArr = root.optJSONArray("data")
                val list = mutableListOf<ArticArtwork>()
                if (dataArr != null) {
                    for (i in 0 until dataArr.length()) {
                        val obj = dataArr.optJSONObject(i) ?: continue
                        val imageId = obj.optString("image_id").takeIf {
                            it.isNotBlank() && it != "null"
                        } ?: continue
                        val id = obj.optInt("id", -1)
                        if (id < 0) continue
                        val title = obj.optString("title").takeIf {
                            it.isNotBlank() && it != "null"
                        } ?: "Untitled"
                        val artist = obj.optString("artist_display")
                            .takeIf { it.isNotBlank() && it != "null" }
                            ?.lineSequence()
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        list.add(
                            ArticArtwork(
                                id = id,
                                title = title,
                                artistDisplay = artist,
                                imageId = imageId,
                                thumbnailUrl = "$iiifUrl/$imageId/full/300,/0/default.jpg",
                                fullImageUrl = "$iiifUrl/$imageId/full/1200,/0/default.jpg",
                                muralImageUrl = "$iiifUrl/$imageId/full/2400,/0/default.jpg",
                            ),
                        )
                    }
                }
                searchCache.put(cacheKey, list)
                list
            } finally {
                conn.disconnect()
            }
        }.recoverCatching { err ->
            throw when (err) {
                is SocketTimeoutException -> RuntimeException("网络超时", err)
                else -> err
            }
        }
    }

    suspend fun loadThumbnail(url: String): Bitmap? = withContext(Dispatchers.IO) {
        thumbnailCache.get(url)?.let { return@withContext it }
        val bmp = downloadBitmap(url).getOrNull() ?: return@withContext null
        thumbnailCache.put(url, bmp)
        bmp
    }

    suspend fun downloadBitmap(url: String): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", "image/*")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("图片加载失败 (HTTP $code)")
                }
                val bytes = conn.inputStream.use { it.readBytes() }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: error("无法解码图片")
            } finally {
                conn.disconnect()
            }
        }.recoverCatching { err ->
            throw when (err) {
                is SocketTimeoutException -> RuntimeException("图片下载超时", err)
                else -> err
            }
        }
    }
}

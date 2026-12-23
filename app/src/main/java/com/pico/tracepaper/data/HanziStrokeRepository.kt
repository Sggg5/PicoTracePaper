package com.pico.tracepaper.data

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class HanziStrokeData(
    val character: Char,
    val strokes: List<String>,
    val medians: List<List<Pair<Float, Float>>>,
)

object HanziStrokeRepository {
    private const val CDN_BASE = "https://cdn.jsdelivr.net/npm/hanzi-writer-data@latest"
    private const val CONNECT_TIMEOUT_MS = 6000
    private const val READ_TIMEOUT_MS = 8000
    private const val FAILED_COOLDOWN_MS = 30_000L
    private const val USER_AGENT = "PicoTracePaper/1.0 (Android; PICO Spatial)"

    private val memoryCache = LruCache<Char, HanziStrokeData>(128)
    // Short cooldown (30s) instead of permanent failure lock so transient outages recover automatically
    private val failedTimestamps = HashMap<Char, Long>()

    @Volatile
    private var diskCacheDir: File? = null

    fun init(context: Context) {
        diskCacheDir = File(context.applicationContext.cacheDir, "hanzi_strokes").apply {
            if (!exists()) mkdirs()
        }
    }

    fun isCjkIdeograph(ch: Char): Boolean {
        val code = ch.code
        return code in 0x4E00..0x9FFF || // CJK Unified Ideographs
            code in 0x3400..0x4DBF ||    // Extension A
            code in 0xF900..0xFAFF       // Compatibility Ideographs
    }

    fun getCached(ch: Char): HanziStrokeData? = memoryCache.get(ch)

    suspend fun getStrokeData(ch: Char): HanziStrokeData? = withContext(Dispatchers.IO) {
        if (!isCjkIdeograph(ch)) return@withContext null

        memoryCache.get(ch)?.let { return@withContext it }

        val cacheFile = diskCacheDir?.let { File(it, "${ch.code.toString(16)}.json") }
        if (cacheFile != null && cacheFile.exists() && cacheFile.length() > 0L) {
            val fromDisk = runCatching {
                parseJson(ch, cacheFile.readText(Charsets.UTF_8))
            }.getOrNull()
            if (fromDisk != null) {
                memoryCache.put(ch, fromDisk)
                return@withContext fromDisk
            }
        }

        val now = System.currentTimeMillis()
        synchronized(failedTimestamps) {
            val lastFail = failedTimestamps[ch]
            if (lastFail != null) {
                if (now - lastFail < FAILED_COOLDOWN_MS) {
                    return@withContext null
                } else {
                    failedTimestamps.remove(ch)
                }
            }
        }

        val fetchedJson = fetchJson(ch) ?: run {
            synchronized(failedTimestamps) { failedTimestamps[ch] = System.currentTimeMillis() }
            return@withContext null
        }

        val parsed = runCatching { parseJson(ch, fetchedJson) }.getOrNull() ?: run {
            synchronized(failedTimestamps) { failedTimestamps[ch] = System.currentTimeMillis() }
            return@withContext null
        }
        synchronized(failedTimestamps) { failedTimestamps.remove(ch) }
        memoryCache.put(ch, parsed)
        if (cacheFile != null) {
            runCatching { cacheFile.writeText(fetchedJson, Charsets.UTF_8) }
        }
        parsed
    }

    suspend fun fetchForText(text: String, maxUnique: Int = 30): Map<Char, HanziStrokeData> {
        val uniqueCjk = text.asSequence()
            .filter { isCjkIdeograph(it) }
            .distinct()
            .take(maxUnique)
            .toList()
        val result = LinkedHashMap<Char, HanziStrokeData>()
        for (ch in uniqueCjk) {
            val data = getStrokeData(ch)
            if (data != null) {
                result[ch] = data
            }
        }
        return result
    }

    private fun fetchJson(ch: Char): String? {
        return runCatching {
            val encoded = URLEncoder.encode(ch.toString(), "UTF-8")
            val url = "$CDN_BASE/$encoded.json"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use {
                    it.readText()
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun parseJson(ch: Char, raw: String): HanziStrokeData? {
        val obj = JSONObject(raw)
        val strokesArr = obj.optJSONArray("strokes") ?: return null
        val mediansArr = obj.optJSONArray("medians") ?: return null

        val strokes = ArrayList<String>(strokesArr.length())
        for (i in 0 until strokesArr.length()) {
            val s = strokesArr.optString(i)
            if (s.isNotBlank()) strokes.add(s)
        }
        if (strokes.isEmpty()) return null

        val medians = ArrayList<List<Pair<Float, Float>>>(mediansArr.length())
        for (i in 0 until mediansArr.length()) {
            val ptsArr = mediansArr.optJSONArray(i)
            if (ptsArr == null) {
                medians.add(emptyList())
                continue
            }
            val pts = ArrayList<Pair<Float, Float>>(ptsArr.length())
            for (j in 0 until ptsArr.length()) {
                val p = ptsArr.optJSONArray(j) ?: continue
                if (p.length() >= 2) {
                    pts.add(p.optDouble(0, 0.0).toFloat() to p.optDouble(1, 0.0).toFloat())
                }
            }
            medians.add(pts)
        }
        return HanziStrokeData(ch, strokes, medians)
    }
}

package com.mewori.app.core.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

data class LinkPreviewData(
    val url: String,
    val siteName: String,
    val title: String,
    val description: String? = null,
    val imageBitmap: Bitmap? = null,
)

object LinkPreviewFetcher {

    private val urlRegex = Regex("""https?://[^\s<>"'\)\]]+""", RegexOption.IGNORE_CASE)
    private val cache = ConcurrentHashMap<String, LinkPreviewData>()

    fun extractUrls(text: String, maxCount: Int = 3): List<String> {
        if (text.isBlank()) return emptyList()
        return urlRegex.findAll(text)
            .map { it.value.trimEnd('.', ',', ';', '!', '?') }
            .distinct()
            .take(maxCount)
            .toList()
    }

    suspend fun fetchPreview(
        url: String,
        allowNetwork: Boolean,
    ): LinkPreviewData {
        val host = runCatching { Uri.parse(url).host.orEmpty().removePrefix("www.") }
            .getOrDefault("")
            .ifBlank { url }
        val fallback = LinkPreviewData(
            url = url,
            siteName = host,
            title = host,
            description = url,
        )
        if (!allowNetwork) return fallback
        cache[url]?.let { return it }

        val fetched = withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4500
                    readTimeout = 4500
                    instanceFollowRedirects = true
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Mewori/1.0",
                    )
                }
                val html = try {
                    if (connection.responseCode !in 200..299) return@runCatching fallback
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val sb = StringBuilder()
                    val buffer = CharArray(4096)
                    var total = 0
                    while (total < 65_536) {
                        val read = reader.read(buffer)
                        if (read <= 0) break
                        sb.append(buffer, 0, read)
                        total += read
                    }
                    sb.toString()
                } finally {
                    connection.disconnect()
                }

                val ogSite = extractMetaContent(html, "og:site_name")
                val ogTitle = extractMetaContent(html, "og:title")
                    ?: extractHtmlTitle(html)
                val ogDesc = extractMetaContent(html, "og:description")
                    ?: extractMetaName(html, "description")
                val ogImage = extractMetaContent(html, "og:image")
                    ?.let { resolveUrl(url, it) }

                val bitmap = ogImage?.let { downloadPreviewBitmap(it) }

                LinkPreviewData(
                    url = url,
                    siteName = (ogSite ?: host).trim(),
                    title = (ogTitle ?: host).trim(),
                    description = ogDesc?.trim()?.takeIf { it.isNotBlank() },
                    imageBitmap = bitmap,
                )
            }.getOrDefault(fallback)
        }

        cache[url] = fetched
        return fetched
    }

    private fun extractMetaContent(html: String, property: String): String? {
        val patterns = listOf(
            Regex("""<meta[^>]+property=["']$property["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']$property["']""", RegexOption.IGNORE_CASE),
        )
        for (regex in patterns) {
            val match = regex.find(html)?.groupValues?.getOrNull(1)
            if (!match.isNullOrBlank()) return decodeHtmlEntities(match)
        }
        return null
    }

    private fun extractMetaName(html: String, name: String): String? {
        val patterns = listOf(
            Regex("""<meta[^>]+name=["']$name["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+name=["']$name["']""", RegexOption.IGNORE_CASE),
        )
        for (regex in patterns) {
            val match = regex.find(html)?.groupValues?.getOrNull(1)
            if (!match.isNullOrBlank()) return decodeHtmlEntities(match)
        }
        return null
    }

    private fun extractHtmlTitle(html: String): String? {
        val match = Regex("""<title[^>]*>([^<]+)</title>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
        return match?.let { decodeHtmlEntities(it) }
    }

    private fun resolveUrl(baseUrl: String, candidate: String): String {
        return runCatching { URL(URL(baseUrl), candidate).toString() }.getOrDefault(candidate)
    }

    private fun downloadPreviewBitmap(imageUrl: String): Bitmap? {
        return runCatching {
            val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4500
                readTimeout = 4500
                instanceFollowRedirects = true
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val bytes = conn.inputStream.readBytes()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while ((bounds.outWidth / sample) > 720 || (bounds.outHeight / sample) > 720) {
                    sample *= 2
                }
                BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun decodeHtmlEntities(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&#x27;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}

package com.vibecomics.app.data

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Small HTTP helper with a "smart relay" chain. It tries the direct request first.
 * If that fails (blocked, timed out or a Cloudflare challenge page comes back) it retries
 * through the user's own proxy (optional) and a few public relay services. This lets online
 * sources and translation work without the user turning on a VPN.
 */
object Net {
    const val DEFAULT_UA = "VibeComics/2.0 (Android)"
    const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"

    /** Public relays are used only when the direct request fails. */
    @Volatile
    var useRelay: Boolean = true

    /** Optional user proxy. Either a prefix ("https://my.proxy/?url=") or a template with {url}. */
    @Volatile
    var customProxy: String = ""

    private class Relay(val template: String, val encodeUrl: Boolean = true, val prefix: Boolean = false)

    private val RELAYS = listOf(
        Relay("https://api.allorigins.win/raw?url={url}"),
        Relay("https://api.codetabs.com/v1/proxy?quest={url}"),
        // Jina Reader fetches the URL on its server and wraps text/JSON in a small markdown header.
        Relay("https://r.jina.ai/", encodeUrl = false, prefix = true),
    )

    fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun viaTemplate(template: String, url: String): String {
        val encoded = encode(url)
        return if (template.contains("{url}")) template.replace("{url}", encoded)
        else if (template.endsWith("=")) template + encoded
        else template + encoded
    }

    private fun proxyUrl(template: String, url: String): String = viaTemplate(template, url)

    private fun relayUrl(relay: Relay, url: String): String =
        if (relay.prefix) relay.template + url
        else if (relay.encodeUrl) viaTemplate(relay.template, url)
        else relay.template + url

    private fun unwrapRelay(bytes: ByteArray, relay: Relay): ByteArray {
        if (!relay.prefix) return bytes
        // r.jina.ai returns: "Title: ...\n\nURL Source: ...\n\nMarkdown Content:\n<body>"
        val text = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull() ?: return bytes
        val marker = "Markdown Content:"
        val start = text.indexOf(marker)
        val body = if (start >= 0) text.substring(start + marker.length).trim() else text
        return body.toByteArray(Charsets.UTF_8)
    }

    fun fetchText(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 15_000,
        allowRelay: Boolean = true,
    ): String? = fetchBytes(url, headers, timeoutMs, allowRelay)?.toString(Charsets.UTF_8)

    fun fetchBytes(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 15_000,
        allowRelay: Boolean = true,
    ): ByteArray? {
        direct(url, headers, timeoutMs)?.let { return it }
        if (!allowRelay) return null
        return fetchBytesViaRelays(url, headers, timeoutMs)
    }

    /** Small JSON POST helper used by the optional AI translator (direct connection only). */
    fun postJson(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 30_000,
    ): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = timeoutMs
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", DEFAULT_UA)
                setRequestProperty("Accept", "application/json")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) return null
            conn.inputStream.use { it.readBytes() }.toString(Charsets.UTF_8)
        } catch (e: Exception) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    /** Direct request plus custom proxy and public relays, skipping the extra direct attempt. */
    fun fetchBytesViaRelays(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 12_000,
    ): ByteArray? {
        val custom = customProxy.trim()
        if (custom.isNotEmpty()) {
            relayOnce(custom, url, headers, timeoutMs, Relay(custom))?.let { return it }
        }
        if (useRelay) {
            for (relay in RELAYS) {
                relayOnce(relay.template, url, headers, timeoutMs, relay)?.let { return it }
            }
        }
        return null
    }

    fun fetchTextViaRelays(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 12_000,
    ): String? = fetchBytesViaRelays(url, headers, timeoutMs)?.toString(Charsets.UTF_8)

    private fun relayOnce(
        template: String,
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int,
        relay: Relay,
    ): ByteArray? {
        val proxied = if (relay.prefix && template == relay.template) relayUrl(relay, url)
        else viaTemplate(template, url)
        val body = direct(proxied, headers, timeoutMs) ?: return null
        return unwrapRelay(body, relay)
    }

    /** Races the direct URL, the custom proxy and all relays in parallel; returns the first body. */
    suspend fun fetchFast(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 8_000,
        accept: (String) -> Boolean = { it.isNotBlank() },
    ): String? = coroutineScope {
        val candidates = ArrayList<Pair<String, Relay?>>()
        candidates.add(url to null)
        val custom = customProxy.trim()
        if (custom.isNotEmpty()) candidates.add(viaTemplate(custom, url) to Relay(custom))
        if (useRelay) {
            for (relay in RELAYS) candidates.add(relayUrl(relay, url) to relay)
        }
        val answer = CompletableDeferred<String>()
        val jobs = candidates.map { (candidate, relay) ->
            launch(Dispatchers.IO) {
                if (answer.isCompleted) return@launch
                val raw = runCatching { direct(candidate, headers, timeoutMs) }.getOrNull() ?: return@launch
                val body = if (relay != null) unwrapRelay(raw, relay) else raw
                val text = runCatching { body.toString(Charsets.UTF_8) }.getOrNull() ?: return@launch
                if (accept(text)) answer.complete(text)
            }
        }
        val out = withTimeoutOrNull(timeoutMs + 1500L) { runCatching { answer.await() }.getOrNull() }
        jobs.forEach { it.cancel() }
        out
    }

    /**
     * Fast, resilient GET for APIs (JSON): tries the direct host first with a short timeout,
     * then races the custom proxy and every public relay in parallel. [accept] rejects error
     * pages, Cloudflare challenges and non-JSON bodies so the first usable answer wins.
     */
    suspend fun fetchReliable(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 10_000,
        accept: (String) -> Boolean = { it.isNotBlank() },
    ): String? {
        direct(url, headers, timeoutMs.coerceAtMost(6_000))?.let { bytes ->
            val text = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull()
            if (text != null && accept(text)) return text
        }
        val candidates = ArrayList<Pair<String, Relay>>()
        val custom = customProxy.trim()
        if (custom.isNotEmpty()) candidates.add(viaTemplate(custom, url) to Relay(custom))
        if (useRelay) {
            for (relay in RELAYS) candidates.add(relayUrl(relay, url) to relay)
        }
        if (candidates.isEmpty()) return null
        return coroutineScope {
            val answer = CompletableDeferred<String>()
            val jobs = candidates.map { (candidate, relay) ->
                launch(Dispatchers.IO) {
                    if (answer.isCompleted) return@launch
                    val raw = runCatching { direct(candidate, headers, timeoutMs) }.getOrNull() ?: return@launch
                    val body = unwrapRelay(raw, relay)
                    val text = runCatching { body.toString(Charsets.UTF_8) }.getOrNull() ?: return@launch
                    if (accept(text)) answer.complete(text)
                }
            }
            val out = withTimeoutOrNull(timeoutMs.toLong() + 1_000L) { runCatching { answer.await() }.getOrNull() }
            jobs.forEach { it.cancel() }
            out
        }
    }

    /** Image download with CDN host rotation (nhentai image/thumbnail servers). */
    fun fetchImageBytes(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 25_000,
    ): ByteArray? {
        val candidates = arrayListOf(url)
        rotationHosts(url)?.forEach { alt -> if (alt != url) candidates.add(alt) }
        for (candidate in candidates) {
            direct(candidate, headers, timeoutMs)?.let { if (looksLikeBinary(it)) return it }
        }
        val custom = customProxy.trim()
        if (custom.isNotEmpty()) {
            relayOnce(custom, url, headers, 15_000, Relay(custom))?.let { if (looksLikeBinary(it)) return it }
        }
        if (!useRelay) return null
        // Text relays (Jina) wrap their body, so images only use the raw binary relays.
        for (relay in RELAYS) {
            if (relay.prefix) continue
            relayOnce(relay.template, url, headers, 15_000, relay)?.let { if (looksLikeBinary(it)) return it }
        }
        return null
    }

    /** Rejects HTML / JSON error pages returned by a relay instead of real image bytes. */
    fun looksLikeBinary(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        var i = 0
        while (i < minOf(bytes.size, 8) && (bytes[i] == ' '.code.toByte() || bytes[i] == '\n'.code.toByte() || bytes[i] == '\r'.code.toByte() || bytes[i] == '\t'.code.toByte())) i++
        if (i >= bytes.size) return false
        val c = bytes[i].toInt().toChar()
        return c != '<' && c != '{' && c != '['
    }

    private fun rotationHosts(url: String): List<String>? {
        return try {
            val u = URL(url)
            val host = u.host
            val ports = u.port
            val hosts = when {
                host.endsWith("nhentai.net") && host.startsWith("i") ->
                    listOf("i.nhentai.net", "i1.nhentai.net", "i2.nhentai.net", "i3.nhentai.net", "i4.nhentai.net")
                host.endsWith("nhentai.net") && host.startsWith("t") ->
                    listOf("t.nhentai.net", "t1.nhentai.net", "t2.nhentai.net", "t3.nhentai.net", "t4.nhentai.net")
                host == "uploads.mangadex.org" -> listOf(host)
                else -> null
            } ?: return null
            hosts.map { h ->
                val portPart = if (ports > 0) ":$ports" else ""
                "${u.protocol}://$h$portPart${u.file}"
            }
        } catch (e: Exception) {
            null
        }
    }

    /** One HTTP GET with redirects. Rejects Cloudflare challenge HTML and empty bodies. */
    private fun direct(url: String, headers: Map<String, String>, timeoutMs: Int): ByteArray? {
        var current = url
        var redirects = 0
        while (redirects <= 4) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    connectTimeout = timeoutMs.coerceAtMost(6_000)
                    readTimeout = timeoutMs
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", headers["User-Agent"] ?: DEFAULT_UA)
                    setRequestProperty("Accept", headers["Accept"] ?: "*/*")
                    headers.forEach { (k, v) -> if (k != "User-Agent" && k != "Accept") setRequestProperty(k, v) }
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                    if (loc.isNullOrBlank()) return null
                    current = if (loc.startsWith("http", ignoreCase = true)) loc
                    else URL(URL(current), loc).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) return null
                val expectedLength = if (conn.contentEncoding == null) conn.contentLengthLong else -1L
                val bytes = conn.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(32 * 1024)
                    var total = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > 32 * 1024 * 1024) return null
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                }
                if (bytes.isEmpty()) return null
                if (expectedLength > 0L && bytes.size.toLong() < expectedLength) return null
                if (looksLikeBlockPage(bytes)) return null
                return bytes
            } catch (e: Exception) {
                return null
            } finally {
                runCatching { conn?.disconnect() }
            }
        }
        return null
    }

    /** True for Cloudflare's "Just a moment" HTML challenge that some relays pass through. */
    fun looksLikeBlockPage(bytes: ByteArray): Boolean {
        val n = minOf(bytes.size, 600)
        if (n < 8) return false
        val head = String(bytes, 0, n, Charsets.UTF_8).trimStart().lowercase()
        if (!head.startsWith("<")) return false
        return head.contains("just a moment") ||
            head.contains("cf-browser-verification") ||
            head.contains("attention required") ||
            head.contains("challenge-platform") ||
            head.contains("cf-chl") ||
            head.contains("browser verification") ||
            head.contains("checking your browser") ||
            head.contains("enable javascript and cookies") ||
            head.startsWith("<!doctype html") && head.contains("cloudflare")
    }
}

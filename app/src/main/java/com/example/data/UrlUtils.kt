package com.example.data

import android.net.Uri
import android.util.Patterns
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object UrlUtils {

    fun extractDomain(url: String): String {
        if (url.isBlank()) return ""
        return try {
            val uri = Uri.parse(if (url.contains("://")) url else "https://$url")
            (uri.host ?: url).removePrefix("www.")
        } catch (_: Exception) {
            url
        }
    }

    fun looksLikeUrl(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.contains(" ")) return false
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) return true
        if (Patterns.WEB_URL.matcher(trimmed).matches()) return true
        return trimmed.contains(".") && trimmed.length >= 4 && !trimmed.startsWith(".") && !trimmed.endsWith(".")
    }

    fun resolveInputToUrl(input: String, engine: SearchEngine, httpsOnly: Boolean): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("https://", ignoreCase = true)) return trimmed
        if (trimmed.startsWith("http://", ignoreCase = true)) {
            return if (httpsOnly) trimmed.replaceFirst("http://", "https://", ignoreCase = true) else trimmed
        }
        if (looksLikeUrl(trimmed)) {
            return "https://$trimmed"
        }
        val encoded = try {
            URLEncoder.encode(trimmed, StandardCharsets.UTF_8.toString())
        } catch (_: Exception) {
            Uri.encode(trimmed)
        }
        return engine.searchUrlTemplate.replace("%s", encoded)
    }

    fun displayUrl(url: String): String {
        if (url.isBlank()) return ""
        return url
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .trimEnd('/')
    }

    fun initialsFor(title: String, domain: String): String {
        val source = when {
            domain.isNotBlank() -> domain
            title.isNotBlank() -> title
            else -> "V"
        }
        val parts = source.split(".", "-", " ").filter { it.isNotBlank() }
        return when {
            parts.size >= 2 && parts[0].length <= 2 -> parts[0].uppercase()
            parts.isNotEmpty() -> parts[0].take(2).uppercase()
            else -> source.take(2).uppercase()
        }
    }

    fun isDefaultSearchEngineDomain(domain: String): Boolean {
        val d = domain.lowercase().removePrefix("www.")
        if (d.isBlank()) return false
        return d == "google.com" ||
            d.startsWith("google.com.") ||
            d.startsWith("google.") ||
            d == "duckduckgo.com" ||
            d.endsWith(".duckduckgo.com") ||
            d == "startpage.com" ||
            d.endsWith(".startpage.com") ||
            d == "ecosia.org" ||
            d.endsWith(".ecosia.org")
    }

    fun isSearchEnginePage(url: String, domain: String, title: String): Boolean {
        val resolvedDomain = domain.ifBlank { extractDomain(url) }.lowercase().removePrefix("www.")
        if (isDefaultSearchEngineDomain(resolvedDomain)) return true
        val t = title.trim().lowercase()
        return t == "google" ||
            t == "google search" ||
            t == "pesquisa google" ||
            t == "duckduckgo" ||
            t == "startpage" ||
            t == "ecosia" ||
            t.endsWith(" - google search") ||
            t.endsWith(" - pesquisa google") ||
            t.endsWith(" at duckduckgo") ||
            t.endsWith(" - ecosia")
    }

    fun extractSearchQuery(url: String): String? {
        if (url.isBlank()) return null
        return try {
            val uri = Uri.parse(url)
            val host = (uri.host ?: "").lowercase().removePrefix("www.")
            if (!isDefaultSearchEngineDomain(host)) return null
            (uri.getQueryParameter("q") ?: uri.getQueryParameter("query"))?.trim()?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale("pt", "BR"), "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(java.util.Locale("pt", "BR"), "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(java.util.Locale("pt", "BR"), "%.1f GB", gb)
    }
}

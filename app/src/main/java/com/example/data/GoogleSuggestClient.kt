package com.example.data

import android.util.LruCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Fetches live Google search suggestions using a pooled OkHttpClient with instant
 * cancellation when the user keeps typing and a small in-memory LRU cache.
 */
object GoogleSuggestClient {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2500L, TimeUnit.MILLISECONDS)
            .readTimeout(2500L, TimeUnit.MILLISECONDS)
            .callTimeout(3500L, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val cache = LruCache<String, List<String>>(48)

    suspend fun fetchSuggestions(query: String, maxResults: Int = 6): List<String> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext emptyList()

            val cacheKey = "${trimmed.lowercase()}|$maxResults"
            synchronized(cache) { cache.get(cacheKey) }?.let { cached ->
                return@withContext cached
            }

            try {
                val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.toString())
                val endpoint = "https://suggestqueries.google.com/complete/search?client=firefox&hl=pt-BR&q=$encoded"
                val request = Request.Builder()
                    .url(endpoint)
                    .get()
                    .header("Accept", "application/json")
                    .build()

                val body = awaitBody(client.newCall(request))
                if (body.isNullOrBlank()) return@withContext emptyList()

                val root = JSONArray(body)
                if (root.length() < 2) return@withContext emptyList()
                val items = root.optJSONArray(1) ?: return@withContext emptyList()

                val suggestions = ArrayList<String>(maxResults)
                for (i in 0 until items.length()) {
                    val value = items.optString(i).trim()
                    if (value.isNotEmpty() && !value.equals(trimmed, ignoreCase = true)) {
                        suggestions.add(value)
                    }
                    if (suggestions.size >= maxResults) break
                }
                if (suggestions.isNotEmpty()) {
                    synchronized(cache) { cache.put(cacheKey, suggestions) }
                }
                suggestions
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                emptyList()
            }
        }

    private suspend fun awaitBody(call: Call): String? = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation {
            runCatching { call.cancel() }
        }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resume(null)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    if (!cont.isActive) return
                    if (!res.isSuccessful) {
                        cont.resume(null)
                        return
                    }
                    val text = runCatching { res.body?.string() }.getOrNull()
                    cont.resume(text)
                }
            }
        })
    }
}

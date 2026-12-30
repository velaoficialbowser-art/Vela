package com.example.data

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.util.concurrent.TimeUnit

data class AdBlockUpdateResult(
    val success: Boolean,
    val totalRules: Int,
    val updatedAtMs: Long,
    val errorMessage: String? = null
)

/**
 * Compact, high-speed network filter engine compatible with EasyList & EasyPrivacy rules.
 *
 * Design priorities:
 * - Zero CSS-hiding simulation: blocks ad/tracker/pop-up requests BEFORE loading inside WebViewClient.shouldInterceptRequest.
 * - Zero locks on Chromium's IO thread via immutable snapshot swap (@Volatile).
 * - Low memory footprint: drops cosmetic (##) rules during streaming parse and stores compiled network rules on disk.
 * - Essential site functionality protection: never blocks main-frame HTML navigation, first-party resources, or allowlisted media CDNs.
 */
object AdBlockEngine {

    const val EASYLIST_URL = "https://easylist.to/easylist/easylist.txt"
    const val EASYPRIVACY_URL = "https://easylist.to/easylist/easyprivacy.txt"

    const val AUTO_UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24 hours
    private const val MAX_RULES_PER_LIST = 24_000
    private const val COMPILED_DIR = "adblock"
    private const val EASYLIST_FILE = "easylist_net.txt"
    private const val EASYPRIVACY_FILE = "easyprivacy_net.txt"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private data class PathRule(
        val pattern: String,
        val thirdPartyOnly: Boolean,
        val anchorHost: String? = null,
        val isPopupRule: Boolean = false
    )

    private class CompiledFilterSet(
        val blockDomains: HashSet<String>,
        val exceptionDomains: HashSet<String>,
        val blockPathByToken: HashMap<String, ArrayList<PathRule>>,
        val exceptionPathByToken: HashMap<String, ArrayList<PathRule>>,
        val popupBlockDomains: HashSet<String>,
        val totalRules: Int
    )

    @Volatile
    private var activeSnapshot: CompiledFilterSet = buildStarterSnapshot()

    @Volatile
    private var initialized = false

    val currentRuleCount: Int
        get() = activeSnapshot.totalRules

    /**
     * Essential infrastructure / video / font / auth hosts that must not be blindly host-blocked.
     * Specific ad paths (e.g., /pagead/) on these hosts are still evaluated separately if needed.
     */
    private val protectedVideoAndCdnHosts = setOf(
        "googlevideo.com",
        "ytimg.com",
        "youtube.com",
        "youtube-nocookie.com",
        "youtu.be",
        "gstatic.com",
        "fonts.googleapis.com",
        "fonts.gstatic.com",
        "vimeocdn.com",
        "vimeo.com",
        "cdnjs.cloudflare.com",
        "cdn.jsdelivr.net",
        "unpkg.com",
        "stripe.com",
        "js.stripe.com",
        "paypal.com",
        "recaptcha.net",
        "hcaptcha.com",
        "challenges.cloudflare.com",
        "accounts.google.com",
        "appleid.apple.com",
        "githubassets.com"
    )

    /**
     * High-impact baseline EasyList + EasyPrivacy domains bundled so blocking works instantly on first launch,
     * even before the first online filter list refresh finishes.
     */
    private val starterBlockDomains = listOf(
        // Major ad networks & exchanges
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "googletagservices.com",
        "adservice.google.com",
        "adservice.google.com.br",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "ade.googlesyndication.com",
        "afs.googlesyndication.com",
        "amazon-adsystem.com",
        "adnxs.com",
        "rubiconproject.com",
        "pubmatic.com",
        "openx.net",
        "casalemedia.com",
        "smartadserver.com",
        "criteo.com",
        "criteo.net",
        "taboola.com",
        "outbrain.com",
        "teads.tv",
        "yieldlab.net",
        "adroll.com",
        "advertising.com",
        "indexww.com",
        "lijit.com",
        "sovrn.com",
        "media.net",
        "sharethrough.com",
        "33across.com",
        "triplelift.com",
        "bidswitch.net",
        "adform.net",
        "adsrvr.org",
        "rlcdn.com",
        "spotxchange.com",
        "tremorhub.com",
        "innovid.com",
        "flashtalking.com",
        "serving-sys.com",
        "mediamath.com",
        "mathtag.com",
        "turn.com",
        "stickyadstv.com",
        "contextweb.com",
        "adtech.de",
        "adtechus.com",
        "undertone.com",
        "yieldmo.com",
        "gumgum.com",
        "nativo.com",
        "mgid.com",
        "revcontent.com",
        "zedo.com",
        "infolinks.com",
        "buysellads.com",
        "carbonads.net",
        "monetize101.com",
        "seedtag.com",
        "kargo.com",
        "richaudience.com",
        "aniview.com",
        "exoclick.com",
        "trafficjunky.com",
        "juicyads.com",
        "adsterra.com",
        "hilltopads.com",
        "clickadu.com",
        "admaven.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "pushwoosh.com",
        "onesignal.com",
        "bannerflow.com",
        "bannersnack.com",
        "adcolony.com",
        "applovin.com",
        "unityads.unity3d.com",
        "vungle.com",
        "ironsrc.com",
        "chartboost.com",
        "mopub.com",
        "inmobi.com",
        "smaato.net",
        "verve.com",
        "magnite.com",
        "equativ.com",
        "freewheel.tv",
        "fwmrm.net",
        "connatix.com",
        "primis.tech",
        "playwire.com",
        "snigelweb.com",
        "ezoic.net",
        "ezodn.com",
        "mediavine.com",
        "adthrive.com",
        "raptive.com",
        "nitropay.com",
        "venatusmedia.com",
        "btloader.com",
        "adlightning.com",
        "geoedge.com",
        "confiant-integrations.net",
        // EasyPrivacy trackers & analytics
        "google-analytics.com",
        "googletagmanager.com",
        "analytics.google.com",
        "ssl.google-analytics.com",
        "app-measurement.com",
        "firebaseinstallations.googleapis.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "tr.facebook.com",
        "an.facebook.com",
        "analytics.tiktok.com",
        "ads.tiktok.com",
        "ads-twitter.com",
        "analytics.twitter.com",
        "static.ads-twitter.com",
        "snap.licdn.com",
        "px.ads.linkedin.com",
        "ads.linkedin.com",
        "bat.bing.com",
        "clarity.ms",
        "scorecardresearch.com",
        "quantserve.com",
        "quantcount.com",
        "hotjar.com",
        "static.hotjar.com",
        "script.hotjar.com",
        "mixpanel.com",
        "api.mixpanel.com",
        "cdn.mxpnl.com",
        "segment.io",
        "cdn.segment.com",
        "api.segment.io",
        "amplitude.com",
        "api.amplitude.com",
        "cdn.amplitude.com",
        "branch.io",
        "app.link",
        "adjust.com",
        "appsflyer.com",
        "kochava.com",
        "moatads.com",
        "adsafeprotected.com",
        "doubleverify.com",
        "integralads.com",
        "demdex.net",
        "omtrdc.net",
        "2o7.net",
        "adobedtm.com",
        "krxd.net",
        "bluekai.com",
        "crwdcntrl.net",
        "lotame.com",
        "liveramp.com",
        "pippio.com",
        "agkn.com",
        "exelator.com",
        "tapad.com",
        "drawbridge.com",
        "id5-sync.com",
        "c.bing.com",
        "newrelic.com",
        "nr-data.net",
        "bam.nr-data.net",
        "bugsnag.com",
        "fullstory.com",
        "mouseflow.com",
        "crazyegg.com",
        "luckyorange.com",
        "inspectlet.com",
        "sessioncam.com",
        "contentsquare.net",
        "heapanalytics.com",
        "chartbeat.com",
        "chartbeat.net",
        "ping.chartbeat.net",
        "parsely.com",
        "marfeel.com",
        "navegg.com",
        "tailtarget.com",
        "hands.com.br",
        "denakop.com",
        "uol.com.br.ads",
        "tm.uol.com.br",
        "bn.uol.com.br",
        "ads.globo.com",
        "pubads.g.doubleclick.net",
        "securepubads.g.doubleclick.net",
        "stats.g.doubleclick.net",
        "cm.g.doubleclick.net",
        "static.doubleclick.net",
        "googleads.g.doubleclick.net",
        "ad.doubleclick.net",
        "mediaplex.com",
        "serving-sys.com",
        "zemanta.com",
        "outbrainimg.com",
        "images.taboola.com",
        "cdn.taboola.com",
        "trc.taboola.com",
        "ads.yahoo.com",
        "analytics.yahoo.com",
        "gemini.yahoo.com",
        "beap.gemini.yahoo.com",
        "ads.pinterest.com",
        "ct.pinterest.com",
        "log.pinterest.com",
        "sc-static.net",
        "tr.snapchat.com",
        "ads.reddit.com",
        "events.redditmedia.com",
        "alb.reddit.com",
        "ad.mail.ru",
        "top-fwz1.mail.ru",
        "mc.yandex.ru",
        "an.yandex.ru"
    )

    private val starterPopupDomains = setOf(
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "clickadu.com",
        "admaven.com",
        "adsterra.com",
        "hilltopads.com",
        "exoclick.com",
        "trafficjunky.com",
        "juicyads.com",
        "go.oclasrv.com",
        "syndication.exdynsrv.com",
        "pushance.com",
        "onclkds.com",
        "deloton.com"
    )

    private val starterPathPatterns = listOf(
        "/pagead/",
        "/adserver/",
        "/adsense/",
        "/prebid",
        "/gpt.js",
        "/adsbygoogle.js",
        "/doubleclick/",
        "/banner_ad",
        "/popunder",
        "/popup_ad",
        "/adframe",
        "/ad_banner",
        "/track.js",
        "/pixel.gif",
        "/pixel.png",
        "/collect?v=2",
        "google-analytics.com/analytics.js",
        "googletagmanager.com/gtm.js"
    )

    suspend fun init(context: Context) {
        if (initialized) return
        withContext(Dispatchers.IO) {
            if (initialized) return@withContext
            initialized = true
            val loaded = loadCompiledListsFromDisk(context)
            if (loaded != null) {
                activeSnapshot = loaded
            }
        }
    }

    /**
     * Downloads EasyList and EasyPrivacy over HTTPS, strips cosmetic/CSS rules via streaming parse,
     * saves compact network rules on disk, and swaps the active in-memory snapshot atomically.
     */
    suspend fun updateFilterLists(context: Context): AdBlockUpdateResult = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, COMPILED_DIR).apply { mkdirs() }
        val easyListFile = File(dir, EASYLIST_FILE)
        val easyPrivacyFile = File(dir, EASYPRIVACY_FILE)

        val elOk = downloadAndCompileList(EASYLIST_URL, easyListFile)
        val epOk = downloadAndCompileList(EASYPRIVACY_URL, easyPrivacyFile)

        if (!elOk && !epOk) {
            return@withContext AdBlockUpdateResult(
                success = false,
                totalRules = activeSnapshot.totalRules,
                updatedAtMs = 0L,
                errorMessage = com.example.ui.i18n.VelaLang.tr(
                    "Não foi possível baixar as listas agora. Verifique sua conexão.",
                    "Could not download filter lists right now. Check your connection."
                )
            )
        }

        val snapshot = loadCompiledListsFromDisk(context) ?: buildStarterSnapshot()
        activeSnapshot = snapshot
        AdBlockUpdateResult(
            success = true,
            totalRules = snapshot.totalRules,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private fun downloadAndCompileList(url: String, outputFile: File): Boolean {
        val tempFile = File(outputFile.parentFile, "${outputFile.name}.tmp")
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "VelaBrowser/1.1 (Android)")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return false
                val body = response.body ?: return false
                var count = 0
                BufferedReader(body.charStream(), 16 * 1024).use { reader ->
                    BufferedWriter(FileWriter(tempFile), 16 * 1024).use { writer ->
                        var line = reader.readLine()
                        while (line != null && count < MAX_RULES_PER_LIST) {
                            val trimmed = line.trim()
                            if (isUsefulNetworkRule(trimmed)) {
                                writer.write(trimmed)
                                writer.newLine()
                                count++
                            }
                            line = reader.readLine()
                        }
                    }
                }
                if (count > 100) {
                    if (outputFile.exists()) outputFile.delete()
                    tempFile.renameTo(outputFile)
                } else {
                    tempFile.delete()
                    false
                }
            }
        } catch (_: Throwable) {
            runCatching { tempFile.delete() }
            false
        }
    }

    private fun isUsefulNetworkRule(raw: String): Boolean {
        if (raw.length < 5 || raw.length > 180) return false
        val first = raw[0]
        if (first == '!' || first == '[') return false
        // Skip cosmetic/CSS hiding rules — we block strictly at the network layer
        if (raw.contains("##") || raw.contains("#@#") || raw.contains("#?#") || raw.contains("#$#")) {
            return false
        }
        // Skip regex rules (/.../) to keep CPU usage ultra-low on IO thread
        if (first == '/' && raw.endsWith('/')) return false
        return true
    }

    private fun loadCompiledListsFromDisk(context: Context): CompiledFilterSet? {
        val dir = File(context.filesDir, COMPILED_DIR)
        val elFile = File(dir, EASYLIST_FILE)
        val epFile = File(dir, EASYPRIVACY_FILE)
        if (!elFile.exists() && !epFile.exists()) return null

        val builder = SnapshotBuilder()
        // Always retain baseline rules so critical ads/trackers are guaranteed blocked
        builder.addStarterRules()

        listOf(elFile, epFile).forEach { file ->
            if (file.exists()) {
                runCatching {
                    BufferedReader(FileReader(file), 16 * 1024).use { reader ->
                        var line = reader.readLine()
                        while (line != null) {
                            builder.parseRule(line)
                            line = reader.readLine()
                        }
                    }
                }
            }
        }
        return builder.build()
    }

    private fun buildStarterSnapshot(): CompiledFilterSet {
        return SnapshotBuilder().apply { addStarterRules() }.build()
    }

    private class SnapshotBuilder {
        private val blockDomains = HashSet<String>(16_384)
        private val exceptionDomains = HashSet<String>(512)
        private val blockPathByToken = HashMap<String, ArrayList<PathRule>>(2_048)
        private val exceptionPathByToken = HashMap<String, ArrayList<PathRule>>(256)
        private val popupBlockDomains = HashSet<String>(256)
        private var ruleCount = 0

        fun addStarterRules() {
            starterBlockDomains.forEach { domain ->
                if (blockDomains.add(domain)) ruleCount++
            }
            starterPopupDomains.forEach { domain ->
                popupBlockDomains.add(domain)
                if (blockDomains.add(domain)) ruleCount++
            }
            starterPathPatterns.forEach { pattern ->
                val token = extractIndexToken(pattern)
                if (token != null) {
                    blockPathByToken.getOrPut(token) { ArrayList() }.add(
                        PathRule(pattern = pattern, thirdPartyOnly = false)
                    )
                    ruleCount++
                }
            }
        }

        fun parseRule(rawLine: String) {
            var rule = rawLine.trim()
            if (rule.isEmpty()) return

            var isException = false
            if (rule.startsWith("@@")) {
                isException = true
                rule = rule.substring(2)
            }

            var thirdPartyOnly = false
            var isPopupRule = false
            val dollarIdx = rule.lastIndexOf('$')
            if (dollarIdx > 0) {
                val options = rule.substring(dollarIdx + 1).lowercase()
                rule = rule.substring(0, dollarIdx)
                if (options.contains("domain=") || options.contains("redirect") || options.contains("csp=") || options.contains("removeparam")) {
                    // Skip complex modifier rules to preserve legitimate page behavior & lookup speed
                    return
                }
                if (options.contains("third-party") || options.contains("3p")) {
                    thirdPartyOnly = true
                }
                if (options.contains("popup")) {
                    isPopupRule = true
                }
                if (options.contains("document") && !isException && !isPopupRule) {
                    // Avoid blocking full-page navigations unexpectedly
                    return
                }
            }

            if (rule.startsWith("||")) {
                var body = rule.substring(2).lowercase()
                if (body.endsWith("^")) {
                    body = body.dropLast(1)
                }
                if (!body.contains('/') && !body.contains('*') && !body.contains('?') && !body.contains('^')) {
                    if (isValidDomain(body)) {
                        if (isException) {
                            exceptionDomains.add(body)
                        } else {
                            blockDomains.add(body)
                            if (isPopupRule) popupBlockDomains.add(body)
                        }
                        ruleCount++
                    }
                    return
                }
                val slashIdx = body.indexOf('/')
                val anchorHost = if (slashIdx > 0) body.substring(0, slashIdx).takeIf { isValidDomain(it) } else null
                val cleanPattern = body.replace("^", "").replace("*", "")
                if (cleanPattern.length >= 8) {
                    val token = extractIndexToken(cleanPattern)
                    if (token != null) {
                        val map = if (isException) exceptionPathByToken else blockPathByToken
                        val bucket = map.getOrPut(token) { ArrayList() }
                        if (bucket.size < 24) {
                            bucket.add(
                                PathRule(
                                    pattern = cleanPattern,
                                    thirdPartyOnly = thirdPartyOnly,
                                    anchorHost = anchorHost,
                                    isPopupRule = isPopupRule
                                )
                            )
                            ruleCount++
                        }
                    }
                }
                return
            }

            // Simple path-based network rule (e.g., /adserver/*, /banner_ad.js)
            val clean = rule.lowercase().trimStart('|').trimEnd('|').replace("^", "").replace("*", "")
            if (clean.length >= 8 && !clean.contains(' ') && (clean.startsWith("/") || clean.contains("/ad"))) {
                val token = extractIndexToken(clean)
                if (token != null) {
                    val map = if (isException) exceptionPathByToken else blockPathByToken
                    val bucket = map.getOrPut(token) { ArrayList() }
                    if (bucket.size < 24) {
                        bucket.add(
                            PathRule(
                                pattern = clean,
                                thirdPartyOnly = thirdPartyOnly,
                                isPopupRule = isPopupRule
                            )
                        )
                        ruleCount++
                    }
                }
            }
        }

        fun build(): CompiledFilterSet = CompiledFilterSet(
            blockDomains = blockDomains,
            exceptionDomains = exceptionDomains,
            blockPathByToken = blockPathByToken,
            exceptionPathByToken = exceptionPathByToken,
            popupBlockDomains = popupBlockDomains,
            totalRules = ruleCount
        )
    }

    private fun extractIndexToken(pattern: String): String? {
        val separators = charArrayOf('/', '.', '-', '_', '?', '&', '=', ':', ';')
        var best: String? = null
        var start = 0
        val len = pattern.length
        for (i in 0..len) {
            if (i == len || separators.contains(pattern[i])) {
                val tokenLen = i - start
                if (tokenLen >= 4) {
                    val token = pattern.substring(start, i)
                    if (token != "http" && token != "https" && token != "www" && token != "com" && token != "html") {
                        if (best == null || token.length > best.length) {
                            best = token
                        }
                    }
                }
                start = i + 1
            }
        }
        return best
    }

    private fun isValidDomain(candidate: String): Boolean {
        if (candidate.length < 4 || candidate.length > 100) return false
        if (!candidate.contains('.')) return false
        if (candidate.startsWith('.') || candidate.endsWith('.')) return false
        for (c in candidate) {
            val ok = (c in 'a'..'z') || (c in '0'..'9') || c == '.' || c == '-'
            if (!ok) return false
        }
        return true
    }

    private fun matchesDomainSet(host: String, set: Set<String>): Boolean {
        var candidate = host
        while (true) {
            if (set.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot == candidate.lastIndex) return false
            candidate = candidate.substring(dot + 1)
        }
    }

    private fun isSameSite(hostA: String, hostB: String): Boolean {
        if (hostA == hostB) return true
        val rootA = extractRegistrableHint(hostA)
        val rootB = extractRegistrableHint(hostB)
        return rootA.isNotEmpty() && rootA == rootB
    }

    private fun extractRegistrableHint(host: String): String {
        val clean = host.trim().lowercase().removePrefix("www.")
        val parts = clean.split('.')
        if (parts.size <= 2) return clean
        val last = parts.last()
        val secondLast = parts[parts.size - 2]
        // Handle common multi-part ccTLDs like .com.br, .co.uk, .org.br
        val isTwoPartTld = last.length == 2 && (
            secondLast == "com" || secondLast == "co" || secondLast == "org" ||
                secondLast == "net" || secondLast == "gov" || secondLast == "edu"
            )
        return if (isTwoPartTld && parts.size >= 3) {
            "${parts[parts.size - 3]}.$secondLast.$last"
        } else {
            "$secondLast.$last"
        }
    }

    private fun matchesPathMap(
        lowerUrl: String,
        host: String,
        isThirdParty: Boolean,
        map: HashMap<String, ArrayList<PathRule>>
    ): Boolean {
        if (map.isEmpty()) return false
        val separators = charArrayOf('/', '.', '-', '_', '?', '&', '=', ':', ';')
        var start = 0
        val len = lowerUrl.length
        for (i in 0..len) {
            if (i == len || separators.contains(lowerUrl[i])) {
                if (i - start >= 4) {
                    val token = lowerUrl.substring(start, i)
                    val rules = map[token]
                    if (rules != null) {
                        for (j in 0 until rules.size) {
                            val rule = rules[j]
                            if (rule.thirdPartyOnly && !isThirdParty) continue
                            if (rule.anchorHost != null &&
                                host != rule.anchorHost &&
                                !host.endsWith(".${rule.anchorHost}")
                            ) continue
                            if (lowerUrl.contains(rule.pattern)) {
                                return true
                            }
                        }
                    }
                }
                start = i + 1
            }
        }
        return false
    }

    /**
     * Ultra-fast lock-free check invoked from WebViewClient.shouldInterceptRequest on Chromium's IO thread.
     */
    fun shouldBlock(
        requestUri: Uri?,
        pageHost: String?,
        isMainFrame: Boolean = false
    ): Boolean {
        if (requestUri == null || isMainFrame) return false
        val scheme = requestUri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        val host = requestUri.host?.lowercase() ?: return false

        val snapshot = activeSnapshot
        val lowerPage = pageHost?.lowercase().orEmpty()
        val isThirdParty = lowerPage.isNotEmpty() && !isSameSite(host, lowerPage)

        // Never break first-party essential resources on the same site
        if (lowerPage.isNotEmpty() && !isThirdParty) {
            val fullUrl = requestUri.toString().lowercase()
            return starterPathPatterns.any { p ->
                (p.startsWith("/pagead/") || p.startsWith("/adsense/") || p.startsWith("/adserver/") || p.startsWith("/doubleclick/")) &&
                    fullUrl.contains(p)
            }
        }

        // Check explicit EasyList/EasyPrivacy domain exceptions first
        if (matchesDomainSet(host, snapshot.exceptionDomains)) return false

        // Protect essential video/font/auth CDNs from broad host blocking
        val isProtectedCdn = matchesDomainSet(host, protectedVideoAndCdnHosts)

        // 1. O(labels) domain-level blocking
        if (!isProtectedCdn && matchesDomainSet(host, snapshot.blockDomains)) {
            return true
        }

        // 2. Token-indexed path rule matching (for third-party banners, trackers, scripts, and ad paths)
        val lowerUrl = requestUri.toString().lowercase()
        if (matchesPathMap(lowerUrl, host, isThirdParty, snapshot.exceptionPathByToken)) {
            return false
        }
        return matchesPathMap(lowerUrl, host, isThirdParty, snapshot.blockPathByToken)
    }

    /**
     * Evaluates whether a WebChromeClient.onCreateWindow pop-up target should be blocked.
     */
    fun shouldBlockPopup(targetUrl: String?, pageHost: String?): Boolean {
        if (targetUrl.isNullOrBlank()) return true
        val uri = runCatching { Uri.parse(targetUrl) }.getOrNull() ?: return true
        val host = uri.host?.lowercase() ?: return true
        val snapshot = activeSnapshot
        if (matchesDomainSet(host, snapshot.popupBlockDomains)) return true
        if (matchesDomainSet(host, snapshot.blockDomains)) return true
        if (!pageHost.isNullOrBlank() && !isSameSite(host, pageHost.lowercase())) {
            val lowerUrl = targetUrl.lowercase()
            return matchesPathMap(lowerUrl, host, true, snapshot.blockPathByToken)
        }
        return false
    }

    fun emptyBlockedResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
}

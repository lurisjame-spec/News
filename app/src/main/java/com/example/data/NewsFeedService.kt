package com.example.data

import android.content.Context
import android.text.Html
import android.util.Log
import android.util.Xml
import com.example.model.NewsArticle
import com.example.model.NewsSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.IOException
import java.io.StringReader
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

private const val TAG = "NewsFeedService"
private const val SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L

data class DiscoveredSource(
    val sourceId: String,
    val name: String,
    val websiteUrl: String,
    val feedUrl: String,
    val isHtmlWebsite: Boolean,
    val initialArticles: List<NewsArticle>
)

class NewsFeedService(context: Context) {

    private val appContext = context.applicationContext
    private val clients = getOrCreateClients(appContext)
    private val client: OkHttpClient get() = clients.mainClient
    private val probeClient: OkHttpClient get() = clients.probeClient
    private val noCacheClient: OkHttpClient get() = clients.noCacheClient
    private val fullArticleCache: ConcurrentHashMap<String, String> get() = sharedFullArticleCache
    private val myanmarTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Yangon")

    fun getCachedFullArticle(articleUrl: String): String? = fullArticleCache[articleUrl]

    fun clearHttpAndMemoryCaches() {
        fullArticleCache.clear()
        runCatching { client.cache?.evictAll() }
    }

    private data class SharedClients(
        val mainClient: OkHttpClient,
        val probeClient: OkHttpClient,
        val noCacheClient: OkHttpClient
    )

    companion object {
        private val clientLock = Any()

        @Volatile
        private var sharedClients: SharedClients? = null
        private val sharedFullArticleCache = ConcurrentHashMap<String, String>()

        private fun getOrCreateClients(appContext: Context): SharedClients {
            sharedClients?.let { return it }
            return synchronized(clientLock) {
                sharedClients?.let { return it }

                // Clean up older cache directories once before opening the single-owner cache
                runCatching { File(appContext.cacheDir, "news_http_cache_v2").deleteRecursively() }
                runCatching { File(appContext.cacheDir, "news_http_cache_v3").deleteRecursively() }

                val cacheDir = File(appContext.cacheDir, "news_http_cache_v4")
                val mainClient = OkHttpClient.Builder()
                    .cache(Cache(cacheDir, 16L * 1024L * 1024L))
                    .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
                    .connectTimeout(18, TimeUnit.SECONDS)
                    .readTimeout(24, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .build()

                val probeClient = mainClient.newBuilder()
                    .connectTimeout(6, TimeUnit.SECONDS)
                    .readTimeout(8, TimeUnit.SECONDS)
                    .build()

                val noCacheClient = mainClient.newBuilder()
                    .cache(null)
                    .build()

                SharedClients(mainClient, probeClient, noCacheClient).also {
                    sharedClients = it
                }
            }
        }
    }

    suspend fun discoverWebsiteFeed(
        rawUrl: String,
        customName: String?,
        category: com.example.model.NewsCategory
    ): DiscoveredSource = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeUrl(rawUrl)
        val uri = URI(normalizedUrl)
        val host = uri.host?.removePrefix("www.") ?: "News Source"
        val cutoffMillis = System.currentTimeMillis() - SEVEN_DAYS_MILLIS

        val knownFeed = resolveKnownFeed(normalizedUrl)
        if (knownFeed != null) {
            val sourceId = "custom_${knownFeed.hashCode()}_${System.currentTimeMillis()}"
            val name = customName?.takeIf { it.isNotBlank() } ?: formatHostName(host)
            val tempSource = NewsSource(
                id = sourceId,
                name = name,
                websiteUrl = normalizedUrl,
                feedUrl = knownFeed,
                category = category,
                isHtmlWebsite = false
            )
            val initial = fetchArticles(tempSource).filter { it.publishedEpochMillis >= cutoffMillis }
            return@withContext DiscoveredSource(
                sourceId = sourceId,
                name = name,
                websiteUrl = normalizedUrl,
                feedUrl = knownFeed,
                isHtmlWebsite = false,
                initialArticles = initial
            )
        }

        // Fetch entered URL once (fallback to http:// if https failed)
        var effectiveUrl = normalizedUrl
        var primaryBody = fetchText(effectiveUrl)
        if (primaryBody == null && effectiveUrl.startsWith("https://")) {
            val httpFallback = "http://" + effectiveUrl.removePrefix("https://")
            val httpBody = fetchText(httpFallback)
            if (httpBody != null) {
                effectiveUrl = httpFallback
                primaryBody = httpBody
            }
        }

        if (primaryBody == null) {
            throw IllegalArgumentException("ဝက်ဘ်ဆိုဒ်သို့ ချိတ်ဆက်၍မရပါ။ အင်တာနက် သို့မဟုတ် URL ကို စစ်ဆေးပါ။")
        }

        // Case 1: User directly pasted a valid RSS / Atom feed URL
        if (looksLikeXmlFeed(primaryBody)) {
            val title = extractFeedTitle(primaryBody)
            val name = customName?.takeIf { it.isNotBlank() }
                ?: title?.takeIf { it.isNotBlank() }
                ?: formatHostName(host)
            val sourceId = "custom_${effectiveUrl.hashCode()}_${System.currentTimeMillis()}"
            val tempSource = NewsSource(
                id = sourceId,
                name = name,
                websiteUrl = effectiveUrl,
                feedUrl = effectiveUrl,
                category = category,
                isHtmlWebsite = false
            )
            val parsed = parseXmlFeed(primaryBody, tempSource)
            return@withContext DiscoveredSource(
                sourceId = sourceId,
                name = name,
                websiteUrl = effectiveUrl,
                feedUrl = effectiveUrl,
                isHtmlWebsite = false,
                initialArticles = parsed.filter { it.publishedEpochMillis >= cutoffMillis }
            )
        }

        // Case 2: HTML Website — check <link rel="alternate"> and probe common RSS paths in parallel
        val htmlTitle = extractHtmlTitle(primaryBody)
        val displayName = customName?.takeIf { it.isNotBlank() }
            ?: htmlTitle?.takeIf { it.isNotBlank() }
            ?: formatHostName(host)

        val alternateHref = findAlternateFeedLink(primaryBody, effectiveUrl)
        val baseRoot = "${URI(effectiveUrl).scheme}://${URI(effectiveUrl).authority}"
        val rssCandidates = buildList {
            if (alternateHref != null) add(alternateHref)
            add(effectiveUrl.trimEnd('/') + "/feed")
            add("$baseRoot/feed")
            add("$baseRoot/rss.xml")
            add("$baseRoot/atom.xml")
        }.distinct()

        val probeResults = coroutineScope {
            rssCandidates.map { candidate ->
                async {
                    val xml = fetchTextWithClient(probeClient, candidate)
                    if (xml != null && looksLikeXmlFeed(xml)) candidate to xml else null
                }
            }.awaitAll().filterNotNull()
        }

        // Accept an RSS feed ONLY if it contains fresh articles within the last 7 days
        for ((feedUrl, xml) in probeResults) {
            val sourceId = "custom_${feedUrl.hashCode()}_${System.currentTimeMillis()}"
            val tempSource = NewsSource(
                id = sourceId,
                name = displayName,
                websiteUrl = effectiveUrl,
                feedUrl = feedUrl,
                category = category,
                isHtmlWebsite = false
            )
            val parsed = parseXmlFeed(xml, tempSource)
            val recent = parsed.filter { it.publishedEpochMillis >= cutoffMillis }
            if (recent.isNotEmpty()) {
                return@withContext DiscoveredSource(
                    sourceId = sourceId,
                    name = displayName,
                    websiteUrl = effectiveUrl,
                    feedUrl = feedUrl,
                    isHtmlWebsite = false,
                    initialArticles = recent
                )
            }
        }

        // Case 3: Website has no RSS or only stale RSS (e.g. elevenmyanmar.com) -> parse HTML directly!
        val sourceId = "custom_html_${effectiveUrl.hashCode()}_${System.currentTimeMillis()}"
        val htmlSource = NewsSource(
            id = sourceId,
            name = displayName,
            websiteUrl = effectiveUrl,
            feedUrl = effectiveUrl,
            category = category,
            isHtmlWebsite = true
        )
        var htmlArticles = parseHtmlNewsPage(primaryBody, effectiveUrl, htmlSource)
        if (htmlArticles.size < 4) {
            // Also check /news if root homepage had fewer articles
            val newsSubpage = "$baseRoot/news"
            if (!effectiveUrl.equals(newsSubpage, ignoreCase = true)) {
                val subHtml = fetchTextWithClient(probeClient, newsSubpage)
                if (subHtml != null) {
                    val subArticles = parseHtmlNewsPage(subHtml, newsSubpage, htmlSource)
                    htmlArticles = (htmlArticles + subArticles).distinctBy { it.articleUrl }
                }
            }
        }

        if (htmlArticles.isEmpty()) {
            throw IllegalArgumentException("ဤဝက်ဘ်ဆိုဒ်မှ သတင်းခေါင်းစဉ်များ ရှာမတွေ့ပါ။")
        }

        DiscoveredSource(
            sourceId = sourceId,
            name = displayName,
            websiteUrl = effectiveUrl,
            feedUrl = effectiveUrl,
            isHtmlWebsite = true,
            initialArticles = htmlArticles.filter { it.publishedEpochMillis >= cutoffMillis }
        )
    }

    suspend fun fetchArticles(source: NewsSource): List<NewsArticle> = withContext(Dispatchers.IO) {
        val raw = fetchText(source.feedUrl) ?: return@withContext emptyList()
        if (!source.isHtmlWebsite && looksLikeXmlFeed(raw)) {
            parseXmlFeed(raw, source)
        } else {
            parseHtmlNewsPage(raw, source.feedUrl, source)
        }
    }

    /**
     * Strictly extracts ONLY the real article body container from the webpage.
     * Supports standard news portals, WordPress, BBC, DVB, RFA, Myanmar Now, and Drupal sites (e.g. Eleven Myanmar).
     */
    suspend fun fetchFullArticleParagraphs(articleUrl: String): String? =
        withContext(Dispatchers.IO) {
            fullArticleCache[articleUrl]?.let { return@withContext it }

            val html = fetchText(articleUrl) ?: return@withContext null
            val sanitized = html
                .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<noscript[^>]*>.*?</noscript>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<svg[^>]*>.*?</svg>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<nav[^>]*>.*?</nav>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<aside[^>]*>.*?</aside>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<header[^>]*>.*?</header>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<footer[^>]*>.*?</footer>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<form[^>]*>.*?</form>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<figcaption[^>]*>.*?</figcaption>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")

            val articleBodyHtml = extractBalancedDivByClass(sanitized, listOf("full_content", "prose"))
                ?: extractBalancedDivByClass(sanitized, listOf("field--name-body", "field-name-body", "node__content"))
                ?: extractBalancedDivByClass(sanitized, listOf("entry-content", "article-content", "news-content", "detail-content"))
                ?: extractBalancedDivByClass(sanitized, listOf("b-article-body"))
                ?: extractBalancedDivByClass(sanitized, listOf("article-body", "story-body", "post-content", "post-body"))
                ?: extractBalancedTag(sanitized, "article")
                ?: extractBalancedTag(sanitized, "main")?.let { mainContent ->
                    mainContent
                        .replace(Regex("<section[^>]*data-e2e[^>]*>.*?</section>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                        .replace(Regex("<div[^>]*class=\"[^\"]*(?:Promo|Related|MostRead|sidebar|related)[^\"]*\"[^>]*>.*?</div>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                }
                ?: return@withContext null

            val paragraphPattern = Pattern.compile(
                "<(p|h2|h3|h4|blockquote)(?:\\s[^>]*)?>(.*?)</\\1>",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            )
            val matcher = paragraphPattern.matcher(articleBodyHtml)
            val paragraphs = mutableListOf<String>()
            val seen = mutableSetOf<String>()

            while (matcher.find()) {
                val text = stripHtmlSingleLine(matcher.group(2).orEmpty()).trim()
                if (text.length >= 16 &&
                    !text.startsWith("ဓာတ်ပုံ ရင်းမြစ်") &&
                    !text.startsWith("Image source", ignoreCase = true) &&
                    !text.contains("cookie", ignoreCase = true) &&
                    !text.contains("subscribe", ignoreCase = true) &&
                    !text.contains("all rights reserved", ignoreCase = true) &&
                    !text.contains("privacy policy", ignoreCase = true) &&
                    seen.add(text)
                ) {
                    paragraphs.add(text)
                }
            }

            val result = if (paragraphs.isEmpty()) null else paragraphs.joinToString("\n\n")
            if (result != null) {
                fullArticleCache[articleUrl] = result
            }
            result
        }

    /**
     * Parses HTML news homepage / listing pages (including sites without RSS such as elevenmyanmar.com)
     * into structured NewsArticle items.
     */
    private fun parseHtmlNewsPage(html: String, baseUrl: String, source: NewsSource): List<NewsArticle> {
        val baseUri = runCatching { URI(baseUrl) }.getOrNull() ?: return emptyList()
        val baseHost = baseUri.host?.removePrefix("www.")?.lowercase(Locale.ROOT).orEmpty()

        val cleanedHtml = html
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<noscript[^>]*>.*?</noscript>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<svg[^>]*>.*?</svg>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<nav[^>]*>.*?</nav>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<header[^>]*>.*?</header>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<footer[^>]*>.*?</footer>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")

        val candidates = mutableListOf<NewsArticle>()
        val seenUrls = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()
        val nowMillis = System.currentTimeMillis()

        // Patterns matching article headline links across Drupal, WordPress, and modern news layouts
        val headlinePatterns = listOf(
            // <h2><a href="...">Title</a></h2> or <h3><a href="...">Title</a></h3>
            Pattern.compile(
                "<h[1-4][^>]*>\\s*<a[^>]+href=[\"']([^\"'#]+)[\"'][^>]*>(.*?)</a>\\s*</h[1-4]>",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            ),
            // <a href="..."><h2>Title</h2></a>
            Pattern.compile(
                "<a[^>]+href=[\"']([^\"'#]+)[\"'][^>]*>\\s*<h[1-4][^>]*>(.*?)</h[1-4]>\\s*</a>",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            ),
            // Drupal / news views field links: <span class="field-content"><a href="...">Title</a></span>
            Pattern.compile(
                "<span[^>]+class=[\"'][^\"']*field-content[^\"']*[\"'][^>]*>\\s*<a[^>]+href=[\"']([^\"'#]+)[\"'][^>]*>(.*?)</a>\\s*</span>",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            ),
            // Title/headline-classed anchors
            Pattern.compile(
                "<a[^>]+class=[\"'][^\"']*(?:title|headline|news-title|post-title|entry-title|article-title|card-title)[^\"']*[\"'][^>]+href=[\"']([^\"'#]+)[\"'][^>]*>(.*?)</a>",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            ),
            // Anchors with href before class
            Pattern.compile(
                "<a[^>]+href=[\"']([^\"'#]+)[\"'][^>]+class=[\"'][^\"']*(?:title|headline|news-title|post-title|entry-title|article-title|card-title)[^\"']*[\"'][^>]*>(.*?)</a>",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            )
        )

        for (pattern in headlinePatterns) {
            val matcher = pattern.matcher(cleanedHtml)
            while (matcher.find() && candidates.size < 30) {
                val rawHref = matcher.group(1).orEmpty().trim()
                val rawTitle = matcher.group(2).orEmpty()
                val title = stripHtmlSingleLine(rawTitle).trim()

                if (!isMeaningfulArticleTitle(title)) continue

                val resolvedUrl = resolveUrl(baseUri, rawHref) ?: continue
                if (!isLikelyNewsArticleUrl(resolvedUrl, baseUrl, baseHost)) continue
                if (!seenUrls.add(resolvedUrl) || !seenTitles.add(title.lowercase(Locale.ROOT))) continue

                val windowStart = (matcher.start() - 750).coerceAtLeast(0)
                val windowEnd = (matcher.end() + 750).coerceAtMost(cleanedHtml.length)
                val contextSnippet = cleanedHtml.substring(windowStart, windowEnd)

                val thumbRaw = extractFirstImageSrc(contextSnippet)
                val thumbUrl = thumbRaw?.let { resolveUrl(baseUri, it) }
                val summarySnippet = extractNearestParagraph(cleanedHtml, matcher.end(), windowEnd)
                    ?.takeIf { it.length >= 20 && !it.equals(title, ignoreCase = true) }
                    ?: title

                val extractedEpoch = extractDateNearArticle(contextSnippet)
                val effectiveEpoch = if (extractedEpoch > 0L) {
                    extractedEpoch
                } else {
                    nowMillis - (60L * 60_000L) - (candidates.size * 20L * 60_000L)
                }

                val resolvedCategory = NewsClusterEngine.classifyCategory(
                    title = title,
                    summary = summarySnippet,
                    articleUrl = resolvedUrl,
                    rawFeedCategories = emptyList(),
                    fallbackCategory = source.category
                )

                candidates.add(
                    NewsArticle(
                        id = "${source.id}_${resolvedUrl.hashCode()}",
                        sourceId = source.id,
                        sourceName = source.name,
                        sourceWebsiteUrl = source.websiteUrl,
                        category = resolvedCategory,
                        title = title,
                        summary = summarySnippet,
                        content = summarySnippet,
                        articleUrl = resolvedUrl,
                        imageUrl = thumbUrl,
                        publishedLabel = formatRelativeDate(effectiveEpoch),
                        publishedEpochMillis = effectiveEpoch,
                        author = null
                    )
                )
            }
        }

        return candidates.sortedByDescending { it.publishedEpochMillis }
    }

    private fun isMeaningfulArticleTitle(title: String): Boolean {
        if (title.isBlank()) return false
        val hasMyanmar = title.any { it in '\u1000'..'\u109F' }
        val minLen = if (hasMyanmar) 8 else 16
        if (title.length < minLen || title.length > 260) return false
        val lower = title.lowercase(Locale.ROOT)
        val blocked = setOf(
            "read more", "see more", "view all", "more news", "latest news",
            "home", "about us", "contact us", "privacy policy", "terms of use",
            "subscribe", "sign in", "log in", "breaking news"
        )
        return lower !in blocked
    }

    private fun isLikelyNewsArticleUrl(url: String, listingUrl: String, baseHost: String): Boolean {
        if (url.equals(listingUrl, ignoreCase = true)) return false
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "http" && scheme != "https") return false

        val linkHost = uri.host?.removePrefix("www.")?.lowercase(Locale.ROOT).orEmpty()
        if (baseHost.isNotEmpty() && linkHost != baseHost && !linkHost.endsWith(".$baseHost")) {
            return false
        }

        val path = uri.path?.trim('/') ?: return false
        if (path.length < 6) return false

        val lowerPath = "/$path".lowercase(Locale.ROOT)
        val excludedTokens = listOf(
            "/tag/", "/tags/", "/category/", "/categories/", "/author/", "/authors/",
            "/page/", "/search", "/login", "/register", "/user/", "/about", "/contact",
            "/privacy", "/terms", "/advertise", "/subscribe", "/rss", "/feed", "/live/",
            ".jpg", ".jpeg", ".png", ".gif", ".webp", ".pdf", ".mp4", ".mp3"
        )
        if (excludedTokens.any { lowerPath.contains(it) }) return false

        // Usually article URLs either have multiple path segments (/news/slug) or long hyphenated slugs or numeric IDs
        val segments = path.split('/').filter { it.isNotBlank() }
        val lastSeg = segments.lastOrNull().orEmpty()
        return segments.size >= 2 || lastSeg.contains('-') || lastSeg.any { it.isDigit() }
    }

    private fun extractNearestParagraph(html: String, afterIndex: Int, limitIndex: Int): String? {
        if (afterIndex >= limitIndex) return null
        val sub = html.substring(afterIndex, limitIndex)
        val matcher = Pattern.compile("<p(?:\\s[^>]*)?>(.*?)</p>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
            .matcher(sub)
        return if (matcher.find()) {
            stripHtmlSingleLine(matcher.group(1).orEmpty()).trim()
        } else null
    }

    private fun extractDateNearArticle(snippet: String): Long {
        val datetimeMatcher = Pattern.compile("datetime=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE)
            .matcher(snippet)
        if (datetimeMatcher.find()) {
            val parsed = parseDateToMillisOrZero(datetimeMatcher.group(1).orEmpty())
            if (parsed > 0L) return parsed
        }

        val plainText = stripHtmlSingleLine(snippet)
        val textDatePatterns = listOf(
            Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2})\\b"),
            Pattern.compile("\\b([A-Z][a-z]{2,8}\\s+\\d{1,2},\\s+\\d{4})\\b"),
            Pattern.compile("\\b(\\d{1,2}\\s+[A-Z][a-z]{2,8}\\s+\\d{4})\\b")
        )
        for (p in textDatePatterns) {
            val m = p.matcher(plainText)
            if (m.find()) {
                val parsed = parseDateToMillisOrZero(m.group(1).orEmpty())
                if (parsed > 0L) return parsed
            }
        }
        return 0L
    }

    private fun extractBalancedDivByClass(html: String, classKeywords: List<String>): String? {
        val pattern = Pattern.compile(
            "<div[^>]+class=[\"'][^\"']*\\b(?:${classKeywords.joinToString("|")})\\b[^\"']*[\"'][^>]*>",
            Pattern.CASE_INSENSITIVE
        )
        val matcher = pattern.matcher(html)
        if (!matcher.find()) return null
        return extractBalancedFromOpenTag(html, matcher.start(), matcher.end(), "div")
    }

    private fun extractBalancedTag(html: String, tagName: String): String? {
        val pattern = Pattern.compile("<$tagName(?:\\s[^>]*)?>", Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher(html)
        if (!matcher.find()) return null
        return extractBalancedFromOpenTag(html, matcher.start(), matcher.end(), tagName)
    }

    private fun extractBalancedFromOpenTag(
        html: String,
        openStart: Int,
        contentStart: Int,
        tagName: String
    ): String? {
        val tagPattern = Pattern.compile("</?$tagName(?:\\s[^>]*)?>", Pattern.CASE_INSENSITIVE)
        val matcher = tagPattern.matcher(html)
        matcher.region(openStart, html.length)
        var depth = 0
        while (matcher.find()) {
            val token = matcher.group()
            if (token.startsWith("</", ignoreCase = true)) {
                depth--
                if (depth == 0) {
                    return html.substring(contentStart, matcher.start())
                }
            } else if (!token.endsWith("/>")) {
                depth++
            }
        }
        return null
    }

    private fun fetchText(url: String): String? = fetchTextWithClient(client, url)

    private fun fetchTextWithClient(httpClient: OkHttpClient, url: String): String? {
        return try {
            executeTextRequest(httpClient, url, bypassCache = false)
        } catch (e: IOException) {
            // If DiskLruCache encounters a file/rename error, transparently retry without disk caching
            if (httpClient.cache != null) {
                Log.w(TAG, "Cache read/write issue for $url, retrying without disk cache", e)
                runCatching {
                    executeTextRequest(noCacheClient, url, bypassCache = true)
                }.onFailure { retryErr ->
                    Log.w(TAG, "Fallback fetch failed for $url", retryErr)
                }.getOrNull()
            } else {
                Log.w(TAG, "Failed fetching $url", e)
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed fetching $url", e)
            null
        }
    }

    private fun executeTextRequest(
        httpClient: OkHttpClient,
        url: String,
        bypassCache: Boolean
    ): String? {
        val requestBuilder = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36"
            )
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, text/html")
        if (bypassCache) {
            requestBuilder.cacheControl(CacheControl.FORCE_NETWORK)
        }
        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "HTTP ${response.code} for $url")
                return null
            }
            return response.body?.string()
        }
    }

    private fun parseXmlFeed(xml: String, source: NewsSource): List<NewsArticle> {
        val articles = mutableListOf<NewsArticle>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml.trimStart('\uFEFF', ' ', '\n', '\r', '\t')))

            var eventType = parser.eventType
            var insideItem = false
            var isAtomEntry = false
            var channelBuildDateMillis = 0L

            var title = ""
            var link = ""
            var description = ""
            var contentEncoded = ""
            var pubDate = ""
            var author = ""
            var imageUrl: String? = null
            val rawCategories = mutableListOf<String>()

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        when {
                            !insideItem && (tag == "lastbuilddate" || tag == "pubdate") -> {
                                val rawChannelDate = readSafeText(parser)
                                val parsed = parseDateToMillisOrZero(rawChannelDate)
                                if (parsed > 0L) channelBuildDateMillis = parsed
                            }

                            tag == "item" || tag == "entry" -> {
                                insideItem = true
                                isAtomEntry = (tag == "entry")
                                title = ""
                                link = ""
                                description = ""
                                contentEncoded = ""
                                pubDate = ""
                                author = ""
                                imageUrl = null
                                rawCategories.clear()
                            }

                            insideItem && tag == "title" -> {
                                title = readSafeText(parser)
                            }

                            insideItem && (tag == "category" || tag == "dc:subject") -> {
                                val termAttr = parser.getAttributeValue(null, "term")
                                val labelAttr = parser.getAttributeValue(null, "label")
                                val textCat = readSafeText(parser)
                                listOfNotNull(termAttr, labelAttr, textCat)
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                    .forEach { rawCategories.add(it) }
                            }

                            insideItem && tag == "link" -> {
                                val href = parser.getAttributeValue(null, "href")
                                val rel = parser.getAttributeValue(null, "rel")
                                if (!href.isNullOrBlank()) {
                                    if (rel == null || rel == "alternate") {
                                        link = href
                                    }
                                } else {
                                    val textLink = readSafeText(parser)
                                    if (textLink.isNotBlank()) link = textLink
                                }
                            }

                            insideItem && (tag == "description" || tag == "summary") -> {
                                val rawDesc = readSafeText(parser)
                                if (imageUrl == null) {
                                    imageUrl = extractFirstImageSrc(rawDesc)
                                }
                                description = stripHtmlPreservingParagraphs(rawDesc)
                            }

                            insideItem && (tag == "content:encoded" || tag == "content") -> {
                                val rawContent = readSafeText(parser)
                                if (imageUrl == null) {
                                    imageUrl = extractFirstImageSrc(rawContent)
                                }
                                contentEncoded = stripHtmlPreservingParagraphs(rawContent)
                            }

                            insideItem && (tag == "pubdate" || tag == "published" || tag == "updated" || tag == "dc:date") -> {
                                if (pubDate.isBlank()) pubDate = readSafeText(parser)
                            }

                            insideItem && (tag == "dc:creator" || tag == "author" || tag == "name") -> {
                                val candidate = readSafeText(parser)
                                if (candidate.isNotBlank() && author.isBlank()) author = candidate
                            }

                            insideItem && (tag == "media:thumbnail" || tag == "media:content" || tag == "enclosure") -> {
                                val mediaUrl = parser.getAttributeValue(null, "url")
                                val type = parser.getAttributeValue(null, "type").orEmpty()
                                if (!mediaUrl.isNullOrBlank() && (tag != "enclosure" || type.startsWith("image") || type.isBlank())) {
                                    if (imageUrl == null) imageUrl = mediaUrl
                                }
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        if ((tag == "item" && !isAtomEntry) || (tag == "entry" && isAtomEntry)) {
                            insideItem = false
                            val cleanTitle = stripHtmlSingleLine(title).trim()
                            val cleanLink = link.trim()
                            val isHubPage = cleanLink.contains("/live/", ignoreCase = true)
                            if (cleanTitle.isNotBlank() && cleanLink.isNotBlank() && !isHubPage) {
                                val bodyText = when {
                                    contentEncoded.length >= description.length && contentEncoded.isNotBlank() -> contentEncoded
                                    description.isNotBlank() -> description
                                    else -> cleanTitle
                                }
                                val summaryText = description.ifBlank { bodyText }
                                val parsedEpoch = parseDateToMillisOrZero(pubDate)
                                val effectiveEpoch = if (parsedEpoch > 0L) {
                                    parsedEpoch
                                } else if (channelBuildDateMillis > 0L) {
                                    channelBuildDateMillis - ((articles.size + 1) * 60_000L)
                                } else {
                                    0L
                                }
                                val resolvedCategory = NewsClusterEngine.classifyCategory(
                                    title = cleanTitle,
                                    summary = summaryText,
                                    articleUrl = cleanLink,
                                    rawFeedCategories = rawCategories,
                                    fallbackCategory = source.category
                                )

                                articles.add(
                                    NewsArticle(
                                        id = "${source.id}_${cleanLink.hashCode()}",
                                        sourceId = source.id,
                                        sourceName = source.name,
                                        sourceWebsiteUrl = source.websiteUrl,
                                        category = resolvedCategory,
                                        title = cleanTitle,
                                        summary = summaryText,
                                        content = bodyText,
                                        articleUrl = cleanLink,
                                        imageUrl = imageUrl,
                                        publishedLabel = formatRelativeDate(effectiveEpoch),
                                        publishedEpochMillis = effectiveEpoch,
                                        author = author.takeIf { it.isNotBlank() }
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.e(TAG, "XML parsing error for ${source.feedUrl}", e)
        }
        return articles
    }

    private fun readSafeText(parser: XmlPullParser): String {
        val sb = StringBuilder()
        return try {
            if (parser.next() == XmlPullParser.TEXT) {
                sb.append(parser.text)
                parser.nextTag()
            }
            sb.toString()
        } catch (_: Exception) {
            sb.toString()
        }
    }

    private fun stripHtmlSingleLine(raw: String): String {
        if (raw.isBlank()) return ""
        val withoutTags = Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString()
        return withoutTags.replace(Regex("\\s+"), " ").trim()
    }

    private fun stripHtmlPreservingParagraphs(raw: String): String {
        if (raw.isBlank()) return ""
        val withMarkers = raw
            .replace(Regex("</?(p|div|li|br|h[1-6]|blockquote)[^>]*>", RegexOption.IGNORE_CASE), "\n\n")
        val decoded = Html.fromHtml(withMarkers, Html.FROM_HTML_MODE_LEGACY).toString()
        return decoded
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
    }

    private fun extractFirstImageSrc(htmlSnippet: String): String? {
        val patterns = listOf(
            Pattern.compile("<img[^>]+data-src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE),
            Pattern.compile("<img[^>]+data-lazy-src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE),
            Pattern.compile("<img[^>]+src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE)
        )
        for (p in patterns) {
            val matcher = p.matcher(htmlSnippet)
            if (matcher.find()) {
                val src = matcher.group(1)?.trim()
                if (!src.isNullOrBlank() && !src.startsWith("data:image")) {
                    return src
                }
            }
        }
        return null
    }

    private fun looksLikeXmlFeed(body: String): Boolean {
        val prefix = body.trimStart('\uFEFF', ' ', '\n', '\r', '\t').take(600).lowercase(Locale.ROOT)
        return prefix.contains("<rss") || prefix.contains("<feed") || prefix.contains("<rdf:rdf")
    }

    private fun findAlternateFeedLink(html: String, baseUrl: String): String? {
        val linkTagPattern = Pattern.compile("<link[^>]+>", Pattern.CASE_INSENSITIVE)
        val matcher = linkTagPattern.matcher(html)
        val baseUri = runCatching { URI(baseUrl) }.getOrNull()
        while (matcher.find()) {
            val tag = matcher.group()
            val lower = tag.lowercase(Locale.ROOT)
            if (lower.contains("alternate") &&
                (lower.contains("application/rss+xml") || lower.contains("application/atom+xml"))
            ) {
                val hrefMatch = Pattern.compile("href=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE)
                    .matcher(tag)
                if (hrefMatch.find()) {
                    return resolveUrl(baseUri, hrefMatch.group(1).orEmpty())
                }
            }
        }
        return null
    }

    private fun extractFeedTitle(xml: String): String? {
        val matcher = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
            .matcher(xml.take(2500))
        return if (matcher.find()) stripHtmlSingleLine(matcher.group(1).orEmpty()) else null
    }

    private fun extractHtmlTitle(html: String): String? {
        val matcher = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
            .matcher(html.take(4500))
        return if (matcher.find()) {
            stripHtmlSingleLine(matcher.group(1).orEmpty())
                .substringBefore(" - ")
                .substringBefore(" | ")
                .substringBefore(" – ")
                .trim()
        } else null
    }

    private fun resolveKnownFeed(url: String): String? {
        val lower = url.lowercase(Locale.ROOT)
        return when {
            lower.contains("bbc.com/burmese") || lower.contains("bbc.co.uk/burmese") ->
                "https://feeds.bbci.co.uk/burmese/rss.xml"
            lower.contains("dvb.no") ->
                "https://burmese.dvb.no/feed"
            lower.contains("myanmar-now.org") ->
                "https://myanmar-now.org/mm/feed/"
            lower.contains("rfa.org/burmese") ->
                "https://www.rfa.org/burmese/rss2.xml"
            lower.contains("burma.irrawaddy.com") ->
                "https://burma.irrawaddy.com/feed"
            lower.contains("mizzimaburmese.com") ->
                "https://mizzimaburmese.com/feed"
            lower.contains("yktnews.com") ->
                "https://yktnews.com/feed"
            lower.contains("ludunwayoo.com") ->
                "https://ludunwayoo.com/feed"
            lower.contains("thanlwintimes.com") ->
                "https://thanlwintimes.com/feed"
            lower.contains("kicnews.org") ->
                "https://kicnews.org/feed"
            lower.contains("shannews.org") ->
                "https://burmese.shannews.org/feed"
            lower.contains("moemaka.com") ->
                "https://moemaka.com/feeds/posts/default"
            else -> null
        }
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun resolveUrl(baseUri: URI?, href: String): String? {
        return try {
            val cleanHref = href.trim()
            val resolved = when {
                cleanHref.startsWith("//") && baseUri != null -> URI("${baseUri.scheme}:$cleanHref")
                cleanHref.startsWith("http") -> URI(cleanHref)
                else -> baseUri?.resolve(cleanHref)
            }
            resolved?.toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun formatHostName(host: String): String {
        return host.substringBefore(".")
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
    }

    private fun parseDateToMillisOrZero(dateStr: String): Long {
        if (dateStr.isBlank()) return 0L
        val cleaned = dateStr.trim()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "dd MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
            "MMM dd, yyyy",
            "MMMM dd, yyyy",
            "dd MMM yyyy",
            "dd MMMM yyyy"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    private fun formatRelativeDate(epochMillis: Long): String {
        if (epochMillis <= 0L) return "မကြာသေးမီ"
        val diff = System.currentTimeMillis() - epochMillis
        if (diff < 0L) return "ယခုလေးတင်"
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 2 -> "ယခုလေးတင်"
            minutes < 60 -> "$minutes မိနစ်အကြာ"
            hours < 24 -> "$hours နာရီအကြာ"
            days <= 7 -> "$days ရက်အကြာ"
            else -> {
                val fmt = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.ENGLISH).apply {
                    timeZone = myanmarTimeZone
                }
                "${fmt.format(Date(epochMillis))} MMT"
            }
        }
    }
}

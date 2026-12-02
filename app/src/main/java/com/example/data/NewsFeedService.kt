package com.example.data

import android.content.Context
import android.text.Html
import android.util.Log
import android.util.Xml
import com.example.model.NewsArticle
import com.example.model.NewsSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.File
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

data class DiscoveredSource(
    val name: String,
    val websiteUrl: String,
    val feedUrl: String
)

class NewsFeedService(context: Context) {

    private val client = OkHttpClient.Builder()
        .cache(Cache(File(context.cacheDir, "news_http_cache_v2"), 12L * 1024L * 1024L))
        .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val fullArticleCache = ConcurrentHashMap<String, String>()
    private val myanmarTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Yangon")

    fun getCachedFullArticle(articleUrl: String): String? = fullArticleCache[articleUrl]

    suspend fun discoverWebsiteFeed(rawUrl: String, customName: String?): DiscoveredSource =
        withContext(Dispatchers.IO) {
            val normalizedUrl = normalizeUrl(rawUrl)
            val uri = URI(normalizedUrl)
            val host = uri.host?.removePrefix("www.") ?: "News Source"

            val knownFeed = resolveKnownFeed(normalizedUrl)
            if (knownFeed != null) {
                return@withContext DiscoveredSource(
                    name = customName?.takeIf { it.isNotBlank() } ?: formatHostName(host),
                    websiteUrl = normalizedUrl,
                    feedUrl = knownFeed
                )
            }

            val responseBody = fetchText(normalizedUrl)
            if (responseBody != null && looksLikeXmlFeed(responseBody)) {
                val title = extractFeedTitle(responseBody)
                return@withContext DiscoveredSource(
                    name = customName?.takeIf { it.isNotBlank() }
                        ?: title?.takeIf { it.isNotBlank() }
                        ?: formatHostName(host),
                    websiteUrl = normalizedUrl,
                    feedUrl = normalizedUrl
                )
            }

            if (responseBody != null) {
                val discoveredHref = findAlternateFeedLink(responseBody, normalizedUrl)
                if (discoveredHref != null) {
                    val htmlTitle = extractHtmlTitle(responseBody)
                    return@withContext DiscoveredSource(
                        name = customName?.takeIf { it.isNotBlank() }
                            ?: htmlTitle?.takeIf { it.isNotBlank() }
                            ?: formatHostName(host),
                        websiteUrl = normalizedUrl,
                        feedUrl = discoveredHref
                    )
                }
            }

            val baseRoot = "${uri.scheme}://${uri.authority}"
            val candidates = listOf(
                normalizedUrl.trimEnd('/') + "/feed",
                "$baseRoot/feed",
                "$baseRoot/rss.xml",
                "$baseRoot/atom.xml"
            ).distinct()

            for (candidate in candidates) {
                val probe = fetchText(candidate)
                if (probe != null && looksLikeXmlFeed(probe)) {
                    val title = extractFeedTitle(probe)
                    return@withContext DiscoveredSource(
                        name = customName?.takeIf { it.isNotBlank() }
                            ?: title?.takeIf { it.isNotBlank() }
                            ?: formatHostName(host),
                        websiteUrl = normalizedUrl,
                        feedUrl = candidate
                    )
                }
            }

            throw IllegalArgumentException("RSS/Atom သတင်းဖိဒ် မတွေ့ရှိပါ။ တရားဝင် RSS URL ထည့်သွင်းပါ။")
        }

    suspend fun fetchArticles(source: NewsSource): List<NewsArticle> = withContext(Dispatchers.IO) {
        val raw = fetchText(source.feedUrl) ?: return@withContext emptyList()
        if (!looksLikeXmlFeed(raw)) return@withContext emptyList()
        parseXmlFeed(raw, source)
    }

    /**
     * Strictly extracts ONLY the real article body container from the webpage.
     * Never falls back to scraping the whole webpage (menus, sidebars, or related lists).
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

            // Priority-ordered dedicated article body containers
            val articleBodyHtml = extractBalancedDivByClass(sanitized, listOf("full_content", "prose"))
                ?: extractBalancedDivByClass(sanitized, listOf("entry-content"))
                ?: extractBalancedDivByClass(sanitized, listOf("b-article-body"))
                ?: extractBalancedDivByClass(sanitized, listOf("article-body", "story-body", "post-content"))
                ?: extractBalancedTag(sanitized, "article")
                ?: extractBalancedTag(sanitized, "main")?.let { mainContent ->
                    // Remove BBC promo/recommendations sections inside <main>
                    mainContent
                        .replace(Regex("<section[^>]*data-e2e[^>]*>.*?</section>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                        .replace(Regex("<div[^>]*class=\"[^\"]*(?:Promo|Related|MostRead)[^\"]*\"[^>]*>.*?</div>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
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

    private fun fetchText(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36"
                )
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, text/html")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "HTTP ${response.code} for $url")
                    return null
                }
                response.body?.string()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed fetching $url", e)
            null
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
                            }

                            insideItem && tag == "title" -> {
                                title = readSafeText(parser)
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
                            // Skip live-blog/hub URLs that render multi-post pages instead of single real articles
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

                                articles.add(
                                    NewsArticle(
                                        id = "${source.id}_${cleanLink.hashCode()}",
                                        sourceId = source.id,
                                        sourceName = source.name,
                                        sourceWebsiteUrl = source.websiteUrl,
                                        category = source.category,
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
        val pattern = Pattern.compile("<img[^>]+src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher(htmlSnippet)
        return if (matcher.find()) matcher.group(1) else null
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
            .matcher(html.take(4000))
        return if (matcher.find()) {
            stripHtmlSingleLine(matcher.group(1).orEmpty())
                .substringBefore(" - ")
                .substringBefore(" | ")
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
            lower.contains("bbc.com/news/technology") ->
                "https://feeds.bbci.co.uk/news/technology/rss.xml"
            lower.contains("bbc.com/sport") ->
                "https://feeds.bbci.co.uk/sport/rss.xml"
            lower.contains("bbc.com/news") ->
                "https://feeds.bbci.co.uk/news/world/rss.xml"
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
            val resolved = if (href.startsWith("http")) URI(href) else baseUri?.resolve(href)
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
            "yyyy-MM-dd HH:mm:ss"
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
            days < 7 -> "$days ရက်အကြာ"
            else -> {
                val fmt = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.ENGLISH).apply {
                    timeZone = myanmarTimeZone
                }
                "${fmt.format(Date(epochMillis))} MMT"
            }
        }
    }
}

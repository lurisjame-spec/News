package com.example.data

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
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

private const val TAG = "NewsFeedService"

data class DiscoveredSource(
    val name: String,
    val websiteUrl: String,
    val feedUrl: String
)

class NewsFeedService(
    private val translationRepository: TranslationRepository
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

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

            val htmlTitle = responseBody?.let { extractHtmlTitle(it) }
            DiscoveredSource(
                name = customName?.takeIf { it.isNotBlank() }
                    ?: htmlTitle?.takeIf { it.isNotBlank() }
                    ?: formatHostName(host),
                websiteUrl = normalizedUrl,
                feedUrl = normalizedUrl
            )
        }

    suspend fun fetchArticles(
        source: NewsSource,
        autoTranslate: Boolean
    ): List<NewsArticle> = withContext(Dispatchers.IO) {
        val raw = fetchText(source.feedUrl) ?: return@withContext emptyList()
        val parsed = if (looksLikeXmlFeed(raw)) {
            parseXmlFeed(raw, source)
        } else {
            parseHtmlHeadlines(raw, source)
        }

        coroutineScope {
            parsed.map { article ->
                async {
                    if (!article.isBurmeseNative && autoTranslate) {
                        val translation = translationRepository.translateSummaryToBurmese(
                            title = article.originalTitle,
                            summary = article.originalSummary,
                            category = source.category
                        )
                        article.copy(
                            translatedTitle = translation.titleMy,
                            translatedSummary = translation.summaryMy,
                            translatedContent = if (article.originalContent == article.originalSummary) {
                                translation.summaryMy
                            } else {
                                null
                            },
                            translationEngineLabel = translation.engineLabel
                        )
                    } else {
                        article
                    }
                }
            }.awaitAll()
        }
    }

    /**
     * Fetches the complete article body from the webpage without cropping paragraphs.
     */
    suspend fun fetchFullArticleParagraphs(articleUrl: String): String? =
        withContext(Dispatchers.IO) {
            val html = fetchText(articleUrl) ?: return@withContext null
            val cleanedHtml = html
                .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<nav[^>]*>.*?</nav>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<footer[^>]*>.*?</footer>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")

            val articleSectionMatcher = Pattern.compile(
                "<(article|main)[^>]*>(.*?)</\\1>",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            ).matcher(cleanedHtml)

            val targetHtml = if (articleSectionMatcher.find()) {
                articleSectionMatcher.group(2).orEmpty()
            } else {
                cleanedHtml
            }

            val paragraphPattern = Pattern.compile(
                "<(p|h2|h3|blockquote)(?:\\s[^>]*)?>(.*?)</\\1>",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            )
            val matcher = paragraphPattern.matcher(targetHtml)
            val paragraphs = mutableListOf<String>()
            val seen = mutableSetOf<String>()

            while (matcher.find()) {
                val text = stripHtmlSingleLine(matcher.group(2).orEmpty()).trim()
                if (text.length >= 25 &&
                    !text.contains("cookie", ignoreCase = true) &&
                    !text.contains("subscribe", ignoreCase = true) &&
                    !text.contains("all rights reserved", ignoreCase = true) &&
                    seen.add(text)
                ) {
                    paragraphs.add(text)
                }
            }
            if (paragraphs.isEmpty()) null else paragraphs.joinToString("\n\n")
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
                            if (cleanTitle.isNotBlank() && link.isNotBlank()) {
                                // Keep full uncropped content and summary
                                val bodyText = when {
                                    contentEncoded.length >= description.length && contentEncoded.isNotBlank() -> contentEncoded
                                    description.isNotBlank() -> description
                                    else -> cleanTitle
                                }
                                val summaryText = description.ifBlank { bodyText }
                                val epoch = parseDateToMillis(pubDate)
                                val isBurmese = translationRepository.containsBurmeseScript(cleanTitle) ||
                                    translationRepository.containsBurmeseScript(summaryText)
                                articles.add(
                                    NewsArticle(
                                        id = "${source.id}_${link.hashCode()}",
                                        sourceId = source.id,
                                        sourceName = source.name,
                                        sourceWebsiteUrl = source.websiteUrl,
                                        category = source.category,
                                        originalTitle = cleanTitle,
                                        originalSummary = summaryText,
                                        originalContent = bodyText,
                                        isBurmeseNative = isBurmese,
                                        articleUrl = link.trim(),
                                        imageUrl = imageUrl,
                                        publishedLabel = formatRelativeDate(epoch, pubDate),
                                        publishedEpochMillis = epoch,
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

    private fun parseHtmlHeadlines(html: String, source: NewsSource): List<NewsArticle> {
        val articles = mutableListOf<NewsArticle>()
        val seenLinks = mutableSetOf<String>()
        val linkPattern = Pattern.compile(
            "<a[^>]+href=[\"']([^\"'#]+)[\"'][^>]*>(.*?)</a>",
            Pattern.CASE_INSENSITIVE or Pattern.DOTALL
        )
        val matcher = linkPattern.matcher(html)
        val baseUri = runCatching { URI(source.websiteUrl) }.getOrNull()
        val now = System.currentTimeMillis()

        while (matcher.find()) {
            val rawHref = matcher.group(1).orEmpty().trim()
            val innerText = stripHtmlSingleLine(matcher.group(2).orEmpty()).trim()
            if (innerText.length < 24) continue
            val resolvedUrl = resolveUrl(baseUri, rawHref) ?: continue
            if (!seenLinks.add(resolvedUrl)) continue

            val isBurmese = translationRepository.containsBurmeseScript(innerText)
            articles.add(
                NewsArticle(
                    id = "${source.id}_${resolvedUrl.hashCode()}",
                    sourceId = source.id,
                    sourceName = source.name,
                    sourceWebsiteUrl = source.websiteUrl,
                    category = source.category,
                    originalTitle = innerText,
                    originalSummary = innerText,
                    originalContent = innerText,
                    isBurmeseNative = isBurmese,
                    articleUrl = resolvedUrl,
                    imageUrl = null,
                    publishedLabel = "Latest",
                    publishedEpochMillis = now - (articles.size * 60_000L),
                    author = null
                )
            )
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
            lower.contains("burma.irrawaddy.com/category/news") ->
                "https://burma.irrawaddy.com/category/news/feed"
            lower.contains("burma.irrawaddy.com") ->
                "https://burma.irrawaddy.com/feed"
            lower.contains("irrawaddy.com") ->
                "https://www.irrawaddy.com/feed"
            lower.contains("bbc.com/news/technology") ->
                "https://feeds.bbci.co.uk/news/technology/rss.xml"
            lower.contains("bbc.com/sport") ->
                "https://feeds.bbci.co.uk/sport/rss.xml"
            lower.contains("bbc.com/news/world") || lower.contains("bbc.com/news") ->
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

    private fun parseDateToMillis(dateStr: String): Long {
        if (dateStr.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(dateStr.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }

    private fun formatRelativeDate(epochMillis: Long, fallback: String): String {
        val diff = System.currentTimeMillis() - epochMillis
        if (diff < 0) return "ယခုလေးတင်"
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 2 -> "ယခုလေးတင်"
            minutes < 60 -> "${minutes} မိနစ်အကြာ"
            hours < 24 -> "${hours} နာရီအကြာ"
            days < 7 -> "${days} ရက်အကြာ"
            else -> fallback.ifBlank { "မကြာသေးမီ" }
        }
    }
}

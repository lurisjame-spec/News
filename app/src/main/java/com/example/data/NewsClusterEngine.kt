package com.example.data

import com.example.model.ArticleCluster
import com.example.model.DateFilterOption
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.SearchSortOption
import java.text.Normalizer
import java.util.Locale

/**
 * Pure Kotlin engine for bilingual Burmese/English news categorization,
 * cross-publisher duplicate/event clustering, breaking news importance detection,
 * and advanced search filtering + relevance ranking.
 */
object NewsClusterEngine {

    private const val EVENT_TIME_WINDOW_MILLIS = 48L * 60L * 60L * 1000L

    private val burmeseStopWords = setOf(
        "သည်", "တွင်", "များ", "နှင့်", "အတွက်", "ကို", "မှ", "က", "မှာ", "ဟု", "ကြောင်း",
        "သို့", "ဖြင့်", "၍", "လည်း", "ပါ", "နေ", "ပြီး", "မည်", "ခဲ့", "ဖြစ်", "ရှိ", "ပြီ",
        "မြန်မာ", "သတင်း", "အစီရင်ခံစာ", "ဖော်ပြ", "ဆို", "ပြော"
    )

    private val englishStopWords = setOf(
        "the", "and", "for", "with", "from", "that", "this", "into", "over", "after",
        "before", "about", "under", "between", "amid", "says", "said", "will", "have",
        "has", "are", "was", "were", "new", "news", "report", "reports", "myanmar", "burma"
    )

    private val politicsKeywords = listOf(
        "နိုင်ငံရေး", "ပါတီ", "ရွေးကောက်ပွဲ", "လွှတ်တော်", "အစိုးရ", "ဝန်ကြီး", "သမ္မတ",
        "စစ်ကောင်စီ", "nug", "crph", "pdf", "တော်လှန်ရေး", "အပစ်ရပ်", "ငြိမ်းချမ်းရေး",
        "သံတမန်", "ဖွဲ့စည်းပုံ", "အာဏာ", "စစ်ရေး", "တိုက်ပွဲ", "သိမ်းပိုက်", "ပဋိပက္ခ",
        "election", "parliament", "government", "minister", "military", "junta", "ceasefire",
        "diplomat", "sanction", "policy", "opposition", "constitution", "politics", "political"
    )

    private val economyKeywords = listOf(
        "စီးပွားရေး", "ငွေကြေး", "ငွေလဲ", "ဒေါ်လာ", "မြန်မာကျပ်", "ရွှေဈေး", "စက်သုံးဆီ",
        "ကုန်ဈေးနှုန်း", "ငွေဖောင်းပွ", "ဗဟိုဘဏ်", "အခွန်", "ဘတ်ဂျက်", "gdp", "ပို့ကုန်",
        "သွင်းကုန်", "အလုပ်အကိုင်", "စိုက်ပျိုးရေး", "လယ်ယာ", "စားနပ်ရိက္ခာ",
        "economy", "economic", "inflation", "currency", "kyat", "exchange rate", "central bank",
        "tax", "budget", "export", "import", "recession", "macroeconomic"
    )

    private val businessKeywords = listOf(
        "ကုမ္ပဏီ", "ရင်းနှီးမြှုပ်နှံ", "လုပ်ငန်း", "စက်ရုံ", "ကုန်သွယ်", "စျေးကွက်", "ဘဏ်",
        "ရှယ်ယာ", "စတော့", "ကော်ပိုရေးရှင်း", "စွမ်းအင်", "သယ်ယူပို့ဆောင်", "ဟိုတယ်",
        "business", "company", "corporate", "startup", "investment", "investor", "industry",
        "factory", "trade", "market", "bank", "banking", "stock", "revenue", "enterprise"
    )

    private val technologyKeywords = listOf(
        "နည်းပညာ", "အင်တာနက်", "ဖုန်း", "မိုဘိုင်း", "ဆိုက်ဘာ", "ဒစ်ဂျစ်တယ်", "အိုင်တီ",
        "ဉာဏ်ရည်တု", "ကွန်ပျူတာ", "ဆော့ဖ်ဝဲ", "အက်ပ်", "ဂြိုဟ်တု", "starlink", "vpn",
        "technology", "tech", "software", "hardware", "cyber", "digital", "internet", "mobile",
        "smartphone", "ai", "artificial intelligence", "google", "apple", "microsoft", "app", "data"
    )

    private val worldKeywords = listOf(
        "ကမ္ဘာ့", "နိုင်ငံတကာ", "အမေရိကန်", "တရုတ်", "ရုရှား", "ယူကရိန်း", "အစ္စရေး",
        "ဂါဇာ", "အာဆီယံ", "ကုလသမဂ္ဂ", "ထိုင်း", "အိန္ဒိယ", "ဂျပန်", "ကိုရီးယား", "ဥရောပ",
        "asean", "united nations", "un ", "washington", "beijing", "china", "russia", "ukraine",
        "israel", "gaza", "europe", "bangkok", "thailand", "india", "japan", "global", "world"
    )

    private val sportsKeywords = listOf(
        "အားကစား", "ဘောလုံး", "ပရီးမီးယားလိဂ်", "ချန်ပီယံ", "အိုလံပစ်", "ဖီဖာ", "ပြိုင်ပွဲ",
        "football", "soccer", "premier league", "champions", "fifa", "olympic", "sports", "match"
    )

    private val breakingKeywords = listOf(
        "အရေးပေါ်", "သတင်းထူး", "တိုက်ပွဲ", "ငလျင်", "မုန်တိုင်း", "ရေကြီး", "လေကြောင်း",
        "ဗုံး", "ထုတ်ပြန်ချက်", "breaking", "urgent", "alert", "earthquake", "airstrike", "emergency"
    )

    fun classifyCategory(
        title: String,
        summary: String,
        articleUrl: String,
        rawFeedCategories: List<String>,
        fallbackCategory: NewsCategory
    ): NewsCategory {
        val combined = buildString {
            append(title)
            append(' ')
            append(summary.take(320))
            append(' ')
            append(articleUrl)
            if (rawFeedCategories.isNotEmpty()) {
                append(' ')
                append(rawFeedCategories.joinToString(" "))
            }
        }.lowercase(Locale.ROOT)

        fun score(keywords: List<String>): Int = keywords.count { combined.contains(it) }

        val scores = listOf(
            NewsCategory.TECHNOLOGY to score(technologyKeywords),
            NewsCategory.ECONOMY to score(economyKeywords),
            NewsCategory.BUSINESS to score(businessKeywords),
            NewsCategory.POLITICS to score(politicsKeywords),
            NewsCategory.WORLD to score(worldKeywords),
            NewsCategory.SPORTS to score(sportsKeywords)
        )

        val best = scores.maxByOrNull { it.second }
        if (best != null && best.second > 0) {
            return best.first
        }

        return if (fallbackCategory == NewsCategory.ALL) NewsCategory.BURMA else fallbackCategory
    }

    /**
     * Groups duplicate and same-event stories across publishers while preserving
     * every original publisher's headline, timestamp, and URL for source comparison.
     */
    fun clusterAndDeduplicate(articles: List<NewsArticle>): List<ArticleCluster> {
        if (articles.isEmpty()) return emptyList()

        val sorted = articles
            .distinctBy { normalizeUrlForDedup(it.articleUrl) }
            .distinctBy { it.id }
            .sortedWith(
                compareByDescending<NewsArticle> { it.publishedEpochMillis }
                    .thenBy { it.id }
            )

        data class WorkingCluster(
            val reports: MutableList<NewsArticle>,
            val tokenSets: MutableList<Set<String>>,
            var maxEpoch: Long
        )

        val clusters = mutableListOf<WorkingCluster>()

        for (article in sorted) {
            val tokens = extractMeaningfulTokens(article.title, article.summary)
            val normTitle = normalizeTitle(article.title)

            var matchedCluster: WorkingCluster? = null
            for (cluster in clusters) {
                if (kotlin.math.abs(cluster.maxEpoch - article.publishedEpochMillis) > EVENT_TIME_WINDOW_MILLIS) {
                    continue
                }
                val primary = cluster.reports.first()
                val primaryNormTitle = normalizeTitle(primary.title)

                // Exact or near-identical headline match
                val exactTitleMatch = normTitle.isNotEmpty() && normTitle == primaryNormTitle
                if (exactTitleMatch) {
                    matchedCluster = cluster
                    break
                }

                // Compare token similarity against representative reports in the cluster
                val isRelated = cluster.tokenSets.any { existingTokens ->
                    isSameEventTokens(tokens, existingTokens)
                }
                if (isRelated) {
                    matchedCluster = cluster
                    break
                }
            }

            if (matchedCluster != null) {
                // Avoid duplicate entry from the exact same publisher with virtually identical title
                val samePublisherDuplicate = matchedCluster.reports.any { existing ->
                    existing.sourceId == article.sourceId &&
                        jaccardSimilarity(
                            extractMeaningfulTokens(existing.title, ""),
                            extractMeaningfulTokens(article.title, "")
                        ) >= 0.68
                }
                if (!samePublisherDuplicate) {
                    matchedCluster.reports.add(article)
                    matchedCluster.tokenSets.add(tokens)
                    if (article.publishedEpochMillis > matchedCluster.maxEpoch) {
                        matchedCluster.maxEpoch = article.publishedEpochMillis
                    }
                }
            } else {
                clusters.add(
                    WorkingCluster(
                        reports = mutableListOf(article),
                        tokenSets = mutableListOf(tokens),
                        maxEpoch = article.publishedEpochMillis
                    )
                )
            }
        }

        return clusters.map { working ->
            val orderedReports = working.reports
                .sortedWith(
                    compareByDescending<NewsArticle> { it.publishedEpochMillis }
                        .thenBy { it.id }
                )
            val primary = orderedReports.first()
            ArticleCluster(
                clusterId = "cluster_${primary.id}",
                primaryArticle = primary,
                relatedReports = orderedReports
            )
        }.sortedWith(
            compareByDescending<ArticleCluster> { it.primaryArticle.publishedEpochMillis }
                .thenBy { it.clusterId }
        )
    }

    fun isImportantBreakingStory(cluster: ArticleCluster): Boolean {
        if (cluster.publisherCount >= 2) return true
        val titleLower = cluster.primaryArticle.title.lowercase(Locale.ROOT)
        return breakingKeywords.any { titleLower.contains(it) }
    }

    fun filterAndSortClusters(
        clusters: List<ArticleCluster>,
        query: String,
        selectedCategory: NewsCategory,
        selectedSourceId: String?,
        dateFilter: DateFilterOption,
        unreadOnly: Boolean,
        readArticleIds: Set<String>,
        sortOption: SearchSortOption,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ArticleCluster> {
        val normalizedQuery = normalizeText(query)
        val queryTokens = normalizedQuery
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val minEpoch = dateFilter.maxAgeMillis?.let { nowMillis - it } ?: 0L

        val filtered = clusters.mapNotNull { cluster ->
            val primary = cluster.primaryArticle
            val reports = cluster.relatedReports

            val dateMatches = reports.any { it.publishedEpochMillis >= minEpoch }
            if (!dateMatches) return@mapNotNull null

            val categoryMatches = selectedCategory == NewsCategory.ALL ||
                reports.any { it.category == selectedCategory }
            if (!categoryMatches) return@mapNotNull null

            val sourceMatches = selectedSourceId == null ||
                reports.any { it.sourceId == selectedSourceId }
            if (!sourceMatches) return@mapNotNull null

            val unreadMatches = !unreadOnly || reports.any { it.id !in readArticleIds }
            if (!unreadMatches) return@mapNotNull null

            if (queryTokens.isEmpty()) {
                return@mapNotNull cluster to 0
            }

            var relevanceScore = 0
            var matched = false
            for (report in reports) {
                val titleNorm = normalizeText(report.title)
                val sourceNorm = normalizeText(report.sourceName)
                val summaryNorm = normalizeText(report.summary)
                val contentNorm = normalizeText(report.content.take(1500))
                val authorNorm = normalizeText(report.author.orEmpty())

                val allInReport = queryTokens.all { token ->
                    titleNorm.contains(token) ||
                        sourceNorm.contains(token) ||
                        summaryNorm.contains(token) ||
                        contentNorm.contains(token) ||
                        authorNorm.contains(token)
                }
                if (allInReport) {
                    matched = true
                    if (titleNorm.contains(normalizedQuery)) relevanceScore += 16
                    if (sourceNorm.contains(normalizedQuery)) relevanceScore += 10
                    queryTokens.forEach { token ->
                        if (titleNorm.contains(token)) relevanceScore += 6
                        if (sourceNorm.contains(token)) relevanceScore += 4
                        if (summaryNorm.contains(token)) relevanceScore += 3
                        if (contentNorm.contains(token)) relevanceScore += 1
                    }
                }
            }
            if (!matched) return@mapNotNull null
            if (primary.id !in readArticleIds) relevanceScore += 2
            if (cluster.publisherCount > 1) relevanceScore += 2
            cluster to relevanceScore
        }

        return when (sortOption) {
            SearchSortOption.NEWEST -> filtered
                .sortedByDescending { it.first.primaryArticle.publishedEpochMillis }
                .map { it.first }
            SearchSortOption.RELEVANCE -> filtered
                .sortedWith(
                    compareByDescending<Pair<ArticleCluster, Int>> { it.second }
                        .thenByDescending { it.first.primaryArticle.publishedEpochMillis }
                )
                .map { it.first }
        }
    }

    fun extractTopicTokens(text: String): Set<String> {
        return normalizeText(text)
            .split(Regex("[\\s\\p{Punct}၊။“”‘’•—–()\\[\\]]+"))
            .asSequence()
            .map { it.trim() }
            .filter { token ->
                token.length >= 3 &&
                    token !in burmeseStopWords &&
                    token !in englishStopWords
            }
            .toSet()
    }

    private fun extractMeaningfulTokens(title: String, summary: String): Set<String> {
        val titleTokens = extractTopicTokens(title)
        if (titleTokens.size >= 4) return titleTokens
        val summaryTokens = extractTopicTokens(summary.take(160))
        return titleTokens + summaryTokens.take(6)
    }

    private fun isSameEventTokens(a: Set<String>, b: Set<String>): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        val intersection = a.count { it in b }
        if (intersection < 2) return false
        val jaccard = intersection.toDouble() / (a.size + b.size - intersection).toDouble()
        val overlapMin = intersection.toDouble() / kotlin.math.min(a.size, b.size).toDouble()
        return jaccard >= 0.34 || (intersection >= 3 && overlapMin >= 0.50)
    }

    private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val intersection = a.count { it in b }
        return intersection.toDouble() / (a.size + b.size - intersection).toDouble()
    }

    private fun normalizeTitle(title: String): String {
        return normalizeText(title)
            .replace(Regex("[\\p{Punct}၊။“”‘’•—–()\\[\\]\\s]+"), "")
    }

    private fun normalizeUrlForDedup(url: String): String {
        return url.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("#")
            .substringBefore("?utm_")
            .substringBefore("&utm_")
            .substringBefore("?fbclid=")
            .trimEnd('/')
            .lowercase(Locale.ROOT)
    }

    fun normalizeText(raw: String): String {
        val nfc = Normalizer.normalize(raw, Normalizer.Form.NFC)
        return nfc.lowercase(Locale.ROOT).trim()
    }
}

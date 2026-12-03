package com.example

import com.example.data.NewsClusterEngine
import com.example.model.DateFilterOption
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.SearchSortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsClusterEngineTest {

    private fun article(
        id: String,
        sourceId: String,
        sourceName: String,
        title: String,
        summary: String = title,
        content: String = summary,
        category: NewsCategory = NewsCategory.BURMA,
        publishedEpochMillis: Long,
        url: String = "https://example.com/$sourceId/$id"
    ) = NewsArticle(
        id = id,
        sourceId = sourceId,
        sourceName = sourceName,
        sourceWebsiteUrl = "https://example.com/$sourceId",
        category = category,
        title = title,
        summary = summary,
        content = content,
        articleUrl = url,
        imageUrl = null,
        publishedLabel = "1h ago",
        publishedEpochMillis = publishedEpochMillis,
        author = null
    )

    @Test
    fun `classifyCategory accurately detects politics economy business technology and world news`() {
        assertEquals(
            NewsCategory.TECHNOLOGY,
            NewsClusterEngine.classifyCategory(
                title = "Starlink internet and AI mobile cybersecurity tools expand",
                summary = "Digital software updates across regions",
                articleUrl = "https://example.com/tech",
                rawFeedCategories = emptyList(),
                fallbackCategory = NewsCategory.BURMA
            )
        )
        assertEquals(
            NewsCategory.ECONOMY,
            NewsClusterEngine.classifyCategory(
                title = "မြန်မာကျပ်ငွေလဲနှုန်းနှင့် ကုန်ဈေးနှုန်း မြင့်တက်",
                summary = "ဗဟိုဘဏ် ငွေကြေးမူဝါဒ",
                articleUrl = "https://example.com/econ",
                rawFeedCategories = emptyList(),
                fallbackCategory = NewsCategory.BURMA
            )
        )
        assertEquals(
            NewsCategory.BUSINESS,
            NewsClusterEngine.classifyCategory(
                title = "Major factory investment and corporate trade deal signed",
                summary = "Industrial market growth",
                articleUrl = "https://example.com/biz",
                rawFeedCategories = emptyList(),
                fallbackCategory = NewsCategory.BURMA
            )
        )
        assertEquals(
            NewsCategory.POLITICS,
            NewsClusterEngine.classifyCategory(
                title = "လွှတ်တော်နှင့် အစိုးရ ငြိမ်းချမ်းရေး ဆွေးနွေးပွဲ ကျင်းပ",
                summary = "နိုင်ငံရေး ပါတီများ တက်ရောက်",
                articleUrl = "https://example.com/pol",
                rawFeedCategories = emptyList(),
                fallbackCategory = NewsCategory.BURMA
            )
        )
        assertEquals(
            NewsCategory.WORLD,
            NewsClusterEngine.classifyCategory(
                title = "ASEAN and United Nations diplomats meet in Bangkok",
                summary = "Global leaders discuss regional cooperation",
                articleUrl = "https://example.com/world",
                rawFeedCategories = emptyList(),
                fallbackCategory = NewsCategory.BURMA
            )
        )
    }

    @Test
    fun `clusterAndDeduplicate groups multi-publisher event and preserves attribution`() {
        val now = 1_750_000_000_000L
        val report1 = article(
            id = "a1",
            sourceId = "irrawaddy_mm",
            sourceName = "ဧရာဝတီ",
            title = "ရန်ကုန်မြို့တွင် ငလျင်ဒဏ်ကြောင့် အဆောက်အအုံများ ထိခိုက်ပျက်စီး",
            publishedEpochMillis = now - 10_000L
        )
        val report2 = article(
            id = "a2",
            sourceId = "mizzima_mm",
            sourceName = "မဇ္ဈိမ",
            title = "ရန်ကုန်မြို့တွင် ငလျင်ဒဏ်ကြောင့် အဆောက်အအုံများ ထိခိုက်ပျက်စီးမှု ဖြစ်ပွား",
            publishedEpochMillis = now - 5_000L
        )
        val duplicateSamePublisher = article(
            id = "a3",
            sourceId = "mizzima_mm",
            sourceName = "မဇ္ဈိမ",
            title = "ရန်ကုန်မြို့တွင် ငလျင်ဒဏ်ကြောင့် အဆောက်အအုံများ ထိခိုက်ပျက်စီး",
            publishedEpochMillis = now - 8_000L
        )
        val distinctStory = article(
            id = "b1",
            sourceId = "dvb_mm",
            sourceName = "DVB",
            title = "မန္တလေး ဈေးကွက်တွင် ရွှေဈေးနှုန်း အတက်အကျ ရှိနေ",
            publishedEpochMillis = now - 20_000L
        )

        val clusters = NewsClusterEngine.clusterAndDeduplicate(
            listOf(report1, report2, duplicateSamePublisher, distinctStory)
        )

        assertEquals(2, clusters.size)
        val earthquakeCluster = clusters.first()
        assertEquals(2, earthquakeCluster.publisherCount)
        assertTrue(earthquakeCluster.hasMultiplePublishers)
        assertEquals(setOf("ဧရာဝတီ", "မဇ္ဈိမ"), earthquakeCluster.relatedReports.map { it.sourceName }.toSet())
        assertTrue(NewsClusterEngine.isImportantBreakingStory(earthquakeCluster))
    }

    @Test
    fun `filterAndSortClusters supports bilingual search date range and relevance sorting`() {
        val now = 1_750_000_000_000L
        val newerPartial = article(
            id = "1",
            sourceId = "src1",
            sourceName = "DVB",
            title = "Regional update summary",
            content = "Discussion mentioning technology policy briefly.",
            category = NewsCategory.TECHNOLOGY,
            publishedEpochMillis = now - 1_000L
        )
        val olderStrongHeadline = article(
            id = "2",
            sourceId = "src2",
            sourceName = "BBC မြန်မာ",
            title = "Technology breakthrough in Myanmar solar power",
            content = "Full report on technology innovation.",
            category = NewsCategory.TECHNOLOGY,
            publishedEpochMillis = now - 10_000L
        )
        val burmeseOld = article(
            id = "3",
            sourceId = "src3",
            sourceName = "ဧရာဝတီ",
            title = "နည်းပညာနှင့် အင်တာနက် တိုးချဲ့မှု",
            category = NewsCategory.TECHNOLOGY,
            publishedEpochMillis = now - (5L * 24L * 60L * 60L * 1000L)
        )

        val clusters = NewsClusterEngine.clusterAndDeduplicate(listOf(newerPartial, olderStrongHeadline, burmeseOld))

        val byRelevance = NewsClusterEngine.filterAndSortClusters(
            clusters = clusters,
            query = "technology",
            selectedCategory = NewsCategory.ALL,
            selectedSourceId = null,
            dateFilter = DateFilterOption.ALL_7_DAYS,
            unreadOnly = false,
            readArticleIds = emptySet(),
            sortOption = SearchSortOption.RELEVANCE,
            nowMillis = now
        )
        assertEquals(2, byRelevance.size)
        assertEquals("2", byRelevance.first().primaryArticle.id)

        val byNewest = NewsClusterEngine.filterAndSortClusters(
            clusters = clusters,
            query = "technology",
            selectedCategory = NewsCategory.ALL,
            selectedSourceId = null,
            dateFilter = DateFilterOption.TODAY,
            unreadOnly = false,
            readArticleIds = emptySet(),
            sortOption = SearchSortOption.NEWEST,
            nowMillis = now
        )
        assertEquals(2, byNewest.size)
        assertEquals("1", byNewest.first().primaryArticle.id)

        val burmeseMatch = NewsClusterEngine.filterAndSortClusters(
            clusters = clusters,
            query = "နည်းပညာ",
            selectedCategory = NewsCategory.TECHNOLOGY,
            selectedSourceId = "src3",
            dateFilter = DateFilterOption.ALL_7_DAYS,
            unreadOnly = false,
            readArticleIds = emptySet(),
            sortOption = SearchSortOption.NEWEST,
            nowMillis = now
        )
        assertEquals(1, burmeseMatch.size)
        assertEquals("3", burmeseMatch.first().primaryArticle.id)

        val todayOnlyAll = NewsClusterEngine.filterAndSortClusters(
            clusters = clusters,
            query = "",
            selectedCategory = NewsCategory.ALL,
            selectedSourceId = null,
            dateFilter = DateFilterOption.TODAY,
            unreadOnly = false,
            readArticleIds = emptySet(),
            sortOption = SearchSortOption.NEWEST,
            nowMillis = now
        )
        assertFalse(todayOnlyAll.any { it.primaryArticle.id == "3" })
    }
}

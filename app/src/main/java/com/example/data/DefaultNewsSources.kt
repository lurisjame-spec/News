package com.example.data

import com.example.model.NewsCategory
import com.example.model.NewsSource

object DefaultNewsSources {
    val presets: List<NewsSource> = listOf(
        NewsSource(
            id = "bbc_burmese",
            name = "BBC News မြန်မာ",
            websiteUrl = "https://www.bbc.com/burmese",
            feedUrl = "https://feeds.bbci.co.uk/burmese/rss.xml",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "dvb_burmese",
            name = "DVB Burmese",
            websiteUrl = "https://burmese.dvb.no",
            feedUrl = "https://burmese.dvb.no/feed",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "myanmar_now",
            name = "Myanmar Now",
            websiteUrl = "https://myanmar-now.org/mm/",
            feedUrl = "https://myanmar-now.org/mm/feed/",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "rfa_burmese",
            name = "RFA မြန်မာ",
            websiteUrl = "https://www.rfa.org/burmese",
            feedUrl = "https://www.rfa.org/burmese/rss2.xml",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "bbc_world",
            name = "BBC World",
            websiteUrl = "https://www.bbc.com/news/world",
            feedUrl = "https://feeds.bbci.co.uk/news/world/rss.xml",
            category = NewsCategory.WORLD,
            isDefault = true
        ),
        NewsSource(
            id = "bbc_tech",
            name = "BBC Technology",
            websiteUrl = "https://www.bbc.com/news/technology",
            feedUrl = "https://feeds.bbci.co.uk/news/technology/rss.xml",
            category = NewsCategory.SPORTS,
            isDefault = true
        ),
        NewsSource(
            id = "bbc_sport",
            name = "BBC Sport",
            websiteUrl = "https://www.bbc.com/sport",
            feedUrl = "https://feeds.bbci.co.uk/sport/rss.xml",
            category = NewsCategory.SPORTS,
            isDefault = true
        )
    )
}

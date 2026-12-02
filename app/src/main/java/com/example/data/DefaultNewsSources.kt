package com.example.data

import com.example.model.NewsCategory
import com.example.model.NewsSource

object DefaultNewsSources {
    val presets: List<NewsSource> = listOf(
        NewsSource(
            id = "bbc_burmese",
            name = "BBC News Burmese",
            websiteUrl = "https://www.bbc.com/burmese",
            feedUrl = "https://feeds.bbci.co.uk/burmese/rss.xml",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "irrawaddy_burmese",
            name = "The Irrawaddy",
            websiteUrl = "https://burma.irrawaddy.com/category/news",
            feedUrl = "https://burma.irrawaddy.com/category/news/feed",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "bbc_world_politics",
            name = "BBC World Politics",
            websiteUrl = "https://www.bbc.com/news/world",
            feedUrl = "https://feeds.bbci.co.uk/news/world/rss.xml",
            category = NewsCategory.WORLD_POLITICS,
            isDefault = true
        ),
        NewsSource(
            id = "npr_world",
            name = "NPR World",
            websiteUrl = "https://www.npr.org/sections/world",
            feedUrl = "https://feeds.npr.org/1004/rss.xml",
            category = NewsCategory.WORLD_POLITICS,
            isDefault = true
        ),
        NewsSource(
            id = "bbc_technology",
            name = "BBC Technology",
            websiteUrl = "https://www.bbc.com/news/technology",
            feedUrl = "https://feeds.bbci.co.uk/news/technology/rss.xml",
            category = NewsCategory.TECHNOLOGY,
            isDefault = true
        ),
        NewsSource(
            id = "the_verge",
            name = "The Verge",
            websiteUrl = "https://www.theverge.com",
            feedUrl = "https://www.theverge.com/rss/index.xml",
            category = NewsCategory.TECHNOLOGY,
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

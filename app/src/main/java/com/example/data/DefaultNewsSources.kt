package com.example.data

import com.example.model.NewsCategory
import com.example.model.NewsSource

object DefaultNewsSources {
    val removedEnglishSourceIds: Set<String> = setOf("bbc_world", "bbc_tech", "bbc_sport")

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
            id = "irrawaddy_burmese",
            name = "ဧရာဝတီ (Irrawaddy)",
            websiteUrl = "https://burma.irrawaddy.com",
            feedUrl = "https://burma.irrawaddy.com/feed",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "mizzima_burmese",
            name = "မဇ္ဈိမ (Mizzima)",
            websiteUrl = "https://mizzimaburmese.com",
            feedUrl = "https://mizzimaburmese.com/feed",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "khit_thit",
            name = "ရန်ကုန်ခေတ်သစ်",
            websiteUrl = "https://yktnews.com",
            feedUrl = "https://yktnews.com/feed",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "ludu_nway_oo",
            name = "လူထုနွေဦး",
            websiteUrl = "https://ludunwayoo.com",
            feedUrl = "https://ludunwayoo.com/feed",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "thanlwin_times",
            name = "သံလွင်တိုင်းမ်",
            websiteUrl = "https://thanlwintimes.com",
            feedUrl = "https://thanlwintimes.com/feed",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "kic_news",
            name = "KIC News (ကရင်)",
            websiteUrl = "https://kicnews.org",
            feedUrl = "https://kicnews.org/feed",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "shan_news",
            name = "SHAN News (သျှမ်း)",
            websiteUrl = "https://burmese.shannews.org",
            feedUrl = "https://burmese.shannews.org/feed",
            category = NewsCategory.BURMA,
            isDefault = true
        ),
        NewsSource(
            id = "moemaka",
            name = "မိုးမခ (MoeMaKa)",
            websiteUrl = "https://moemaka.com",
            feedUrl = "https://moemaka.com/feeds/posts/default",
            category = NewsCategory.BURMA,
            isDefault = true
        )
    )
}

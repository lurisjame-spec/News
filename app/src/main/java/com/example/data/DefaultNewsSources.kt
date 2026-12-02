package com.example.data

import com.example.model.FacebookPageSource
import com.example.model.NewsSource

object DefaultNewsSources {
    // Only Facebook sources are included by default per user request
    val presets: List<NewsSource> = emptyList()

    val defaultFacebookPages: List<FacebookPageSource> = listOf(
        FacebookPageSource(
            id = "fb_featured_page",
            name = "Facebook Page #1",
            pageUrl = "https://www.facebook.com/share/1AJr3PqEPw/",
            isDefault = true
        )
    )
}

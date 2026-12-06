package com.mewori.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkPreviewFetcherTest {

    @Test
    fun parseHtmlMetadata_extractsOpenGraphAndResolvesRelativeImage() {
        val html = """
            <html>
              <head>
                <meta property="og:site_name" content="GitHub" />
                <meta content="tempestian/Mewori &amp; Planner" property="og:title" />
                <meta property="og:description" content="Local-first planner &#8212; zero tracking." />
                <meta property="og:image" content="/assets/preview.png" />
              </head>
            </html>
        """.trimIndent()

        val meta = LinkPreviewFetcher.parseHtmlMetadata(html, "https://github.com/tempestian/Mewori")
        assertEquals("GitHub", meta.siteName)
        assertEquals("tempestian/Mewori & Planner", meta.title)
        assertEquals("Local-first planner — zero tracking.", meta.description)
        assertEquals("https://github.com/assets/preview.png", meta.imageUrl)
    }

    @Test
    fun parseHtmlMetadata_fallsBackToTwitterAndTitleTags() {
        val html = """
            <html>
              <head>
                <title>Example Page &#x2013; Notes</title>
                <meta name="twitter:description" content="Fast summary here" />
                <meta name="twitter:image:src" content="https://cdn.example.com/thumb.jpg" />
                <meta name="twitter:site" content="@mewori" />
              </head>
            </html>
        """.trimIndent()

        val meta = LinkPreviewFetcher.parseHtmlMetadata(html, "https://example.com/post")
        assertEquals("mewori", meta.siteName)
        assertEquals("Example Page – Notes", meta.title)
        assertEquals("Fast summary here", meta.description)
        assertEquals("https://cdn.example.com/thumb.jpg", meta.imageUrl)
    }
}

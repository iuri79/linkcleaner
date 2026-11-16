package com.linkcleaner.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkSanitizerTest {

    private fun clean(text: String) = LinkSanitizer.clean(text)

    @Test
    fun `youtube link loses everything after the question mark`() {
        val result = clean("https://www.youtube.com/live/ZZ1g2nxoaJc?is=HYoSlorx8rCcH-_m")

        assertEquals("https://www.youtube.com/live/ZZ1g2nxoaJc", result.text)
        assertEquals(1, result.sanitizedLinks)
        assertEquals(1, result.inspectedLinks)
        assertTrue(result.changed)
    }

    @Test
    fun `instagram link loses everything after the last slash`() {
        val result = clean("https://www.instagram.com/reel/Dd-b_iHsTLv/?stkn=MWU0a2EzdXFqdnI2bw==")

        assertEquals("https://www.instagram.com/reel/Dd-b_iHsTLv", result.text)
        assertEquals(1, result.sanitizedLinks)
    }

    @Test
    fun `instagram home link without a path keeps only the host`() {
        val result = clean("https://www.instagram.com/?stkn=MWU0a2EzdXFqdnI2bw==")

        assertEquals("https://www.instagram.com", result.text)
        assertTrue(result.changed)
    }

    @Test
    fun `instagram fragment without a trailing slash keeps the path`() {
        val result = clean("https://www.instagram.com/reel/Dd-b_iHsTLv#media_id=1")

        assertEquals("https://www.instagram.com/reel/Dd-b_iHsTLv", result.text)
        assertTrue(result.changed)
    }

    @Test
    fun `short youtube links are cleaned as well`() {
        val result = clean("https://youtu.be/ZZ1g2nxoaJc?si=HYoSlorx8rCcH-_m")

        assertEquals("https://youtu.be/ZZ1g2nxoaJc", result.text)
        assertTrue(result.changed)
    }

    @Test
    fun `spotify track loses the referral payload`() {
        val result = clean(
            "https://open.spotify.com/track/4lX2Guk3bdPKPovW5qgemu?si=VobnIlKyRDGm-uCNJgrh6A&utm_source=copy-link"
        )

        assertEquals("https://open.spotify.com/track/4lX2Guk3bdPKPovW5qgemu", result.text)
        assertEquals(1, result.sanitizedLinks)
        assertEquals(1, result.inspectedLinks)
        assertTrue(result.changed)
    }

    @Test
    fun `spotify playlist and album links lose the query too`() {
        assertEquals(
            "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M",
            clean("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=abc").text,
        )
        assertEquals(
            "https://open.spotify.com/intl-pt/album/1DFixLWuPkv3KT3TnV35m3",
            clean("https://open.spotify.com/intl-pt/album/1DFixLWuPkv3KT3TnV35m3?si=abc&utm_source=copy-link").text,
        )
    }

    @Test
    fun `spotify home link without a path keeps only the host`() {
        assertEquals(
            "https://open.spotify.com",
            clean("https://open.spotify.com/?si=abc").text,
        )
    }

    @Test
    fun `x status link loses the referral payload`() {
        val result = clean(
            "https://x.com/kmendoncafilho/status/2120922560497955245?a=HhksLjlTuFCRRohPwro&s=19"
        )

        assertEquals("https://x.com/kmendoncafilho/status/2120922560497955245", result.text)
        assertEquals(1, result.sanitizedLinks)
        assertEquals(1, result.inspectedLinks)
        assertTrue(result.changed)
    }

    @Test
    fun `twitter links are cleaned as well`() {
        assertEquals(
            "https://twitter.com/kmendoncafilho/status/2120922560497955245",
            clean("https://twitter.com/kmendoncafilho/status/2120922560497955245?s=20&t=abc").text,
        )
    }

    @Test
    fun `x search keeps the query that carries the search term`() {
        assertEquals(
            "https://x.com/search?q=openai",
            clean("https://x.com/search?q=openai&src=typed_query&f=live").text,
        )
    }

    @Test
    fun `x profile link drops the referral payload`() {
        assertEquals(
            "https://x.com/kmendoncafilho",
            clean("https://x.com/kmendoncafilho?s=21").text,
        )
    }

    @Test
    fun `spotify and x lookalike hosts are left untouched`() {
        val text = "https://open.spotify.com.evil.tv/track/1?si=1 https://x.com.evil.tv/user/status/1?s=19"

        val result = clean(text)

        assertEquals(text, result.text)
        assertEquals(2, result.inspectedLinks)
        assertEquals(0, result.sanitizedLinks)
        assertFalse(result.changed)
    }

    @Test
    fun `mobile subdomains are recognized`() {
        assertEquals(
            "https://m.youtube.com/watch?v=abc",
            clean("https://m.youtube.com/watch?v=abc&t=42").text,
        )
    }

    @Test
    fun `host matching ignores case and trailing dot`() {
        assertEquals(
            "https://WWW.YouTube.com./watch?v=abc",
            clean("https://WWW.YouTube.com./watch?v=abc&t=1").text,
        )
    }

    @Test
    fun `youtube watch link keeps the video id and drops the rest`() {
        val result = clean("https://www.youtube.com/watch?v=ZZ1g2nxoaJc&t=42&si=HYoSlorx8rCcH-_m")

        assertEquals("https://www.youtube.com/watch?v=ZZ1g2nxoaJc", result.text)
        assertEquals(1, result.sanitizedLinks)
    }

    @Test
    fun `youtube playlist keeps the list and drops the fragment`() {
        assertEquals(
            "https://www.youtube.com/playlist?list=PL123",
            clean("https://www.youtube.com/playlist?list=PL123&si=abc#t=30").text,
        )
    }

    @Test
    fun `youtube link whose path holds the id loses the whole query`() {
        assertEquals(
            "https://www.youtube.com/shorts/Dd-b_iHsTLv",
            clean("https://www.youtube.com/shorts/Dd-b_iHsTLv?feature=share&t=30").text,
        )
    }

    @Test
    fun `a lookalike host is left untouched`() {
        val text = "https://notyoutube.com/watch?v=abc https://instagram.com.evil.tv/reel/x/?stkn=1"

        val result = clean(text)

        assertEquals(text, result.text)
        assertEquals(2, result.inspectedLinks)
        assertEquals(0, result.sanitizedLinks)
        assertFalse(result.changed)
    }

    @Test
    fun `text around the links is preserved`() {
        val text = "Olha esse video https://youtu.be/abc?si=xyz e esse reel " +
            "https://www.instagram.com/reel/Dd-b_iHsTLv/?stkn=abc valeu!"

        val result = clean(text)

        assertEquals(
            "Olha esse video https://youtu.be/abc e esse reel " +
                "https://www.instagram.com/reel/Dd-b_iHsTLv valeu!",
            result.text,
        )
        assertEquals(2, result.sanitizedLinks)
    }

    @Test
    fun `only the links carrying a payload are counted`() {
        val result = clean(
            "https://youtu.be/clean https://youtu.be/dirty?si=1 https://example.com/page?a=b"
        )

        assertEquals("https://youtu.be/clean https://youtu.be/dirty https://example.com/page?a=b", result.text)
        assertEquals(3, result.inspectedLinks)
        assertEquals(1, result.sanitizedLinks)
    }

    @Test
    fun `sentence punctuation stays outside the link`() {
        assertEquals(
            "Assista (https://youtu.be/abc).",
            clean("Assista (https://youtu.be/abc?si=1).").text,
        )
    }

    @Test
    fun `a balanced parenthesis inside the url is preserved`() {
        assertEquals(
            "https://en.wikipedia.org/wiki/Foo_(bar)",
            clean("https://en.wikipedia.org/wiki/Foo_(bar)").text,
        )
    }

    @Test
    fun `text without links is returned unchanged`() {
        val text = "nothing to see here, just words"

        val result = clean(text)

        assertEquals(text, result.text)
        assertEquals(0, result.inspectedLinks)
        assertFalse(result.changed)
    }

    @Test
    fun `a clean social link is not reported as changed`() {
        val result = clean(
            "https://youtu.be/ZZ1g2nxoaJc https://www.instagram.com/reel/Dd-b_iHsTLv " +
                "https://open.spotify.com/track/4lX2Guk3bdPKPovW5qgemu " +
                "https://x.com/kmendoncafilho/status/2120922560497955245"
        )

        assertEquals(
            "https://youtu.be/ZZ1g2nxoaJc https://www.instagram.com/reel/Dd-b_iHsTLv " +
                "https://open.spotify.com/track/4lX2Guk3bdPKPovW5qgemu " +
                "https://x.com/kmendoncafilho/status/2120922560497955245",
            result.text,
        )
        assertEquals(4, result.inspectedLinks)
        assertEquals(0, result.sanitizedLinks)
        assertFalse(result.changed)
    }

    @Test
    fun `cleaning twice is idempotent`() {
        val once = clean(
            "https://www.instagram.com/reel/Dd-b_iHsTLv/?stkn=abc " +
                "https://open.spotify.com/track/ID?si=abc https://x.com/user/status/1?s=19"
        ).text
        val twice = clean(once)

        assertEquals(once, twice.text)
        assertFalse(twice.changed)
    }
}
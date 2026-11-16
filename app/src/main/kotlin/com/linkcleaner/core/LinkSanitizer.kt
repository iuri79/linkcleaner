package com.linkcleaner.core

/**
 * Strips the referral / tracking payload from social links copied to the clipboard, leaving the
 * rest of the copied text byte for byte identical.
 *
 * Rules, applied to every `http(s)` URL found in the text:
 *  - YouTube (`youtube.com` and any subdomain, `youtu.be`): keeps only the parameters the link
 *    needs to open the video - `v` and `list` - and drops every other one (`si`, `feature`, `pp`,
 *    `t`, ...) plus the fragment, so a `/watch` link keeps working.
      `https://www.youtube.com/live/ZZ1g2nxoaJc?is=HYoSlorx8rCcH-_m`
      `https://www.youtube.com/live/ZZ1g2nxoaJc`
      `https://www.youtube.com/watch?v=abc&t=42&si=HYoSlorx8rCcH-_m`
      `https://www.youtube.com/watch?v=abc`
 *  - Instagram (`instagram.com` and any subdomain) and Spotify (`open.spotify.com`): everything from
 *    the first `?` or `#` is dropped, along with the `/` immediately in front of it, so the last path
 *    segment is never lost.
 *      `https://www.instagram.com/reel/Dd-b_iHsTLv/?stkn=MWU0a2EzdXFqdnI2bw==`
 *      `https://www.instagram.com/reel/Dd-b_iHsTLv`
 *      `https://www.instagram.com/?stkn=MWU0a2EzdXFqdnI2bw==`
 *      `https://www.instagram.com`
 *      `https://open.spotify.com/track/4lX2Guk3bdPKPovW5qgemu?si=VobnIlKyRDGm-uCNJgrh6A&utm_source=copy-link`
 *      `https://open.spotify.com/track/4lX2Guk3bdPKPovW5qgemu`
 *  - X (`x.com`, `twitter.com` and any subdomain): keeps only `q`, which carries a search, and drops
 *    every other parameter (`s`, `t`, `a`, `ref_src`, ...) plus the fragment, so a status link keeps
 *    working.
 *      `https://x.com/kmendoncafilho/status/2120922560497955245?a=HhksLjlTuFCRRohPwro&s=19`
 *      `https://x.com/kmendoncafilho/status/2120922560497955245`
 *      `https://x.com/search?q=openai&src=typed_query`
 *      `https://x.com/search?q=openai`
 *
 * Anything else - other hosts, bare domains, e-mail addresses, plain text - is left untouched.
 * Punctuation that merely closes a sentence (`https://youtu.be/abc?si=1).`) stays outside the link.
 */
object LinkSanitizer {

    private val URL = Regex("""https?://[^\s<>"'`]+""", RegexOption.IGNORE_CASE)
    private val YOUTUBE_HOSTS = setOf("youtube.com", "youtu.be")
    private val INSTAGRAM_HOSTS = setOf("instagram.com")
    private val SPOTIFY_HOSTS = setOf("open.spotify.com")
    private val X_HOSTS = setOf("x.com", "twitter.com")

    /** YouTube query parameters that carry the resource itself; the rest is referral noise. */
    private val YOUTUBE_RESOURCE_PARAMS = setOf("v", "list")

    /** X query parameters that carry the resource itself (`q` is the search term). */
    private val X_RESOURCE_PARAMS = setOf("q")

    /** Characters that start the query/fragment, i.e. the referral payload. */
    private val QUERY_OR_FRAGMENT = charArrayOf('?', '#')

    /** Punctuation that closes a sentence and therefore is not part of the URL. */
    private val PROSE_PUNCTUATION = charArrayOf(',', '.', ';', ':', '!', '"', '\'')

    private val BRACKETS = mapOf(')' to '(', ']' to '[', '}' to '{')

    private const val SCHEME_SEPARATOR = "://"

    /** Outcome of a [clean] pass. */
    data class Result(
        /** The text with every referral payload removed. */
        val text: String,
        /** How many links were inspected. */
        val inspectedLinks: Int,
        /** How many of them actually lost a referral payload. */
        val sanitizedLinks: Int,
    ) {
        val changed: Boolean get() = sanitizedLinks > 0
    }

    fun clean(text: String): Result {
        var inspected = 0
        var sanitized = 0
        val cleaned = URL.replace(text) { match ->
            inspected++
            val url = match.value
            val result = sanitizeUrl(url)
            if (result != url) sanitized++
            result
        }
        return Result(cleaned, inspected, sanitized)
    }

    /**
     * Returns [rawUrl] without its referral payload, or the very same string when the host is not
     * handled or the link carries no payload at all.
     */
    fun sanitizeUrl(rawUrl: String): String {
        val (url, trailingPunctuation) = splitTrailingPunctuation(rawUrl)
        val host = hostOf(url)
        val sanitized = when {
            host.isOneOf(YOUTUBE_HOSTS) -> url.keepOnlyQueryParams(YOUTUBE_RESOURCE_PARAMS)
            host.isOneOf(X_HOSTS) -> url.keepOnlyQueryParams(X_RESOURCE_PARAMS)
            host.isOneOf(INSTAGRAM_HOSTS) -> url.stripQueryAndFragment()
            host.isOneOf(SPOTIFY_HOSTS) -> url.stripQueryAndFragment()
            else -> url
        }
        return sanitized + trailingPunctuation
    }

    /** True when the host is one of [domains] or a subdomain of it - never a lookalike. */
    private fun String.isOneOf(domains: Set<String>): Boolean =
        domains.any { this == it || endsWith(".$it") }

    /**
     * Keeps only the parameters needed to open the link - `v` and `list` on YouTube, `q` on X - and
     * drops the rest (`si`, `feature`, `pp`, `t`, ...) along with the fragment.
     */
    private fun String.keepOnlyQueryParams(resourceParams: Set<String>): String {
        val queryStart = indexOf('?')
        if (queryStart < 0) return substringBefore('#')

        val kept = substring(queryStart + 1).substringBefore('#')
            .split('&')
            .filter { it.substringBefore('=') in resourceParams }
        return if (kept.isEmpty()) {
            substring(0, queryStart)
        } else {
            substring(0, queryStart + 1) + kept.joinToString("&")
        }
    }

    private fun String.stripQueryAndFragment(): String {
        val payload = indexOfFirst { it in QUERY_OR_FRAGMENT }
        if (payload < 0) return this

        // A '/' right in front of the payload (`/reel/Dd-b_iHsTLv/?stkn=`) only opened the payload:
        // drop it too. Without that slash the path ends right before the payload and is kept whole,
        // so a link such as `/reel/Dd-b_iHsTLv#media_id=1` does not lose its last segment.
        return if (this[payload - 1] == '/') substring(0, payload - 1) else substring(0, payload)
    }

    /** Lower-cased host of [url], without userinfo, port or trailing dot. */
    private fun hostOf(url: String): String {
        val start = (url.indexOf(SCHEME_SEPARATOR) + SCHEME_SEPARATOR.length).coerceAtLeast(0)
        return url.substring(start, hostEndIndex(url))
            .substringAfter('@')
            .substringBefore(':')
            .trimEnd('.')
            .lowercase()
    }

    /** Index of the first character after the host - the `/` that opens the path, `?`, `#` or the end. */
    private fun hostEndIndex(url: String): Int {
        var index = (url.indexOf(SCHEME_SEPARATOR) + SCHEME_SEPARATOR.length).coerceAtLeast(0)
        while (index < url.length && url[index] != '/' && url[index] != '?' && url[index] != '#') {
            index++
        }
        return index
    }

    /** Splits [url] into the link itself and the sentence punctuation that trails it. */
    private fun splitTrailingPunctuation(url: String): Pair<String, String> {
        var end = url.length
        while (end > 0) {
            val char = url[end - 1]
            val isProse = char in PROSE_PUNCTUATION
            val isUnbalancedBracket = BRACKETS[char]?.let { closer ->
                url.substring(0, end).count { it == char } > url.substring(0, end).count { it == closer }
            } ?: false
            if (!isProse && !isUnbalancedBracket) break
            end--
        }
        return url.substring(0, end) to url.substring(end)
    }
}
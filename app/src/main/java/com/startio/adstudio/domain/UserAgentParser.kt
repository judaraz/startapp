package com.startio.adstudio.domain

import com.startio.adstudio.model.TargetingProfile

object UserAgentParser {
    val DEFAULT_USER_AGENTS: String = listOf(
        "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 14; SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 14; 23116PN5BC) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.100 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 13; CPH2449) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.6613.146 Mobile Safari/537.36"
    ).joinToString(",\n")

    const val FALLBACK_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36"

    private val ANDROID_VERSION_REGEX = Regex("""Android\s+([\d.]+)""", RegexOption.IGNORE_CASE)
    private val MODEL_REGEX = Regex("""Android\s+[\d.]+;\s*([^)]+)\)""", RegexOption.IGNORE_CASE)
    private val CHROME_VERSION_REGEX = Regex("""Chrome/([\d.]+)""", RegexOption.IGNORE_CASE)
    private val BUILD_SUFFIX_REGEX = Regex("""\s+Build/.*$""", RegexOption.IGNORE_CASE)
    private val BUILD_PREFIX_REGEX = Regex("""^Build/""", RegexOption.IGNORE_CASE)

    /**
     * Splits comma-separated or newline-separated User-Agent strings while respecting parentheses
     * such as "(KHTML, like Gecko)" so standard UA strings stay intact.
     */
    fun parseCommaSeparatedUserAgents(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()

        val results = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 0

        for (ch in raw) {
            when {
                ch == '(' -> {
                    depth++
                    current.append(ch)
                }
                ch == ')' -> {
                    if (depth > 0) depth--
                    current.append(ch)
                }
                (ch == ',' || ch == '\n') && depth == 0 -> {
                    val trimmed = current.toString().trim()
                    if (trimmed.isNotEmpty()) {
                        results.add(trimmed)
                    }
                    current.clear()
                }
                else -> current.append(ch)
            }
        }

        val tail = current.toString().trim()
        if (tail.isNotEmpty()) {
            results.add(tail)
        }

        return results
    }

    fun extractUaSummary(ua: String, browserPrefix: String = "Chrome"): TargetingProfile {
        val androidMatch = ANDROID_VERSION_REGEX.find(ua)
        val modelMatch = MODEL_REGEX.find(ua)
        val chromeMatch = CHROME_VERSION_REGEX.find(ua)

        var deviceModel = "Generic Android"
        val rawModelGroup = modelMatch?.groupValues?.getOrNull(1)
        if (!rawModelGroup.isNullOrBlank()) {
            val parts = rawModelGroup
                .split(';')
                .map { it.trim() }
                .filter { it.isNotEmpty() && !BUILD_PREFIX_REGEX.containsMatchIn(it) && it != "wv" && it != "K" }
            if (parts.isNotEmpty()) {
                deviceModel = parts.last().replace(BUILD_SUFFIX_REGEX, "")
            }
        }

        val osVersion = androidMatch?.groupValues?.getOrNull(1)?.let { "Android $it" } ?: "Android OS"
        val browserEngine = chromeMatch?.groupValues?.getOrNull(1)?.split('.')?.firstOrNull()
            ?.let { "$browserPrefix $it" } ?: "Android WebView"

        return TargetingProfile(
            osVersion = osVersion,
            deviceModel = deviceModel,
            browserEngine = browserEngine
        )
    }
}

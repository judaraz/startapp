package com.startio.adstudio

import android.content.Context
import android.webkit.WebSettings
import java.util.concurrent.atomic.AtomicInteger

object UserAgentRotator {
    private val rotationCounter = AtomicInteger(0)
    @Volatile
    private var userAgents: List<String> = emptyList()

    fun updateFromCommaSeparated(rawInput: String) {
        userAgents = parseCommaSeparated(rawInput)
        rotationCounter.set(0)
    }

    fun getPoolSize(): Int = userAgents.size

    fun nextUserAgent(context: Context): String {
        if (userAgents.isEmpty()) {
            return WebSettings.getDefaultUserAgent(context)
        }
        val idx = Math.floorMod(rotationCounter.getAndIncrement(), userAgents.size)
        val selected = userAgents[idx]
        applyToRuntime(selected)
        return selected
    }

    private fun applyToRuntime(userAgent: String) {
        System.setProperty("http.agent", userAgent)
    }

    fun parseCommaSeparated(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val result = mutableListOf<String>()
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
                    val candidate = current.toString().trim()
                    if (candidate.isNotEmpty()) result.add(candidate)
                    current.clear()
                }
                else -> current.append(ch)
            }
        }

        val tail = current.toString().trim()
        if (tail.isNotEmpty()) result.add(tail)
        return result
    }
}

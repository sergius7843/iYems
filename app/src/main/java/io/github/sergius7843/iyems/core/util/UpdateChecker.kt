package io.github.sergius7843.iyems.core.util

import io.github.sergius7843.iyems.BuildConfig
import io.github.sergius7843.iyems.core.config.AppLinks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(val latestVersion: String, val releaseUrl: String) : UpdateCheckResult
    data object NoReleasesYet : UpdateCheckResult
    data object Error : UpdateCheckResult
}

/**
 * Manual-only GitHub Releases update checker using standard HttpURLConnection.
 * Never invoked automatically or in the background.
 */
object UpdateChecker {

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(AppLinks.GITHUB_RELEASES_API_URL)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "iYems-Android/${BuildConfig.VERSION_NAME}")
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateCheckResult.NoReleasesYet
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            val htmlUrl = json.optString("html_url").trim().ifBlank { AppLinks.GITHUB_RELEASES_URL }

            if (tagName.isBlank()) {
                return@withContext UpdateCheckResult.NoReleasesYet
            }

            if (isRemoteNewer(remote = tagName, local = currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    latestVersion = tagName,
                    releaseUrl = htmlUrl
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Semantic version comparator supporting optional leading 'v' and pre-release tags
     * (e.g., "1.0.0" > "0.1.0-alpha", "0.1.0" > "0.1.0-alpha").
     */
    fun isRemoteNewer(remote: String, local: String): Boolean {
        val parsedRemote = parseSemVer(remote)
        val parsedLocal = parseSemVer(local)

        val maxLen = maxOf(parsedRemote.numbers.size, parsedLocal.numbers.size)
        for (i in 0 until maxLen) {
            val r = parsedRemote.numbers.getOrElse(i) { 0 }
            val l = parsedLocal.numbers.getOrElse(i) { 0 }
            if (r != l) return r > l
        }

        // Same numeric version: stable beats pre-release
        return when {
            parsedRemote.preRelease.isEmpty() && parsedLocal.preRelease.isNotEmpty() -> true
            parsedRemote.preRelease.isNotEmpty() && parsedLocal.preRelease.isEmpty() -> false
            else -> parsedRemote.preRelease > parsedLocal.preRelease
        }
    }

    private data class SemVer(val numbers: List<Int>, val preRelease: String)

    private fun parseSemVer(raw: String): SemVer {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
        val parts = clean.split('-', limit = 2)
        val numbers = parts[0].split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val pre = parts.getOrElse(1) { "" }
        return SemVer(numbers, pre)
    }
}

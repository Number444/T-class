package com.xingheyuzhuan.shiguangschedule.data.api.update

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CnbReleaseListResponse(
    @SerialName("releases")
    val releases: List<CnbReleaseItem> = emptyList(),
)

@Serializable
data class CnbReleaseItem(
    @SerialName("tag_ref")
    val tagRef: String = "",
    @SerialName("title")
    val title: String = "",
    @SerialName("body")
    val body: String = "",
    @SerialName("is_prerelease")
    val isPrerelease: Boolean = false,
    @SerialName("is_draft")
    val isDraft: Boolean = false,
    @SerialName("published_at")
    val publishedAt: String = "",
    @SerialName("assets")
    val assets: List<CnbReleaseAsset> = emptyList(),
)

@Serializable
data class CnbReleaseAsset(
    @SerialName("name")
    val name: String = "",
    @SerialName("path")
    val path: String = "",
    @SerialName("size_in_byte")
    val sizeInBytes: Long = 0L,
)

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val hasUpdate: Boolean,
)

/**
 * 基于 CNB 公开仓库 Release 的免登录应用更新检查器。
 */
object AppUpdateChecker {
    const val CNB_REPO_BASE_URL = "https://cnb.cool/Number4444/T-class"
    const val CNB_RELEASES_PAGE_URL = "$CNB_REPO_BASE_URL/-/releases"
    private const val CNB_RELEASES_API_URL = "$CNB_RELEASES_PAGE_URL?page=1&page_size=10"
    private const val CNB_WEB_JSON_ACCEPT = "application/vnd.cnb.web+json"

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val client by lazy {
        HttpClient {
            install(HttpTimeout) {
                requestTimeoutMillis = 12_000
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 10_000
            }
        }
    }

    fun extractTagName(tagRef: String): String =
        tagRef.trim().removePrefix("refs/tags/").trim()

    fun normalizeVersion(raw: String): String =
        extractTagName(raw).removePrefix("v").removePrefix("V").trim()

    fun buildReleaseUrl(tagName: String): String {
        val cleanTag = extractTagName(tagName)
        return if (cleanTag.isBlank()) CNB_RELEASES_PAGE_URL else "$CNB_RELEASES_PAGE_URL/tag/$cleanTag"
    }

    /**
     * 按语义化版本号比较（仅比较主/次/修订数字段，忽略预发布后缀）。
     * 返回 > 0 表示 a > b，0 表示相等，< 0 表示 a < b。
     */
    fun compareVersions(a: String, b: String): Int {
        val partsA = parseNumericSegments(normalizeVersion(a))
        val partsB = parseNumericSegments(normalizeVersion(b))
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun parseNumericSegments(version: String): List<Int> {
        val core = version.substringBefore('-').substringBefore('+').trim()
        if (core.isEmpty()) return emptyList()
        return core.split('.').map { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    fun selectLatestRelease(releases: List<CnbReleaseItem>): CnbReleaseItem? {
        return releases
            .asSequence()
            .filter { !it.isDraft && !it.isPrerelease && extractTagName(it.tagRef).isNotBlank() }
            .maxWithOrNull { a, b ->
                compareVersions(a.tagRef, b.tagRef)
            }
    }

    fun evaluateUpdate(currentVersion: String, latest: CnbReleaseItem): AppUpdateInfo {
        val tagName = extractTagName(latest.tagRef)
        val normalizedCurrent = normalizeVersion(currentVersion)
        val normalizedLatest = normalizeVersion(tagName)
        val hasUpdate = compareVersions(normalizedLatest, normalizedCurrent) > 0
        return AppUpdateInfo(
            currentVersion = normalizedCurrent,
            latestVersion = normalizedLatest,
            tagName = tagName,
            title = latest.title.ifBlank { "T-class $tagName" },
            releaseNotes = latest.body.trim(),
            releaseUrl = buildReleaseUrl(tagName),
            hasUpdate = hasUpdate,
        )
    }

    suspend fun checkLatestRelease(currentVersion: String): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        try {
            val response = client.get(CNB_RELEASES_API_URL) {
                header("Accept", CNB_WEB_JSON_ACCEPT)
            }
            if (!response.status.isSuccess()) {
                return@withContext Result.failure(IllegalStateException("HTTP ${response.status.value}"))
            }
            val rawJson = response.bodyAsText()
            val payload = json.decodeFromString(CnbReleaseListResponse.serializer(), rawJson)
            val latest = selectLatestRelease(payload.releases)
                ?: return@withContext Result.failure(IllegalStateException("CNB 仓库暂无已发布的正式版本"))
            Result.success(evaluateUpdate(currentVersion, latest))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }
}

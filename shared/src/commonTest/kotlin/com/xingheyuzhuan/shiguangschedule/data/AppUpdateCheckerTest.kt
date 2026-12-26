package com.xingheyuzhuan.shiguangschedule.data

import com.xingheyuzhuan.shiguangschedule.data.api.update.AppUpdateChecker
import com.xingheyuzhuan.shiguangschedule.data.api.update.CnbReleaseItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppUpdateCheckerTest {

    @Test
    fun versionComparisonHandlesPrefixAndMultiDigitSegments() {
        assertEquals(0, AppUpdateChecker.compareVersions("0.2.3", "v0.2.3"))
        assertEquals(0, AppUpdateChecker.compareVersions("refs/tags/v0.2.3", "0.2.3"))
        assertTrue(AppUpdateChecker.compareVersions("v0.2.10", "0.2.2") > 0)
        assertTrue(AppUpdateChecker.compareVersions("1.0.0", "0.9.9") > 0)
        assertTrue(AppUpdateChecker.compareVersions("0.2.2", "0.2.3") < 0)
    }

    @Test
    fun selectLatestReleaseIgnoresDraftsAndPrereleases() {
        val releases = listOf(
            CnbReleaseItem(tagRef = "refs/tags/v0.3.0-beta.1", isPrerelease = true),
            CnbReleaseItem(tagRef = "refs/tags/v0.4.0", isDraft = true),
            CnbReleaseItem(tagRef = "refs/tags/v0.2.1"),
            CnbReleaseItem(tagRef = "refs/tags/v0.2.3", title = "T-class v0.2.3", body = "New update checker"),
            CnbReleaseItem(tagRef = "refs/tags/v0.2.2"),
        )
        val latest = AppUpdateChecker.selectLatestRelease(releases)
        assertNotNull(latest)
        assertEquals("refs/tags/v0.2.3", latest.tagRef)
    }

    @Test
    fun selectLatestReleaseReturnsNullWhenOnlyDraftOrEmpty() {
        assertNull(AppUpdateChecker.selectLatestRelease(emptyList()))
        assertNull(
            AppUpdateChecker.selectLatestRelease(
                listOf(CnbReleaseItem(tagRef = "refs/tags/v0.2.3", isDraft = true))
            )
        )
    }

    @Test
    fun evaluateUpdateBuildsCnbReleaseUrlAndFlag() {
        val latest = CnbReleaseItem(
            tagRef = "refs/tags/v0.2.4",
            title = "T-class v0.2.4",
            body = "  - Fix bug  ",
        )
        val info = AppUpdateChecker.evaluateUpdate("0.2.3", latest)
        assertTrue(info.hasUpdate)
        assertEquals("0.2.3", info.currentVersion)
        assertEquals("0.2.4", info.latestVersion)
        assertEquals("https://cnb.cool/Number4444/T-class/-/releases/tag/v0.2.4", info.releaseUrl)
        assertEquals("- Fix bug", info.releaseNotes)

        val same = AppUpdateChecker.evaluateUpdate("0.2.4", latest)
        assertFalse(same.hasUpdate)
    }
}

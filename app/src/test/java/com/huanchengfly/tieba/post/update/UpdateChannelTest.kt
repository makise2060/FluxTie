package com.huanchengfly.tieba.post.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateChannelTest {
    @Test
    fun stableOnlyAcceptsPublishedStableVersions() {
        val stable = GitHubRelease(tagName = "v1.6.0")
        val releases = listOf(
            GitHubRelease(tagName = "v2.0.0", draft = true),
            GitHubRelease(tagName = "v1.8.0-beta.1"),
            GitHubRelease(tagName = "v1.7.0-beta.1", prerelease = true),
            GitHubRelease(tagName = "v1.5.0"),
            stable,
        )

        assertEquals(stable, UpdateChannel.STABLE.latestRelease(releases))
    }

    @Test
    fun betaChoosesTheNewestBetaBySemanticVersion() {
        val newest = GitHubRelease(tagName = "v1.7.0-beta.10", prerelease = true)
        val releases = listOf(
            GitHubRelease(tagName = "v2.0.0"),
            GitHubRelease(tagName = "v2.0.0-rc.1", prerelease = true),
            GitHubRelease(tagName = "v2.0.0-beta.1", prerelease = true, draft = true),
            GitHubRelease(tagName = "v1.7.0-beta.9", prerelease = true),
            newest,
            GitHubRelease(tagName = "not-a-version", prerelease = true),
        )

        assertEquals(newest, UpdateChannel.BETA.latestRelease(releases))
    }

    @Test
    fun betaDoesNotFallBackToOtherChannels() {
        val releases = listOf(GitHubRelease(tagName = "v1.6.0"), GitHubRelease(tagName = "v1.7.0-beta.1"))

        assertNull(UpdateChannel.BETA.latestRelease(releases))
    }

    @Test
    fun cacheRejectsStableReleasesThatWereSavedByTheOldBetaQuery() {
        val cached = UpdateCache(fetchedAt = 0L, prerelease = true, release = GitHubRelease(tagName = "v1.6.0"))
        val beta = GitHubRelease(tagName = "v1.6.1-beta.1", prerelease = true)

        assertFalse(cached.matches(UpdateChannel.BETA))
        assertFalse(cached.matches(UpdateChannel.STABLE))
        assertTrue(cached.copy(release = beta).matches(UpdateChannel.BETA))
    }
}

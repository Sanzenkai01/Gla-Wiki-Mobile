package br.com.gla.wiki.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubAppUpdaterTest {
    @Test
    fun comparesSemanticVersions() {
        assertTrue(GitHubAppUpdater.compareVersions("1.0.1", "1.0.0") > 0)
        assertEquals(0, GitHubAppUpdater.compareVersions("1.0", "1.0.0"))
    }

    @Test
    fun parsesReleaseWithOwnVerifiedApkAsset() {
        val json = """
            {
              "tag_name": "v1.0.1",
              "body": "Novos temas",
              "published_at": "2026-12-30T12:00:00Z",
              "assets": [
                {
                  "name": "app-release.apk",
                  "browser_download_url": "https://github.com/Sanzenkai01/Gla-Wiki-Mobile/releases/download/v1.0.1/app-release.apk"
                },
                {
                  "name": "app-release.apk.sha256",
                  "browser_download_url": "https://github.com/Sanzenkai01/Gla-Wiki-Mobile/releases/download/v1.0.1/app-release.apk.sha256"
                }
              ]
            }
        """.trimIndent()

        val root = org.json.JSONObject(json)
        val assets = root.getJSONArray("assets")
        assertTrue(GitHubAppUpdater.findApkAsset(assets) != null)
        assertTrue(GitHubAppUpdater.findChecksumAsset(assets) != null)
        val result = GitHubAppUpdater.parseLatestRelease(json, "1.0.0")
        assertTrue(result is AppUpdateCheckResult.Available)
        val update = (result as AppUpdateCheckResult.Available).update
        assertEquals("1.0.1", update.versionName)
        assertEquals("Novos temas", update.notes)
        assertTrue(update.apkUrl.endsWith("app-release.apk"))
        assertTrue(update.checksumUrl.endsWith("app-release.apk.sha256"))
    }

    @Test
    fun rejectsReleaseWithoutChecksum() {
        val json = """
            {
              "tag_name": "v1.0.1",
              "assets": [{
                "name": "app-release.apk",
                "browser_download_url": "https://github.com/Sanzenkai01/Gla-Wiki-Mobile/releases/download/v1.0.1/app-release.apk"
              }]
            }
        """.trimIndent()
        assertEquals(null, GitHubAppUpdater.parseLatestRelease(json, "1.0.0"))
    }
}

package com.estebancoloradogonzalez.sonus.architecture

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import java.io.File

/**
 * US-001 · AC6 — Autarquía verificable ([RNF-06] / Invariante 1 / ADR-010).
 *
 * Guards the app manifest against network and media-runtime permissions, and confirms
 * POST_NOTIFICATIONS is declared as the single runtime permission.
 */
class AutarkyManifestTest {
    private val manifest: String by lazy { readAppManifest() }

    @Test
    fun `does not declare the INTERNET permission`() {
        assertThat(manifest).doesNotContain("android.permission.INTERNET")
    }

    @Test
    fun `does not declare media runtime permissions`() {
        assertThat(manifest).doesNotContain("READ_MEDIA_AUDIO")
        assertThat(manifest).doesNotContain("READ_EXTERNAL_STORAGE")
    }

    @Test
    fun `declares POST_NOTIFICATIONS as the runtime permission`() {
        assertThat(manifest).contains("android.permission.POST_NOTIFICATIONS")
    }

    @Test
    fun `declares WAKE_LOCK when the audio must go on with the screen off`() {
        // Arrange
        val permission = "android.permission.WAKE_LOCK"

        // Act
        val declared = manifest

        // Assert
        assertThat(declared).contains(permission)
    }

    @Test
    fun `does not export the playback service when other apps could send it orders`() {
        // Arrange
        val path = "service/playback/src/main/AndroidManifest.xml"

        // Act
        val declared = readManifest(path)

        // Assert
        assertThat(declared).contains("android:name=\".PlaybackService\"")
        assertThat(declared).contains("android:exported=\"false\"")
        assertThat(declared).doesNotContain("android:exported=\"true\"")
    }

    private fun readAppManifest(): String = readManifest("app/src/main/AndroidManifest.xml")

    /** [path] is relative to the root project; the tests run from it or from the app module. */
    private fun readManifest(path: String): String {
        val candidates = listOf(File(path), File("../$path"))
        val file =
            candidates.firstOrNull { it.exists() }
                ?: error("$path not found from ${File("").absolutePath}")
        // Strip XML comments so the assertions target actual declarations, not documentation
        // (the manifest documents which permissions are deliberately absent).
        return file.readText().replace(COMMENT_REGEX, "")
    }

    private companion object {
        val COMMENT_REGEX = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
    }
}

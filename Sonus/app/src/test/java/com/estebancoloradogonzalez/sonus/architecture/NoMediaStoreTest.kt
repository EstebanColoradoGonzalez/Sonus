package com.estebancoloradogonzalez.sonus.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertEmpty
import org.junit.jupiter.api.Test

/**
 * US-002 AC8: the storage is only reached through SAF. No file imports media runtime permissions (ADR-003 / [CT-05] /
 * Invariant 1). Only `MediaStoreChangeSource` names `MediaStore`, to know that something changed, and reads nothing
 * from it (US-044).
 */
class NoMediaStoreTest {
    @Test
    fun `no file imports MediaStore or media runtime permissions when it is not the one that observes its changes`() {
        // Arrange
        val files = Konsist.scopeFromProject().files

        // Act
        val offenders =
            files.filter { file ->
                file.imports.any { import ->
                    (import.name.startsWith("android.provider.MediaStore") && file.name != OBSERVER) ||
                        import.name.contains("READ_MEDIA_AUDIO") ||
                        import.name.contains("READ_EXTERNAL_STORAGE")
                }
            }

        // Assert
        offenders.assertEmpty()
    }

    @Test
    fun `reads nothing from MediaStore when it observes its changes`() {
        // Arrange
        val observer = Konsist.scopeFromProject().files.filter { it.name == OBSERVER }

        // Act
        val readers = observer.filter { it.text.contains("query(") || it.text.contains("openInputStream(") }

        // Assert
        readers.assertEmpty()
    }

    private companion object {
        const val OBSERVER = "MediaStoreChangeSource"
    }
}

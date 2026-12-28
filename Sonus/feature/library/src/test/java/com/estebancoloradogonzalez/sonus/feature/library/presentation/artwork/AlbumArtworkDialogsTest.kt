package com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkReport
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AlbumArtworkDialogsTest {
    private fun reportOf(
        changed: Int,
        total: Int,
    ) = AlbumArtworkReport(isRemoval = false, changed, total, emptyList())

    @Test
    fun `agrees the title of the result when there is only one track`() {
        // Arrange
        val reports = listOf(reportOf(1, 1), reportOf(1, 4), reportOf(0, 1), reportOf(2, 4))

        // Act
        val titles = reports.map { it.titleRes() }

        // Assert
        assertThat(titles)
            .containsExactly(
                R.string.album_artwork_result_one_of_one,
                R.string.album_artwork_result_one,
                R.string.album_artwork_result_of_one,
                R.string.album_artwork_result,
            )
            .inOrder()
    }
}

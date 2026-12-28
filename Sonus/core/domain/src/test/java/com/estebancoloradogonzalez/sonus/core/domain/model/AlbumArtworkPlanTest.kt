package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AlbumArtworkPlanTest {
    private fun track(id: Long) = TrackViewBuilder().withId(id).withTitle("P$id")

    private fun List<TrackView>.plan(
        isRemoval: Boolean = false,
        trackInPlayerId: TrackId? = null,
        notEditable: Set<Long> = emptySet(),
    ) = toArtworkPlan(isRemoval, trackInPlayerId, filterNot { it.id in notEditable }.map { it.uri }.toSet())

    private fun AlbumArtworkPlan.exclusions() = entries.associate { it.trackId to it.exclusion }

    @Test
    fun `changes every track when none has a reason not to`() {
        // Arrange
        val tracks = listOf(track(1).build(), track(2).build())

        // Act
        val plan = tracks.plan()

        // Assert
        assertThat(plan.targets.map { it.trackId }).containsExactly(1L, 2L).inOrder()
        assertThat(plan.trackInPlayer).isNull()
    }

    @Test
    fun `tells why each track is left out when it cannot be changed`() {
        // Arrange
        val unplayable = track(3).withAvailability(TrackAvailability.UNSUPPORTED).build()
        val tracks = listOf(track(1).build(), track(2).build(), unplayable, track(4).build())

        // Act
        val plan = tracks.plan(trackInPlayerId = 1, notEditable = setOf(2))

        // Assert
        assertThat(plan.exclusions())
            .containsExactly(
                1L,
                UnchangedReason.IN_PLAYER,
                2L,
                UnchangedReason.FORMAT_NOT_EDITABLE,
                3L,
                UnchangedReason.UNPLAYABLE,
                4L,
                null,
            )
        assertThat(plan.trackInPlayer?.title).isEqualTo("P1")
    }

    @Test
    fun `tells only that it is in the player when a track has several reasons`() {
        // Arrange
        val tracks = listOf(track(1).withAvailability(TrackAvailability.UNSUPPORTED).build())

        // Act
        val plan = tracks.plan(trackInPlayerId = 1, notEditable = setOf(1))

        // Assert
        assertThat(plan.exclusions()).containsExactly(1L, UnchangedReason.IN_PLAYER)
    }

    @Test
    fun `does not mention the tracks without artwork when it is removed`() {
        // Arrange
        val tracks = listOf(track(1).build(), track(2).withEmbeddedArtwork(true).build())

        // Act
        val plan = tracks.plan(isRemoval = true, trackInPlayerId = 1)

        // Assert
        assertThat(plan.exclusions()).containsExactly(2L, null)
    }

    @Test
    fun `has nothing to change when the only track with artwork is in the player`() {
        // Arrange (US-043 QA-24 b)
        val tracks = listOf(track(1).withEmbeddedArtwork(true).build(), track(2).build())

        // Act
        val plan = tracks.plan(isRemoval = true, trackInPlayerId = 1)

        // Assert
        assertThat(plan.targets).isEmpty()
    }
}

package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class PlaylistOrderTest {
    /** A, B, C and D; X is the one that was not found. */
    private val order = PlaylistOrder(listOf(A, B, C, D))
    private val orderWithHidden = PlaylistOrder(listOf(A, X, B, C), hiddenIds = setOf(X))

    @Test
    fun `keeps the order of the others when a track is moved`() {
        // Arrange (US-036 QA-01)
        val moves = listOf(D to listOf(D, A, B, C), A to listOf(B, C, D, A), B to listOf(A, C, B, D))

        // Act
        val orders = moves.map { (moved, ordered) -> order.moving(ordered, moved) }

        // Assert
        assertThat(orders).containsExactlyElementsIn(moves.map { it.second }).inOrder()
    }

    @Test
    fun `keeps the place of a hidden track when another is moved around it`() {
        // Arrange (US-036 QA-15)
        val moves =
            listOf(
                A to listOf(B, C, A),
                C to listOf(A, C, B),
                C to listOf(C, A, B),
                B to listOf(B, A, C),
                A to listOf(B, A, C),
            )

        // Act
        val orders = moves.map { (moved, ordered) -> orderWithHidden.moving(ordered, moved) }

        // Assert
        assertThat(orders)
            .containsExactly(
                listOf(X, B, C, A),
                listOf(A, X, C, B),
                listOf(C, A, X, B),
                listOf(B, A, X, C),
                listOf(X, B, A, C),
            ).inOrder()
    }

    @Test
    fun `leaves the track after the hidden ones when it is moved to the end`() {
        // Arrange (US-036 RN-07)
        val endsHidden = PlaylistOrder(listOf(A, B, X), hiddenIds = setOf(X))

        // Act
        val moved = endsHidden.moving(listOf(B, A), movedTrackId = A)

        // Assert
        assertThat(moved).containsExactly(B, X, A).inOrder()
    }

    @Test
    fun `changes nothing when the track is left in its place`() {
        // Arrange (US-036 QA-04)
        val seen = listOf(A, B, C)

        // Act
        val moved = seen.map { orderWithHidden.moving(seen, movedTrackId = it) }

        // Assert
        assertThat(moved.distinct()).containsExactly(orderWithHidden.trackIds)
    }

    @Test
    fun `returns null when the list is not the one that is seen with that track moved`() {
        // Arrange (US-036 QA-08): a track left, one came back, the moved one is not there, another one moved, repeated
        val requests =
            listOf(
                D to listOf(D, A, B),
                D to listOf(D, A, B, C, X),
                X to listOf(A, B, C, D),
                D to listOf(D, B, A, C),
                D to listOf(D, D, A, B),
            )

        // Act
        val orders = requests.map { (moved, ordered) -> order.moving(ordered, moved) }

        // Assert
        assertThat(orders.distinct()).containsExactly(null)
    }

    private companion object {
        const val A = 40L
        const val B = 41L
        const val C = 42L
        const val D = 43L
        const val X = 49L
    }
}

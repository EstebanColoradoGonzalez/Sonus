package com.estebancoloradogonzalez.sonus.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.domain.model.ToggleAction
import com.estebancoloradogonzalez.sonus.feature.player.presentation.MiniPlayerActions
import com.estebancoloradogonzalez.sonus.feature.player.presentation.MiniPlayerUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Placement and touches of the mini-player (US-023), over content that is still loading. */
@RunWith(AndroidJUnit4::class)
class MiniPlayerScaffoldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val playing =
        MiniPlayerUiState(
            title = "Mi Primer Día Sin Ti",
            artistName = "Enanitos Verdes",
            artwork = null,
            progress = 0.25f,
            toggleAction = ToggleAction.PAUSE,
            isNextEnabled = true,
        )
    private val ended = playing.copy(toggleAction = ToggleAction.NONE, isNextEnabled = false)

    private var state by mutableStateOf<MiniPlayerUiState?>(playing)
    private var isCovered by mutableStateOf(false)
    private val touches = mutableListOf<String>()

    @Test
    fun placesTheBarBelowTheContent_whenThereIsASession() {
        // Arrange
        showScaffold()

        // Act
        val contentBottom = composeRule.onNodeWithTag(CONTENT).getUnclippedBoundsInRoot().bottom
        val barTop = composeRule.onNodeWithContentDescription(OPEN).getUnclippedBoundsInRoot().top

        // Assert
        composeRule.onNodeWithContentDescription(OPEN).assertIsDisplayed()
        assertEquals(barTop.value, contentBottom.value, 1f)
    }

    @Test
    fun leavesNoSpace_whenTheSessionIsClosed() {
        // Arrange
        showScaffold()
        val barBottom = composeRule.onNodeWithContentDescription(OPEN).getUnclippedBoundsInRoot().bottom

        // Act
        state = null
        val contentBottom = composeRule.onNodeWithTag(CONTENT).getUnclippedBoundsInRoot().bottom

        // Assert
        composeRule.onNodeWithContentDescription(OPEN).assertDoesNotExist()
        assertEquals(true, contentBottom >= barBottom)
    }

    @Test
    fun relaysOnlyTheTouchedControl_whenEachOneIsTouched() {
        // Arrange
        showScaffold()

        // Act
        composeRule.onNodeWithContentDescription(PAUSE).performClick()
        composeRule.onNodeWithContentDescription(NEXT).performClick()
        composeRule.onNodeWithContentDescription(OPEN).performTouchInput {
            down(centerLeft)
            up()
        }
        composeRule.waitForIdle()

        // Assert
        assertEquals(listOf(PAUSE, NEXT, OPEN), touches)
    }

    @Test
    fun doesNothing_whenTheDisabledNextIsTouched() {
        // Arrange
        state = ended
        showScaffold()

        // Act
        composeRule.onNodeWithContentDescription(NEXT).performTouchInput {
            down(center)
            up()
        }
        composeRule.waitForIdle()

        // Assert
        assertEquals(emptyList<String>(), touches)
    }

    @Test
    fun keepsNextInPlace_whenTheCentralButtonIsHidden() {
        // Arrange
        showScaffold()
        val initialBounds = composeRule.onNodeWithContentDescription(NEXT).getUnclippedBoundsInRoot()

        // Act
        state = ended
        val bounds = composeRule.onNodeWithContentDescription(NEXT).getUnclippedBoundsInRoot()

        // Assert
        composeRule.onNodeWithContentDescription(PAUSE).assertDoesNotExist()
        assertEquals(initialBounds, bounds)
    }

    @Test
    fun isOutOfReachOfTheScreenReader_whenTheScanOverlayCoversIt() {
        // Arrange
        showScaffold()

        // Act
        isCovered = true
        composeRule.waitForIdle()

        // Assert
        listOf(OPEN, PAUSE, NEXT).forEach { composeRule.onNodeWithContentDescription(it).assertDoesNotExist() }
    }

    private fun showScaffold() {
        composeRule.setContent {
            MiniPlayerScaffold(
                state = state,
                isCovered = isCovered,
                actions =
                    MiniPlayerActions(
                        onOpenPlayer = { touches += OPEN },
                        onTogglePlayPause = { touches += PAUSE },
                        onSkipToNext = { touches += NEXT },
                    ),
                notices = SnackbarHostState(),
            ) {
                Box(modifier = Modifier.fillMaxSize().testTag(CONTENT)) {
                    CircularProgressIndicator()
                }
            }
        }
    }

    private companion object {
        const val CONTENT = "content"
        const val OPEN = "Abrir reproductor, Mi Primer Día Sin Ti, Enanitos Verdes"
        const val PAUSE = "Pausar"
        const val NEXT = "Pista siguiente"
    }
}

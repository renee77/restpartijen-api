package nl.restpartijen.app.security.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The State pattern on its own: per event one state where it is allowed and one where it is not.
class AuthUiStateTest {
    @Test
    fun startGoesFromWaitingToSaving() {
        assertEquals(AuthUiState.Saving, AuthUiState.Waiting.onStart())
    }

    @Test
    fun startIsNotAllowedWhileBusyDoneOrOffering() {
        assertNull(AuthUiState.Saving.onStart())
        assertNull(AuthUiState.Done.onStart())
        assertNull(AuthUiState.OfferingFingerprint.onStart())
    }

    @Test
    fun answeringTheOfferGoesToSaving() {
        assertEquals(AuthUiState.Saving, AuthUiState.OfferingFingerprint.onOfferAnswered())
    }

    @Test
    fun thereIsNoOfferToAnswerWhileWaiting() {
        assertNull(AuthUiState.Waiting.onOfferAnswered())
    }

    @Test
    fun openingTheLoginScreenGoesFromLoginRequiredToWaiting() {
        assertEquals(AuthUiState.Waiting, AuthUiState.LoginRequired.onLoginScreenOpened())
    }

    @Test
    fun openingTheLoginScreenChangesNothingWhileSaving() {
        assertNull(AuthUiState.Saving.onLoginScreenOpened())
    }

    @Test
    fun showingTheErrorGoesFromErrorToWaiting() {
        assertEquals(AuthUiState.Waiting, AuthUiState.Error.onErrorShown())
    }

    @Test
    fun thereIsNoErrorToShowWhileWaiting() {
        assertNull(AuthUiState.Waiting.onErrorShown())
    }
}

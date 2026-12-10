package nl.restpartijen.app.core.session

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KeysetTrustTest {
    @Test
    fun noKeysetYetIsTrusted() {
        assertTrue(keysetIsTrusted(hasKeyset = false, isMarked = false))
    }

    @Test
    fun aMarkedKeysetIsTrusted() {
        assertTrue(keysetIsTrusted(hasKeyset = true, isMarked = true))
    }

    @Test
    fun aKeysetWithoutTheMarkIsNotTrusted() {
        assertFalse(keysetIsTrusted(hasKeyset = true, isMarked = false))
    }
}

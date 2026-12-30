package br.com.gla.wiki.ui.opening

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpeningAnimationDecisionTest {
    @Test
    fun showsOnlyForANewLauncherInstanceWithAnimations() {
        assertTrue(shouldShowOpeningAnimation(true, true, true))
        assertFalse(shouldShowOpeningAnimation(false, true, true))
        assertFalse(shouldShowOpeningAnimation(true, false, true))
        assertFalse(shouldShowOpeningAnimation(true, true, false))
    }
}

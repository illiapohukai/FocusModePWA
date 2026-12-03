package app.focusmodeplus

import androidx.compose.ui.input.InputMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v23 Plus sheet: focus returns to the Plus action only for keyboard and screen-reader users. */
class NavigationMotionV23Test {
    @Test fun focusReturnsToPlusForKeyboardAndTalkBackOnly() {
        assertTrue(shouldRestoreFocus(InputMode.Keyboard, touchExploration = false))
        assertTrue(shouldRestoreFocus(InputMode.Touch, touchExploration = true))
        assertFalse(shouldRestoreFocus(InputMode.Touch, touchExploration = false))
    }
}

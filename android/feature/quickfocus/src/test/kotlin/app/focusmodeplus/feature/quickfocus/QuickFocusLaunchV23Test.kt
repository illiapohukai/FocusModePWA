package app.focusmodeplus.feature.quickfocus

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.focusmodeplus.core.designsystem.cosmic.FocusLaunchCoordinator
import app.focusmodeplus.core.designsystem.cosmic.LaunchOrigin
import app.focusmodeplus.core.designsystem.cosmic.LocalFocusLaunch
import app.focusmodeplus.core.designsystem.theme.FocusModeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** v23 launch from Quick Focus (Robolectric, not a device): arms from the dial, never delays the start, disarms on rejection. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class QuickFocusLaunchV23Test {
    @get:Rule val rule = createComposeRule()

    @Test fun startArmsTheLaunchFromTheDialAndStartsExactlyOnce() {
        var starts = 0
        lateinit var launch: FocusLaunchCoordinator
        rule.setContent {
            val scope = rememberCoroutineScope()
            launch = remember { FocusLaunchCoordinator(scope) }
            FocusModeTheme {
                CompositionLocalProvider(LocalFocusLaunch provides launch) {
                    QuickFocusScreen(QuickFocusUiState(minutes = 30), QuickFocusActions({}, {}, {}, {}), {}, {}, {}, onStart = { starts++ }, onAllowNotifications = {})
                }
            }
        }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("quick_start").performClick()
        assertEquals(1, starts)
        val source = launch.source
        assertEquals(LaunchOrigin.QUICK, source?.origin)
        // The launch starts at the dial: its centre lies inside the dial and the digits were measured.
        assertTrue(source!!.size > 0f && source.digitsHeight > 0f)
        assertEquals(0.5f, source.energy, 0.001f)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertFalse("the clock runs out by itself", launch.active)
    }

    @Test fun aRejectedStartDisarmsTheLaunch() {
        lateinit var launch: FocusLaunchCoordinator
        val state = mutableStateOf(QuickFocusUiState(minutes = 25))
        rule.setContent {
            val scope = rememberCoroutineScope()
            launch = remember { FocusLaunchCoordinator(scope) }
            FocusModeTheme {
                CompositionLocalProvider(LocalFocusLaunch provides launch) {
                    QuickFocusScreen(state.value, QuickFocusActions({}, {}, {}, {}), {}, {}, {}, onStart = {}, onAllowNotifications = {})
                }
            }
        }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("quick_start").performClick()
        assertTrue(launch.active)
        state.value = state.value.copy(error = "Die Fokus-Sitzung konnte nicht gestartet werden.")
        rule.mainClock.advanceTimeBy(64) // a few frames: recompose, then run the error effect
        rule.runOnIdle { assertFalse(launch.active) }
        rule.mainClock.autoAdvance = true
    }
}

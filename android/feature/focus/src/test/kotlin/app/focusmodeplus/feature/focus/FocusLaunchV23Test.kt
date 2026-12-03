package app.focusmodeplus.feature.focus

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.focusmodeplus.core.designsystem.cosmic.FocusLaunchCoordinator
import app.focusmodeplus.core.designsystem.cosmic.LaunchOrigin
import app.focusmodeplus.core.designsystem.cosmic.LaunchSource
import app.focusmodeplus.core.designsystem.cosmic.LaunchTimeline
import app.focusmodeplus.core.designsystem.cosmic.LocalFocusLaunch
import app.focusmodeplus.core.designsystem.theme.FocusModeTheme
import app.focusmodeplus.core.designsystem.theme.FocusPalette
import app.focusmodeplus.core.designsystem.theme.MissionTones
import app.focusmodeplus.core.model.ProtectionMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * v23 Focus side of the launch (Robolectric, not a device): it continues only a fresh Session of
 * the same kind, and the timed frames are written to build/screenshots/ for review.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class FocusLaunchV23Test {
    @get:Rule val rule = createComposeRule()

    private fun shot(name: String) {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File("build/screenshots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun running(fresh: Boolean, mission: Boolean) = FocusUiState(
        phase = FocusPhase.RUNNING, timerText = "25:00", timerDescription = "Noch 25 Minuten", headline = "Kapitel 3 zusammenfassen",
        task = "Kapitel 3 zusammenfassen", modeLabel = if (mission) "Focus Mission" else "Kurzer Fokus", plannedMinutes = 25,
        stepLabel = if (mission) "Schritt 2 von 5" else null, protectionMode = ProtectionMode.STANDARD, missionSession = mission, freshStart = fresh,
    )

    /** The dial sat in the upper half of the cream setup (822 × 1782 px at xhdpi). */
    private val quickSource = LaunchSource(LaunchOrigin.QUICK, Offset(411f, 640f), 560f, Offset(411f, 640f), 116f, FocusPalette.PurpleBright, 0.42f)

    private fun showArmed(state: FocusUiState, source: LaunchSource, onLaunch: (FocusLaunchCoordinator) -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val scope = rememberCoroutineScope()
            val launch = remember { FocusLaunchCoordinator(scope) }
            onLaunch(launch)
            FocusModeTheme {
                CompositionLocalProvider(LocalFocusLaunch provides launch) {
                    // The cream behind stands in for the source screen the Focus environment washes over.
                    Box(Modifier.fillMaxSize().background(FocusPalette.Cream)) {
                        FocusScreen(state, {}, {}, {}, {}, {}, {}, {}, {}, {})
                    }
                }
            }
        }
        rule.runOnIdle { }
    }

    @Test fun aFreshQuickSessionContinuesTheLaunchFrameByFrame() {
        lateinit var launch: FocusLaunchCoordinator
        showArmed(running(fresh = true, mission = false), quickSource) { launch = it }
        rule.runOnIdle { launch.arm(quickSource, reducedMotion = false) }
        rule.mainClock.advanceTimeBy(32)
        rule.runOnIdle { assertTrue(launch.attached) }
        listOf(240L, 480L, 760L, 1040L).fold(32L) { at, t ->
            rule.mainClock.advanceTimeBy(t - at)
            rule.waitForIdle()
            shot("v23_launch_quick_%04d".format(t))
            t
        }
        rule.mainClock.advanceTimeBy(LaunchTimeline.TOTAL_MS.toLong())
        rule.runOnIdle { assertFalse(launch.active) }
        rule.onNodeWithTag("focus_timer").assertExists()
        shot("v23_launch_quick_settled")
    }

    @Test fun aMissionSessionLaunchesFromTheStepTileInTheMissionAccent() {
        lateinit var launch: FocusLaunchCoordinator
        val tone = MissionTones.Forest
        val source = LaunchSource(LaunchOrigin.MISSION, Offset(170f, 900f), 104f, accent = tone.accentStrong, energy = 0.5f)
        showArmed(running(fresh = true, mission = true), source) { launch = it }
        rule.runOnIdle { launch.arm(source, reducedMotion = false) }
        rule.mainClock.advanceTimeBy(32)
        rule.runOnIdle { assertTrue(launch.attached) }
        rule.mainClock.advanceTimeBy(560)
        rule.waitForIdle()
        shot("v23_launch_mission_0600")
        rule.mainClock.advanceTimeBy(LaunchTimeline.TOTAL_MS.toLong())
        rule.runOnIdle { assertFalse(launch.active) }
    }

    @Test fun anOlderOrMismatchedSessionDeclinesTheLaunch() {
        lateinit var launch: FocusLaunchCoordinator
        showArmed(running(fresh = false, mission = false), quickSource) { launch = it }
        rule.runOnIdle { launch.arm(quickSource, reducedMotion = false) }
        rule.mainClock.advanceTimeBy(32)
        rule.runOnIdle { assertTrue(launch.declined) }
        rule.mainClock.advanceTimeBy(LaunchTimeline.REDUCED_TOTAL_MS.toLong() + 100)
        rule.runOnIdle { assertFalse(launch.active) }
    }

    @Test fun aQuickLaunchNeverAttachesToAMissionSession() {
        lateinit var launch: FocusLaunchCoordinator
        showArmed(running(fresh = true, mission = true), quickSource) { launch = it }
        rule.runOnIdle { launch.arm(quickSource, reducedMotion = false) }
        rule.mainClock.advanceTimeBy(32)
        rule.runOnIdle { assertTrue(launch.declined) }
        rule.mainClock.advanceTimeBy(LaunchTimeline.REDUCED_TOTAL_MS.toLong() + 100)
    }
}

package app.focusmodeplus.feature.missions

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.focusmodeplus.core.designsystem.cosmic.FocusLaunchCoordinator
import app.focusmodeplus.core.designsystem.cosmic.LaunchOrigin
import app.focusmodeplus.core.designsystem.cosmic.LocalFocusLaunch
import app.focusmodeplus.core.designsystem.theme.FocusModeTheme
import app.focusmodeplus.core.designsystem.theme.LocalVisualQuality
import app.focusmodeplus.core.model.MotionPreference
import app.focusmodeplus.core.designsystem.theme.VisualQuality
import app.focusmodeplus.core.domain.mission.MissionRules
import app.focusmodeplus.core.model.MissionLink
import app.focusmodeplus.core.model.MissionTheme
import app.focusmodeplus.core.testing.Fixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** v23 Mission depth and motion on Robolectric (not a device): current-step hierarchy, receding steps, launch, operator scale. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class MissionVisualV23Test {
    @get:Rule val rule = createComposeRule()

    private fun shot(name: String) {
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File("build/screenshots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun planState(running: Boolean = false, theme: MissionTheme = MissionTheme.AUBERGINE): MissionDetailUiState {
        val base = Fixtures.mission("mission_v23", title = "Biologie-Klausur: Zellatmung", steps = 5, completed = 1)
        val m = base.copy(
            summary = "Erst verstehen, dann üben.",
            steps = base.steps.mapIndexed { i, s ->
                when (i) {
                    1 -> s.copy(
                        title = "Glykolyse verstehen", task = "Die zehn Schritte der Glykolyse mit eigenen Worten erklären.", durationMinutes = 30,
                        requiredTools = listOf("Lehrbuch", "Karteikarten"), reason = "Die Glykolyse ist die Grundlage für alle weiteren Schritte.",
                    )
                    2 -> s.copy(title = "Citratzyklus", task = "Ablauf skizzieren.", reason = "Baut auf der Glykolyse auf.")
                    else -> s
                }
            },
        )
        val link = if (running) MissionLink(m.id, m.steps[1].id) else null
        return MissionDetailUiState(
            loading = false, item = MissionListItem(m, theme), stepStates = MissionRules.stepStates(m, link, null),
            canStartCurrent = !running, activeCount = 1,
        )
    }

    @Test fun currentStepIsTheDominantMissionCard() {
        rule.setContent { FocusModeTheme { MissionPlanScreen(planState(), {}, PlanCallbacks()) } }
        rule.onNodeWithTag("mission_detail").performScrollToNode(hasTestTag("plan_current_step"))
        rule.onNodeWithText("Aktueller Schritt").assertIsDisplayed()
        rule.onNodeWithText("SCHRITT 2 VON 5").assertIsDisplayed()
        // The duration pill sits in the current step card (the hero repeats the next duration).
        rule.onNode(androidx.compose.ui.test.hasText("30 Min.") and androidx.compose.ui.test.hasAnyAncestor(hasTestTag("plan_current_step"))).assertIsDisplayed()
        rule.onNodeWithTag("plan_step_tools").assert(androidx.compose.ui.test.hasText("Karteikarten", substring = true))
        shot("v23_plan_current_step")
        rule.onNodeWithTag("mission_detail").performScrollToNode(hasTestTag("mission_start_step"))
        rule.onNodeWithText("Schritt 2 starten").assertIsDisplayed()
        shot("v23_plan_start_action")
    }

    @Test fun whyThisStepOpensAndClosesInPlace() {
        rule.setContent { FocusModeTheme { MissionPlanScreen(planState(), {}, PlanCallbacks()) } }
        rule.onNodeWithTag("mission_detail").performScrollToNode(hasTestTag("plan_step_why"))
        rule.onNodeWithText("Warum dieser Schritt?").assertIsDisplayed().performClick()
        // The reason opens below the row (which may sit at the bottom edge): bring it into view.
        val reason = "Die Glykolyse ist die Grundlage für alle weiteren Schritte."
        rule.onNodeWithTag("mission_detail").performScrollToNode(androidx.compose.ui.test.hasText(reason))
        rule.onNodeWithText(reason).assertIsDisplayed()
        shot("v23_plan_why_open")
        rule.onNodeWithText("Warum dieser Schritt?").performClick()
        rule.onNodeWithText(reason).assertDoesNotExist()
    }

    @Test fun aFutureStepOpensSharpWithItsReason() {
        rule.setContent { FocusModeTheme { MissionPlanScreen(planState(), {}, PlanCallbacks()) } }
        rule.onNodeWithTag("mission_detail").performScrollToNode(hasTestTag("plan_step_card_2"))
        val card = rule.onNodeWithTag("plan_step_card_2")
        card.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "noch offen, zugeklappt"))
        card.performClick()
        rule.onNodeWithTag("plan_step_card_2").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "noch offen, aufgeklappt"))
        // The blur is a draw effect only: TalkBack always reads the full step.
        val label = rule.onNodeWithTag("plan_step_card_3").fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue(label, label.startsWith("Schritt 4 von 5"))
    }

    @Test fun startingAStepArmsTheMissionLaunchAndStartsOnce() {
        var started = 0
        lateinit var launch: FocusLaunchCoordinator
        rule.setContent {
            val scope = rememberCoroutineScope()
            launch = remember { FocusLaunchCoordinator(scope) }
            FocusModeTheme(MotionPreference.REDUCED) {
                CompositionLocalProvider(LocalFocusLaunch provides launch) { MissionPlanScreen(planState(), {}, PlanCallbacks(onStart = { started++ })) }
            }
        }
        rule.onNodeWithTag("mission_detail").performScrollToNode(hasTestTag("mission_start_step"))
        rule.mainClock.autoAdvance = false // scroll first (as MissionFlowTest), then hold the launch clock
        rule.onNodeWithTag("mission_start_step").performClick()
        assertEquals(1, started) // the Session start never waits for the animation
        assertEquals(LaunchOrigin.MISSION, launch.source?.origin)
        assertTrue(launch.reduced)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test fun lowTierAndReducedMotionKeepTheHierarchyWithoutBlur() {
        rule.setContent {
            FocusModeTheme(MotionPreference.REDUCED) {
                CompositionLocalProvider(LocalVisualQuality provides VisualQuality.LOW) { MissionPlanScreen(planState(theme = MissionTheme.FOREST), {}, PlanCallbacks()) }
            }
        }
        rule.onNodeWithTag("mission_detail").performScrollToNode(hasTestTag("plan_step_card_4"))
        rule.onNodeWithTag("plan_step_card_4").assertExists()
        shot("v23_plan_low_reduced")
    }

    @Test @Config(qualifiers = "w320dp-h640dp-mdpi", fontScale = 1.6f)
    fun currentStepFitsAt320dpAndLargeFont() {
        rule.setContent { FocusModeTheme { MissionPlanScreen(planState(theme = MissionTheme.EMBER), {}, PlanCallbacks()) } }
        rule.onNodeWithTag("mission_detail").performScrollToNode(hasTestTag("mission_start_step"))
        rule.onNodeWithTag("mission_start_step").assertIsDisplayed()
        shot("v23_plan_320_font160")
    }

    @Test @Config(qualifiers = "w840dp-h1100dp-xhdpi")
    fun planOnTabletKeepsTheHierarchy() {
        rule.setContent { FocusModeTheme { MissionPlanScreen(planState(theme = MissionTheme.FOREST), {}, PlanCallbacks()) } }
        rule.onNodeWithTag("plan_current_step").assertExists()
        shot("v23_plan_tablet")
    }

    @Test fun operatorScalesByWholePixelsWhereverOneFrameFits() {
        // xhdpi phone, 360 dp (320 dp content): one whole frame.
        assertEquals(266, OperatorScale.widthPx(640, 2f, 655))
        // xxhdpi-class phone (2.625): two whole frames (≈ 203 dp), still under 62 % of the width.
        val px = OperatorScale.widthPx(974, 2.625f, 982)
        assertEquals(532, px)
        assertTrue(OperatorScale.isCrisp(px))
        // Height-limited landscape falls back to one frame, never wider than the height budget allows.
        assertEquals(266, OperatorScale.widthPx(1520, 2f, 400))
        // Too small for one whole frame (mdpi 320 dp): a fitted size within the budget.
        val tiny = OperatorScale.widthPx(280, 1f, 300)
        assertTrue(tiny <= (280 * OperatorScale.MAX_WIDTH_SHARE).toInt())
        assertTrue(!OperatorScale.isCrisp(tiny) || tiny == 0)
        assertEquals(OperatorScale.heightPx(532), 716)
    }
}

package app.focusmodeplus.core.designsystem

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.focusmodeplus.core.designsystem.component.CalendarDay
import app.focusmodeplus.core.designsystem.component.CalendarSelection
import app.focusmodeplus.core.designsystem.component.FloatingBottomBar
import app.focusmodeplus.core.designsystem.component.MonthCalendar
import app.focusmodeplus.core.designsystem.component.NavDestinationItem
import app.focusmodeplus.core.designsystem.component.Reveal
import app.focusmodeplus.core.designsystem.cosmic.FocusLaunchCoordinator
import app.focusmodeplus.core.designsystem.cosmic.LaunchOrigin
import app.focusmodeplus.core.designsystem.cosmic.LaunchSource
import app.focusmodeplus.core.designsystem.cosmic.LaunchTimeline
import app.focusmodeplus.core.designsystem.icon.FocusIcons
import app.focusmodeplus.core.designsystem.theme.FocusModeTheme
import app.focusmodeplus.core.designsystem.theme.FocusPalette
import androidx.compose.material3.Text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** v23 shared motion and depth in Compose (Robolectric, not a device): Plus geometry, calendar range, launch clock. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class MotionV23ComposeTest {
    @get:Rule val rule = createComposeRule()

    private fun shot(name: String) {
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File("build/screenshots").apply { mkdirs() }.let { File(it, "$name.png") }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val items = listOf(
        NavDestinationItem("home", "Home", FocusIcons.Home), NavDestinationItem("missions", "Missionen", FocusIcons.Target),
        NavDestinationItem("history", "Verlauf", FocusIcons.History), NavDestinationItem("settings", "Profil", FocusIcons.User),
    )

    private fun assertPlusRaisedAndUnclipped() {
        val frame = rule.onNodeWithTag("bottom_nav_frame").getUnclippedBoundsInRoot()
        val capsule = rule.onNodeWithTag("bottom_nav").getUnclippedBoundsInRoot()
        val plus = rule.onNodeWithTag("nav_plus").getUnclippedBoundsInRoot()
        // The whole circle lies inside the component that draws it (nothing can clip it) ...
        assertTrue("plus top ${plus.top} inside frame ${frame.top}", plus.top >= frame.top)
        assertTrue(plus.bottom <= frame.bottom && plus.left >= frame.left && plus.right <= frame.right)
        // ... and rises above the capsule instead of being cut by it.
        assertTrue("plus top ${plus.top} above capsule ${capsule.top}", plus.top < capsule.top)
        assertTrue(plus.bottom > capsule.top)
        assertTrue(plus.bottom - plus.top >= 48.dp)
    }

    @Test fun plusIsRaisedAboveTheCapsuleAndNeverClipped() {
        val expanded = mutableStateOf(false)
        rule.setContent {
            FocusModeTheme {
                Box(Modifier.fillMaxSize().background(FocusPalette.Cream), contentAlignment = Alignment.BottomCenter) {
                    FloatingBottomBar(items, "home", {}, { expanded.value = !expanded.value }, plusExpanded = expanded.value)
                }
            }
        }
        assertPlusRaisedAndUnclipped()
        rule.onNodeWithTag("nav_plus").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Startmenü geschlossen"))
        shot("v23_nav_plus_360")
        rule.onNodeWithTag("nav_plus").performClick()
        rule.onNodeWithTag("nav_plus").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Startmenü geöffnet"))
    }

    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 1.6f)
    fun plusStaysWholeAt320dpAndLargeFont() {
        rule.setContent {
            FocusModeTheme {
                Box(Modifier.fillMaxSize().background(FocusPalette.Cream), contentAlignment = Alignment.BottomCenter) {
                    FloatingBottomBar(items, "missions", {}, {})
                }
            }
        }
        assertPlusRaisedAndUnclipped()
        shot("v23_nav_plus_320_font160")
    }

    private fun december(today: LocalDate): List<CalendarDay> {
        val month = YearMonth.of(2026, 12)
        val first = month.atDay(1)
        val lead = first.dayOfWeek.value - 1
        val start = first.minusDays(lead.toLong())
        return (0 until 42).map { i ->
            val d = start.plusDays(i.toLong())
            CalendarDay(d, inMonth = YearMonth.from(d) == month, enabled = !d.isBefore(today), label = "${d.dayOfMonth}. Dezember")
        }.let { days -> if (days.drop(35).none { it.inMonth }) days.take(35) else days }
    }

    @Test fun calendarRangeSpeaksEveryStateAndShowsOneContinuousBand() {
        val today = LocalDate.parse("2026-12-03")
        rule.setContent {
            FocusModeTheme {
                Box(Modifier.fillMaxSize().background(FocusPalette.Surface).padding(16.dp)) {
                    MonthCalendar(
                        YearMonth.of(2026, 12), december(today), today, focused = null, onDay = {}, onPrevious = {}, onNext = {},
                        selection = CalendarSelection(deadline = LocalDate.parse("2026-12-17"), start = LocalDate.parse("2026-12-05")),
                        numberSize = 34.dp,
                    )
                }
            }
        }
        rule.onNodeWithTag("calendar_day_2026-12-03").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Heute"))
        rule.onNodeWithTag("calendar_day_2026-12-05").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Vorbereitungsstart"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        rule.onNodeWithTag("calendar_day_2026-12-10").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Im Vorbereitungszeitraum"))
        rule.onNodeWithTag("calendar_day_2026-12-17").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        rule.onNodeWithTag("calendar_day_2026-12-20").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        shot("v23_calendar_range")
    }

    @Test fun calendarMonthChangeShowsTheNewMonth() {
        val today = LocalDate.parse("2026-12-03")
        val month = mutableStateOf(YearMonth.of(2026, 12))
        rule.setContent {
            FocusModeTheme {
                MonthCalendar(month.value, december(today), today, focused = null, onDay = {}, onPrevious = {}, onNext = { month.value = month.value.plusMonths(1) })
            }
        }
        rule.onNodeWithText("Dezember 2026").assertExists()
        rule.onNodeWithTag("calendar_next").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Januar 2027").assertExists()
        rule.onNodeWithText("Dezember 2026").assertDoesNotExist()
    }

    @Test fun revealShowsItsContentOnceSettled() {
        rule.setContent { FocusModeTheme { Reveal(2) { Text("Abschnitt") } } }
        rule.onNodeWithText("Abschnitt").assertExists()
    }

    private fun source() = LaunchSource(LaunchOrigin.QUICK, Offset(200f, 400f), 300f, Offset(200f, 400f), 120f, FocusPalette.PurpleBright, 0.5f)

    @Test fun launchClockArmsOnceRunsOutAndSettles() {
        lateinit var launch: FocusLaunchCoordinator
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val scope = rememberCoroutineScope()
            launch = remember { FocusLaunchCoordinator(scope) }
        }
        rule.runOnIdle {
            assertTrue(launch.arm(source(), reducedMotion = false))
            assertFalse("one launch per tap", launch.arm(source(), reducedMotion = false))
            assertTrue(launch.active)
        }
        rule.mainClock.advanceTimeBy(500)
        rule.runOnIdle {
            launch.attach()
            assertTrue(launch.attached)
            val f = launch.frame()
            assertTrue(f.wash > 0f && f.wash < 1f)
        }
        rule.mainClock.advanceTimeBy(LaunchTimeline.TOTAL_MS.toLong() + 200)
        rule.runOnIdle {
            assertFalse(launch.active)
            assertFalse(launch.attached)
            assertEquals(1f, launch.frame().wash)
        }
    }

    @Test fun declinedLaunchFallsBackToAShortFadeAndDisarmSettlesAtOnce() {
        lateinit var launch: FocusLaunchCoordinator
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val scope = rememberCoroutineScope()
            launch = remember { FocusLaunchCoordinator(scope) }
        }
        rule.runOnIdle { launch.arm(source(), reducedMotion = false); launch.decline() }
        rule.mainClock.advanceTimeBy(100)
        rule.runOnIdle {
            assertTrue(launch.declined)
            assertEquals(1f, launch.frame().sphereScale) // no growth or travel in the fallback
        }
        rule.mainClock.advanceTimeBy(LaunchTimeline.REDUCED_TOTAL_MS.toLong() + 100)
        rule.runOnIdle { assertFalse(launch.active) }
        rule.runOnIdle { launch.arm(source(), reducedMotion = true); launch.disarm(); assertFalse(launch.active) }
    }
}

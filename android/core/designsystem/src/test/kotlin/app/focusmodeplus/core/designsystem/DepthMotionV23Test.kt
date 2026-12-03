package app.focusmodeplus.core.designsystem

import androidx.compose.ui.unit.dp
import app.focusmodeplus.core.designsystem.component.CalendarSelection
import app.focusmodeplus.core.designsystem.component.RangePart
import app.focusmodeplus.core.designsystem.component.rangePart
import app.focusmodeplus.core.designsystem.cosmic.LaunchFrame
import app.focusmodeplus.core.designsystem.cosmic.LaunchOrigin
import app.focusmodeplus.core.designsystem.cosmic.LaunchTimeline
import app.focusmodeplus.core.designsystem.theme.Depth
import app.focusmodeplus.core.designsystem.theme.DepthLevel
import app.focusmodeplus.core.designsystem.theme.MotionTokens
import app.focusmodeplus.core.designsystem.theme.RecedeStyle
import app.focusmodeplus.core.designsystem.theme.StepRecede
import app.focusmodeplus.core.designsystem.theme.VisualQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** v23 pure policies: depth levels, step receding, motion tokens, the launch timeline and the calendar range. */
class DepthMotionV23Test {

    @Test fun depthLevelsRiseMonotonicallyAndTheEnvironmentHasNoShadow() {
        val levels = DepthLevel.entries.map(Depth::of)
        assertEquals(0f, Depth.Environment.elevation.value)
        levels.zipWithNext().forEach { (a, b) -> assertTrue("$a < $b", a.elevation < b.elevation) }
        // Only the primary and modal levels carry a noticeable Mission light; supporting cards never glow.
        assertEquals(0f, Depth.Supporting.glowAlpha)
        assertTrue(Depth.Primary.glowAlpha > Depth.Interactive.glowAlpha)
        // Press compression is a subtle transform, never a jump.
        levels.forEach { assertTrue(it.pressedScale in 0.98f..1f) }
    }

    @Test fun currentAndOpenedStepsAreAlwaysSharp() {
        VisualQuality.entries.forEach { q ->
            assertEquals(RecedeStyle.None, StepRecede.style(0, completed = false, opened = false, quality = q, reducedMotion = false))
            assertEquals(RecedeStyle.None, StepRecede.style(2, completed = false, opened = true, quality = q, reducedMotion = false))
        }
    }

    @Test fun futureStepsRecedeProgressivelyAndTheNextStaysIdentifiable() {
        val styles = (1..4).map { StepRecede.style(it, completed = false, opened = false, quality = VisualQuality.HIGH, reducedMotion = false) }
        styles.zipWithNext().forEach { (near, far) ->
            assertTrue(near.alpha >= far.alpha)
            assertTrue(near.scale >= far.scale)
        }
        assertTrue("the next step stays readable", styles[0].alpha >= 0.75f)
        assertTrue(styles[0].blur < styles[1].blur)
        // Blur is limited to the nearest steps (no RenderEffect on many items).
        assertEquals(0.dp, styles[3].blur)
    }

    @Test fun completedStepsStayReadableAndAreNeverBlurred() {
        (1..5).forEach { d ->
            val s = StepRecede.style(d, completed = true, opened = false, quality = VisualQuality.HIGH, reducedMotion = false)
            assertEquals(0.dp, s.blur)
            assertTrue(s.alpha >= 0.8f)
        }
    }

    @Test fun blurOnlyOnCapableTiersAndNeverWithReducedMotion() {
        val high = StepRecede.style(1, false, false, VisualQuality.HIGH, reducedMotion = false)
        val balanced = StepRecede.style(1, false, false, VisualQuality.BALANCED, reducedMotion = false)
        val low = StepRecede.style(1, false, false, VisualQuality.LOW, reducedMotion = false)
        val reduced = StepRecede.style(1, false, false, VisualQuality.HIGH, reducedMotion = true)
        assertTrue(high.blur > balanced.blur && balanced.blur > 0.dp)
        assertEquals(0.dp, low.blur)
        assertEquals(0.dp, reduced.blur)
        // Hierarchy survives without blur: the same alpha and scale.
        assertEquals(high.alpha, low.alpha)
        assertEquals(high.scale, reduced.scale)
        // Reduced motion removes the spatial depth offset.
        assertEquals(0.dp, reduced.offsetY)
    }

    @Test fun reducedMotionRemovesTravelAndStaggerButKeepsShortFeedback() {
        val r = MotionTokens.Reduced
        val s = MotionTokens.Standard
        assertFalse(r.travel)
        assertTrue(s.travel)
        assertEquals(0, r.stagger)
        listOf(r.expand to s.expand, r.reveal to s.reveal, r.month to s.month, r.launch to s.launch, r.normal to s.normal).forEach { (reduced, standard) ->
            assertTrue(reduced in 1..standard)
        }
    }

    @Test fun launchSettlesAtTheEndOfBothTimelines() {
        LaunchOrigin.entries.forEach { o ->
            assertEquals(LaunchFrame.Settled, LaunchTimeline.frameAt(LaunchTimeline.TOTAL_MS.toFloat(), reduced = false, origin = o))
            assertEquals(LaunchFrame.Settled, LaunchTimeline.frameAt(LaunchTimeline.REDUCED_TOTAL_MS.toFloat(), reduced = true, origin = o))
        }
        assertEquals(1260, LaunchTimeline.total(reduced = false))
        assertEquals(300, LaunchTimeline.total(reduced = true))
        // The Core's soft edge hides its bounds while it is small and is fully open before the
        // launch settles, so the final frames equal normal rendering.
        assertEquals(0f, LaunchTimeline.coreMaskOpen(480f))
        assertEquals(1f, LaunchTimeline.coreMaskOpen(1200f))
        assertEquals(1f, LaunchTimeline.coreMaskOpen(LaunchTimeline.TOTAL_MS.toFloat()))
    }

    @Test fun quickLaunchStartsOnTheSetupAndHandsTheDigitsToTheLiveTimer() {
        val t0 = LaunchTimeline.frameAt(0f, false, LaunchOrigin.QUICK)
        assertEquals(1f, t0.setupAlpha)
        assertEquals(0f, t0.wash)
        assertEquals(0f, t0.digitsTravel)
        assertEquals(0f, t0.digitsLight)
        assertEquals(1f, t0.timerAlpha) // the live timer itself is the digits: there is no replica
        assertEquals(0f, t0.sphereAlpha)
        val handoff = LaunchTimeline.frameAt(LaunchTimeline.HANDOFF_MS.toFloat(), false, LaunchOrigin.QUICK)
        assertEquals(1f, handoff.digitsTravel)
        assertEquals(1f, handoff.digitsLight)
        assertEquals(0f, handoff.setupAlpha)
        // Session details reveal last, in order.
        assertEquals(0f, handoff.meta(0))
        val late = LaunchTimeline.frameAt(1100f, false, LaunchOrigin.QUICK)
        assertTrue(late.meta(0) >= late.meta(1) && late.meta(1) >= late.meta(2) && late.meta(2) >= late.meta(3))
        assertTrue(late.meta(0) > 0f)
    }

    @Test fun launchCurvesAreMonotonicWhereTheyMustBe() {
        var lastWash = -1f
        var lastSphere = -1f
        var lastSetup = 2f
        var lastMask = -1f
        for (t in 0 until LaunchTimeline.TOTAL_MS step 10) {
            val f = LaunchTimeline.frameAt(t.toFloat(), false, LaunchOrigin.QUICK)
            val mask = LaunchTimeline.coreMaskOpen(t.toFloat())
            assertTrue("mask at $t", mask >= lastMask)
            lastMask = mask
            assertTrue("wash at $t", f.wash >= lastWash)
            assertTrue("sphere at $t", f.sphereScale >= lastSphere - 1e-4f)
            assertTrue("setup at $t", f.setupAlpha <= lastSetup)
            lastWash = f.wash; lastSphere = f.sphereScale; lastSetup = f.setupAlpha
        }
        assertEquals(1f, lastWash)
    }

    @Test fun missionLaunchFadesTheTimerInWithoutAGlide() {
        val early = LaunchTimeline.frameAt(200f, false, LaunchOrigin.MISSION)
        assertEquals(1f, early.digitsTravel)
        assertEquals(0f, early.timerAlpha)
        assertTrue(LaunchTimeline.frameAt(1000f, false, LaunchOrigin.MISSION).timerAlpha > 0.99f)
    }

    @Test fun reducedLaunchIsOnlyShortFades() {
        for (t in 0..300 step 20) {
            val f = LaunchTimeline.frameAt(t.toFloat(), true, LaunchOrigin.QUICK)
            assertEquals(1f, f.sphereScale)
            assertEquals(1f, f.sphereTravel)
            assertEquals(1f, f.digitsTravel)
            assertEquals(1f, f.faceScale)
            assertEquals(0f, f.dust)
            assertEquals(0f, f.halo)
            assertEquals(0f, f.ring)
        }
    }

    @Test fun dustScalesWithEnergyWithinPwaBounds() {
        assertEquals(12, LaunchTimeline.dustCount(0f))
        assertEquals(26, LaunchTimeline.dustCount(1f))
        assertEquals(26, LaunchTimeline.dustCount(4f))
        assertEquals(0f, LaunchTimeline.dustProgress(3, 0f))
        assertEquals(1f, LaunchTimeline.dustProgress(3, 1000f))
    }

    @Test fun calendarRangeHasDistinctEndpointsAndAContinuousInside() {
        val start = LocalDate.parse("2026-12-03")
        val end = LocalDate.parse("2026-12-10")
        val sel = CalendarSelection(deadline = end, start = start)
        assertEquals(RangePart.START, rangePart(start, sel))
        assertEquals(RangePart.END, rangePart(end, sel))
        (4..9).forEach { assertEquals(RangePart.INSIDE, rangePart(LocalDate.parse("2026-12-%02d".format(it)), sel)) }
        assertEquals(RangePart.NONE, rangePart(start.minusDays(1), sel))
        assertEquals(RangePart.NONE, rangePart(end.plusDays(1), sel))
        // No range without both ends, and none when the start is the deadline itself.
        assertEquals(RangePart.NONE, rangePart(end, CalendarSelection(deadline = end)))
        assertEquals(RangePart.NONE, rangePart(end, CalendarSelection(deadline = end, start = end)))
    }
}

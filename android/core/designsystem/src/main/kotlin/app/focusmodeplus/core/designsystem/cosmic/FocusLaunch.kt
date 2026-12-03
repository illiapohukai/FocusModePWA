package app.focusmodeplus.core.designsystem.cosmic

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import app.focusmodeplus.core.designsystem.theme.Easings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * v23 Quick Focus / Mission Focus → Cosmic Core launch (PWA `motion-controller.js`
 * `animateQuickFocusLaunch`), one coordinated transition across two screens:
 *
 * - The source screen (Quick Focus setup or the Mission Plan) arms the launch with the geometry of
 *   its source element (the duration dial, or the current step's number tile) and then asks its
 *   ViewModel to start the Session exactly as before. Session creation never waits for motion.
 * - The source screen fades its setup elements and contracts its face; the Focus screen, which
 *   the navigation shows without its own route transition, washes the dark environment in, grows
 *   the Cosmic Core out of the source position, glides the readout digits into the live timer
 *   (Quick Focus) and reveals the Session details last.
 * - There is exactly one timer: the "digits" are the live Session timer itself, drawn at the
 *   source position at first. There is no second Session owner and no replica clock.
 *
 * All motion is draw-phase only (alpha, transforms, a few decorative strokes); no layout changes.
 * Start, end, interruption, reduced motion and disposal are defined by [FocusLaunchCoordinator].
 */
enum class LaunchOrigin { QUICK, MISSION }

/** Where the launch starts, in root coordinates (px). */
@Immutable
data class LaunchSource(
    val origin: LaunchOrigin,
    /** Centre of the source face (dial or step tile). */
    val center: Offset,
    /** Diameter of the source face. */
    val size: Float,
    /** Centre of the source readout digits (Quick Focus); the face centre otherwise. */
    val digitsCenter: Offset = center,
    /** Line height of the source readout, so the live timer starts at the same visual size. */
    val digitsHeight: Float = 0f,
    /** Mission accent (Quick Focus: the purple interaction accent). */
    val accent: Color,
    /** 0..1 share of the planned duration: longer Sessions gather a little more dust (PWA energy). */
    val energy: Float = 0.5f,
)

/** One frame of the launch timeline. Every value is 0..1 unless stated otherwise. */
@Immutable
data class LaunchFrame(
    /** Source screen: setup elements (title, inputs, buttons). */
    val setupAlpha: Float,
    /** Source screen: the face (dial or tile) contracts (scale) and dims. */
    val faceScale: Float,
    val faceAlpha: Float,
    /** Focus environment opacity over the source screen. */
    val wash: Float,
    /** Cosmic Core scale relative to its final size, its opacity and its travel from the source. */
    val sphereScale: Float,
    val sphereAlpha: Float,
    val sphereTravel: Float,
    /** Decorative envelopes: dust pulled into the Core, the halo ring and the orbit ring. */
    val dust: Float,
    val halo: Float,
    val ring: Float,
    /** Orbit ring rotation in degrees. */
    val ringRotation: Float,
    /** Live timer: travel from the source digits, ink → starlight, opacity. */
    val digitsTravel: Float,
    val digitsLight: Float,
    val timerAlpha: Float,
    /** Session details (header, protection badge, task card, end button) reveal, by index. */
    val metaStagger: Int,
    val metaDuration: Int,
    val metaStart: Int,
    val tMs: Float,
) {
    /** Reveal of the [index]th Session detail (0 = header … 3 = end button). */
    fun meta(index: Int): Float =
        if (metaDuration <= 0) 1f else LaunchTimeline.ramp(tMs, (metaStart + index * metaStagger).toFloat(), metaDuration.toFloat(), Easings.Standard::transform)

    companion object {
        /** No launch running: everything in its final state. */
        val Settled = LaunchFrame(
            setupAlpha = 1f, faceScale = 1f, faceAlpha = 1f, wash = 1f,
            sphereScale = 1f, sphereAlpha = 1f, sphereTravel = 1f, dust = 0f, halo = 0f, ring = 0f, ringRotation = 0f,
            digitsTravel = 1f, digitsLight = 1f, timerAlpha = 1f, metaStagger = 0, metaDuration = 0, metaStart = 0, tMs = Float.MAX_VALUE,
        )
    }
}

/**
 * The pure launch timeline, ported from the PWA timings (ms):
 *
 * Standard (1260): setup out 40–360 · face contracts 60–480 (to .74, ease-in) · wash 210–750 ·
 * Core grows 160–1000 (keyframes .05 → .22 → .42 → .7 → .97 → 1) and travels from the source ·
 * dust 0–560 · halo 300–1120 · orbit ring 260–1120 (−30° → 200°) · digits glide 0–560 ·
 * ink → light 220–540 · live timer handoff 560 · Session details 900 + i × 40 for 240.
 *
 * Reduced motion (300): setup out 0–170 · wash 40–260 · timer fades in 60–260 (no glide) ·
 * details 120–300 · no Core growth, travel, dust, halo or ring.
 *
 * A Mission launch has no readout: the live timer fades in at the handoff instead of gliding.
 */
object LaunchTimeline {
    const val TOTAL_MS = 1260
    const val REDUCED_TOTAL_MS = 300
    /** The live timer is fully owned by the Focus screen from here (light, in place). */
    const val HANDOFF_MS = 560

    fun total(reduced: Boolean): Int = if (reduced) REDUCED_TOTAL_MS else TOTAL_MS

    internal fun ramp(t: Float, start: Float, duration: Float, easing: (Float) -> Float = { it }): Float {
        if (t <= start) return 0f
        if (t >= start + duration) return 1f
        return easing(((t - start) / duration).coerceIn(0f, 1f))
    }

    private val sphereKeys = floatArrayOf(0.05f, 0.22f, 0.42f, 0.7f, 0.97f)

    /** Core scale keyframes across 160–1000 ms, then settling to 1 by 1120 ms. */
    internal fun sphereScale(t: Float): Float {
        if (t <= 160f) return 0f
        if (t >= 1120f) return 1f
        if (t >= 1000f) return 0.97f + 0.03f * Easings.Standard.transform((t - 1000f) / 120f)
        val p = (t - 160f) / 840f * (sphereKeys.size - 1)
        val i = p.toInt().coerceIn(0, sphereKeys.size - 2)
        val f = Easings.InOut.transform(p - i)
        return sphereKeys[i] + (sphereKeys[i + 1] - sphereKeys[i]) * f
    }

    /** Rises then falls (0 → 1 → 0) across [start, start + duration], peaking at [peak]. */
    private fun envelope(t: Float, start: Float, duration: Float, peak: Float = 0.42f): Float {
        if (t <= start || t >= start + duration) return 0f
        val p = (t - start) / duration
        return if (p < peak) Easings.Standard.transform(p / peak) else 1f - Easings.InOut.transform((p - peak) / (1f - peak))
    }

    fun frameAt(tMs: Float, reduced: Boolean, origin: LaunchOrigin): LaunchFrame {
        val t = tMs.coerceAtLeast(0f)
        if (t >= total(reduced)) return LaunchFrame.Settled
        if (reduced) {
            val timer = ramp(t, 60f, 200f)
            return LaunchFrame(
                setupAlpha = 1f - ramp(t, 0f, 170f), faceScale = 1f, faceAlpha = 1f - ramp(t, 0f, 170f),
                wash = ramp(t, 40f, 220f),
                sphereScale = 1f, sphereAlpha = ramp(t, 40f, 220f), sphereTravel = 1f,
                dust = 0f, halo = 0f, ring = 0f, ringRotation = 0f,
                digitsTravel = 1f, digitsLight = 1f, timerAlpha = timer,
                metaStagger = 0, metaDuration = 180, metaStart = 120, tMs = t,
            )
        }
        val quick = origin == LaunchOrigin.QUICK
        return LaunchFrame(
            setupAlpha = 1f - ramp(t, 40f, 320f, Easings.Exit::transform),
            faceScale = 1f - 0.26f * ramp(t, 60f, 420f, Easings.In::transform),
            faceAlpha = 1f - ramp(t, 240f, 240f),
            wash = ramp(t, 210f, 540f, Easings.InOut::transform),
            sphereScale = sphereScale(t),
            sphereAlpha = ramp(t, 160f, 260f),
            sphereTravel = ramp(t, 160f, 840f, Easings.InOut::transform),
            dust = if (t < 560f) 1f else 0f,
            halo = envelope(t, 300f, 820f),
            ring = envelope(t, 260f, 860f, peak = 0.5f),
            ringRotation = -30f + 230f * ramp(t, 260f, 860f, Easings.InOut::transform),
            digitsTravel = if (quick) ramp(t, 0f, 560f, Easings.InOut::transform) else 1f,
            digitsLight = if (quick) ramp(t, 220f, 320f) else 1f,
            timerAlpha = if (quick) 1f else ramp(t, 620f, 340f),
            metaStagger = 40, metaDuration = 240, metaStart = 900, tMs = t,
        )
    }

    /** Dust motes for [energy]: 12 + energy × 14 (PWA). */
    fun dustCount(energy: Float): Int = 12 + (energy.coerceIn(0f, 1f) * 14f).toInt()

    /** Progress (0..1) of dust mote [i] at [tMs]: staggered pulls of 440 ms, ease-in. */
    fun dustProgress(i: Int, tMs: Float): Float = ramp(tMs, 8f * i, 440f, Easings.In::transform)

    /**
     * Soft edge of the travelling Core: 0 = its rectangular bounds fade out radially (the deep
     * field must not read as a box while the Core is small over a half-washed screen), 1 = no
     * mask. Fully open before the launch settles, so the last frames equal normal rendering.
     */
    fun coreMaskOpen(tMs: Float): Float = ramp(tMs, 880f, 300f)
}

/**
 * Owns the one launch clock. Created once per app window ([LocalFocusLaunch]) with a scope that
 * outlives the two screens. The clock is read in draw lambdas only, so the launch never
 * recomposes the screens frame by frame.
 *
 * - Start: [arm] (source screen, on the start tap, before the ViewModel starts the Session).
 * - Focus takes over: [attach] when the Focus screen shows a freshly started Session of the
 *   same kind; otherwise [decline] switches to a short fade (an older or recovered Session).
 * - Interruption: [disarm] (the start was rejected) returns the source screen to rest at once.
 *   Navigating away or ending the Session during the launch needs nothing: the clock simply runs
 *   out and the frames settle.
 * - Reduced motion: the reduced timeline (fades only, 300 ms).
 * - Disposal: the clock's coroutine belongs to the app scope; [disarm] cancels it.
 */
@Stable
class FocusLaunchCoordinator(private val scope: CoroutineScope) {
    private val clock = Animatable(0f)
    private var job: Job? = null

    var source by mutableStateOf<LaunchSource?>(null)
        private set
    var reduced by mutableStateOf(false)
        private set
    /** The Focus screen owns the digits (the source readout hides). */
    var attached by mutableStateOf(false)
        private set
    /** The Focus screen refused the launch (not a fresh Session); it plays a short fade instead. */
    var declined by mutableStateOf(false)
        private set

    val active: Boolean get() = source != null

    /** Milliseconds since [arm] (draw-phase reads only). */
    val elapsedMs: Float get() = clock.value

    /** Soft-edge mask of the travelling Core (1 = none: settled, declined or reduced motion). */
    fun coreMaskOpen(): Float =
        if (source == null || reduced || declined) 1f else LaunchTimeline.coreMaskOpen(clock.value)

    fun frame(): LaunchFrame {
        val s = source ?: return LaunchFrame.Settled
        return LaunchTimeline.frameAt(clock.value, reduced || declined, if (declined) LaunchOrigin.MISSION else s.origin)
    }

    /** Arms one launch. Ignored while one is running (one launch per tap). */
    fun arm(source: LaunchSource, reducedMotion: Boolean): Boolean {
        if (active) return false
        this.source = source
        reduced = reducedMotion
        attached = false
        declined = false
        run(LaunchTimeline.total(reducedMotion))
        return true
    }

    fun attach() {
        if (active && !declined) attached = true
    }

    /** The Focus screen does not continue this launch: a short fade from now. */
    fun decline() {
        if (!active || declined) return
        declined = true
        attached = false
        run(LaunchTimeline.REDUCED_TOTAL_MS)
    }

    /** Cancels the launch at once (the start was rejected): every frame is settled again. */
    fun disarm() {
        val previous = job
        job = null
        previous?.cancel()
        clear()
    }

    /**
     * Restarts the clock. The new job is registered before the old one is cancelled and before the
     * new one can run, so a cancelled clock's cleanup (which may run synchronously inside
     * `cancel()` on an immediate dispatcher) never clears the launch that replaced it.
     */
    private fun run(totalMs: Int) {
        val previous = job
        val next = scope.launch(start = CoroutineStart.LAZY) {
            clock.snapTo(0f)
            try {
                clock.animateTo(totalMs.toFloat(), tween(totalMs, easing = LinearEasing))
            } finally {
                if (job === coroutineContext[Job]) clear()
            }
        }
        job = next
        previous?.cancel()
        next.start()
    }

    private fun clear() {
        source = null
        attached = false
        declined = false
    }
}

/** The window's launch coordinator; null in previews and tests that do not provide one. */
val LocalFocusLaunch = staticCompositionLocalOf<FocusLaunchCoordinator?> { null }

/**
 * Root-coordinate geometry a screen records for the launch (written from layout callbacks, read
 * on the start tap and in draw lambdas; never state, so recording it never recomposes).
 */
class LaunchAnchor {
    var center: Offset = Offset.Unspecified
    var size: Float = 0f
    var digitsCenter: Offset = Offset.Unspecified
    var digitsHeight: Float = 0f
    val ready: Boolean get() = size > 0f && center.isSpecified
}

private fun FocusLaunchCoordinator?.sourceFrame(origin: LaunchOrigin): LaunchFrame? {
    val l = this ?: return null
    if (l.source?.origin != origin) return null
    return l.frame()
}

/** Source screen: setup elements fade out while the launch runs (identity otherwise). */
fun Modifier.launchSetupLayer(launch: FocusLaunchCoordinator?, origin: LaunchOrigin): Modifier =
    if (launch == null) this else graphicsLayer { alpha = launch.sourceFrame(origin)?.setupAlpha ?: 1f }

/** Source screen: the face (dial or tile) contracts and dims while the launch runs. */
fun Modifier.launchFaceLayer(launch: FocusLaunchCoordinator?, origin: LaunchOrigin): Modifier =
    if (launch == null) this else graphicsLayer {
        val f = launch.sourceFrame(origin) ?: return@graphicsLayer
        scaleX = f.faceScale
        scaleY = f.faceScale
        alpha = f.faceAlpha
    }

/** Focus screen: the [index]th Session detail reveals last (a fade and, with travel, a short rise). */
fun Modifier.launchMetaLayer(launch: FocusLaunchCoordinator?, index: Int): Modifier =
    if (launch == null) this else graphicsLayer {
        if (!launch.active) return@graphicsLayer
        val m = launch.frame().meta(index)
        alpha = m
        if (!launch.reduced && !launch.declined) translationY = (1f - m) * 10.dp.toPx()
    }

/** Focus screen: the dark environment washes in over the source screen. */
fun Modifier.launchWashLayer(launch: FocusLaunchCoordinator?): Modifier =
    if (launch == null) this else graphicsLayer { alpha = launch.frame().wash }

/**
 * Focus screen: the Cosmic Core grows out of the source position. [sceneCenter] is the Core's
 * resting centre in root coordinates (the scene box centre).
 */
fun Modifier.launchCoreLayer(launch: FocusLaunchCoordinator?, sceneCenter: () -> Offset): Modifier =
    if (launch == null) this else graphicsLayer {
        val src = launch.source ?: return@graphicsLayer
        val f = launch.frame()
        val s = f.sphereScale.coerceAtLeast(0.01f)
        scaleX = s
        scaleY = s
        alpha = f.sphereAlpha
        // The radial mask below blends within this layer only (offscreen while it is applied).
        if (launch.coreMaskOpen() < 1f) compositingStrategy = CompositingStrategy.Offscreen
        val c = sceneCenter()
        if (c.isSpecified && f.sphereTravel < 1f) {
            translationX = (src.center.x - c.x) * (1f - f.sphereTravel)
            translationY = (src.center.y - c.y) * (1f - f.sphereTravel)
        }
    }.drawWithContent {
        drawContent()
        val open = launch.coreMaskOpen()
        if (open < 1f) {
            // Opaque around the sphere and its orbits, fading to [open] before the layer's edges.
            val mask = Brush.radialGradient(
                0f to Color.Black, 0.7f to Color.Black, 1f to Color.Black.copy(alpha = open),
                center = center, radius = size.minDimension / 2f,
            )
            drawRect(mask, blendMode = BlendMode.DstIn)
        }
    }

/**
 * Focus screen: the live timer starts at the source readout (position and size) and glides into
 * the Core; a Mission launch fades it in at the handoff instead. [timerHeight] is the live
 * timer's line height, so the start size matches the readout.
 */
fun Modifier.launchTimerLayer(launch: FocusLaunchCoordinator?, sceneCenter: () -> Offset, timerHeight: () -> Float): Modifier =
    if (launch == null) this else graphicsLayer {
        val src = launch.source ?: return@graphicsLayer
        val f = launch.frame()
        alpha = f.timerAlpha
        val k = f.digitsTravel
        val c = sceneCenter()
        if (k < 1f && c.isSpecified && src.digitsCenter.isSpecified) {
            translationX = (src.digitsCenter.x - c.x) * (1f - k)
            translationY = (src.digitsCenter.y - c.y) * (1f - k)
            val h = timerHeight()
            if (src.digitsHeight > 0f && h > 0f) {
                val s0 = src.digitsHeight / h
                val s = s0 + (1f - s0) * k
                scaleX = s
                scaleY = s
            }
        }
    }

/**
 * Decorative launch matter around the growing Core (dust pulled inwards, a halo, a tilted orbit
 * ring), drawn in the scene's own coordinates. Draws nothing once the launch has settled, in the
 * reduced timeline, or for a declined launch.
 */
fun DrawScope.drawLaunchMatter(launch: FocusLaunchCoordinator, sceneTopLeft: Offset, coreRadius: Float) {
    val src = launch.source ?: return
    if (launch.declined || launch.reduced) return
    val f = launch.frame()
    if (f.dust <= 0f && f.halo <= 0f && f.ring <= 0f) return
    val t = launch.elapsedMs
    val from = if (sceneTopLeft.isSpecified) src.center - sceneTopLeft else center
    val sphereCenter = from + (center - from) * f.sphereTravel
    val sphereR = coreRadius * f.sphereScale
    val mote = lerp(src.accent, Color.White, 0.45f)
    if (f.dust > 0f) {
        val n = LaunchTimeline.dustCount(src.energy)
        for (i in 0 until n) {
            val p = LaunchTimeline.dustProgress(i, t)
            if (p <= 0f || p >= 1f) continue
            val angle = i * 2.39996f
            val r0 = src.size / 2f * (0.92f + 0.22f * ((i * 0.618f) % 1f))
            val start = from + Offset(cos(angle) * r0, sin(angle) * r0)
            val pos = start + (sphereCenter - start) * p
            drawCircle(mote.copy(alpha = (sin(PI.toFloat() * p) * 0.85f).coerceIn(0f, 1f)), (1.4f + (i % 3) * 0.5f).dp.toPx(), pos)
        }
    }
    if (f.halo > 0f && sphereR > 0f) {
        drawCircle(
            Brush.radialGradient(listOf(src.accent.copy(alpha = 0.30f * f.halo), Color.Transparent), center = sphereCenter, radius = sphereR * 1.7f),
            radius = sphereR * 1.7f, center = sphereCenter,
        )
        drawCircle(mote.copy(alpha = 0.38f * f.halo), radius = sphereR * (1.12f + 0.12f * f.halo), center = sphereCenter, style = Stroke(1.5.dp.toPx()))
    }
    if (f.ring > 0f && sphereR > 0f) {
        val w = sphereR * 2.7f
        val h = w * 0.34f
        rotate(-14f, sphereCenter) {
            drawArc(
                mote.copy(alpha = 0.5f * f.ring), startAngle = f.ringRotation, sweepAngle = 250f, useCenter = false,
                topLeft = Offset(sphereCenter.x - w / 2f, sphereCenter.y - h / 2f), size = Size(w, h),
                style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

package app.focusmodeplus.core.designsystem.theme

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.focusmodeplus.core.designsystem.cosmic.CosmicQuality
import app.focusmodeplus.core.designsystem.cosmic.deviceCosmicQuality
import kotlin.math.max

/**
 * v23 dimensional hierarchy. Every raised surface takes one of five levels instead of its own
 * shadow values, so separation reads the same on every screen:
 *
 * - [ENVIRONMENT] (0): the warm planning background. No shadow.
 * - [SUPPORTING] (1): supporting cards (Today, reminders, activity, completed steps).
 * - [INTERACTIVE] (2): tappable cards and important controls; a press compresses them slightly.
 * - [PRIMARY] (3): the primary action or current state (Mission hero, current step, primary CTA):
 *   a stronger but restrained shadow and an optional Mission-colored ambient glow.
 * - [MODAL] (4): sheets, dialogs and the active Focus element: highest separation.
 *
 * Shadows stay aubergine-tinted (never black, PWA `--shadow`). Colored shadow and spot colors are
 * honoured from API 28; older devices fall back to the platform's neutral shadow, and the glow is
 * drawn as a soft radial pool beneath the surface (no blur, works on every API level).
 */
enum class DepthLevel { ENVIRONMENT, SUPPORTING, INTERACTIVE, PRIMARY, MODAL }

/** Shared values for one [DepthLevel]. Alphas are relative to the tint color. */
@Immutable
data class DepthSpec(
    val elevation: Dp,
    val ambientAlpha: Float,
    val spotAlpha: Float,
    /** Alpha of the Mission-colored ambient pool under the surface (0 = none). */
    val glowAlpha: Float,
    /** How far the glow pool reaches beyond the surface edge. */
    val glowSpread: Dp,
    /** Vertical offset of the glow pool (light falls slightly below the surface). */
    val glowOffsetY: Dp,
    /** Hairline border alpha on cream (`rgba(45,35,30,.10)` = 0.10). */
    val borderAlpha: Float,
    /** Scale while pressed (1 = no compression). */
    val pressedScale: Float,
)

object Depth {
    val Environment = DepthSpec(0.dp, 0f, 0f, 0f, 0.dp, 0.dp, 0f, 1f)
    val Supporting = DepthSpec(6.dp, 0.08f, 0.12f, 0f, 0.dp, 0.dp, 0.10f, 1f)
    val Interactive = DepthSpec(10.dp, 0.10f, 0.16f, 0.10f, 14.dp, 6.dp, 0.10f, 0.985f)
    val Primary = DepthSpec(16.dp, 0.14f, 0.22f, 0.30f, 22.dp, 10.dp, 0.30f, 0.985f)
    val Modal = DepthSpec(24.dp, 0.18f, 0.26f, 0.22f, 28.dp, 12.dp, 0.12f, 1f)

    fun of(level: DepthLevel): DepthSpec = when (level) {
        DepthLevel.ENVIRONMENT -> Environment
        DepthLevel.SUPPORTING -> Supporting
        DepthLevel.INTERACTIVE -> Interactive
        DepthLevel.PRIMARY -> Primary
        DepthLevel.MODAL -> Modal
    }

    /** True where the platform renders [Modifier.shadow]'s ambient and spot colors (API 28+). */
    val coloredShadowsSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
}

/**
 * Soft shadow for [level] in the tint color (aubergine by default). Draws nothing for
 * [DepthLevel.ENVIRONMENT]. Place it before `clip` so the shadow is not clipped away.
 */
fun Modifier.depthShadow(level: DepthLevel, shape: Shape, tint: Color = FocusPalette.Shadow): Modifier {
    val spec = Depth.of(level)
    if (spec.elevation.value <= 0f) return this
    return shadow(spec.elevation, shape, clip = false, ambientColor = tint.copy(alpha = spec.ambientAlpha), spotColor = tint.copy(alpha = spec.spotAlpha))
}

/**
 * Mission-colored ambient light beneath a surface: a radial pool, offset downwards, that reaches
 * [DepthSpec.glowSpread] beyond the surface. Decorative, drawn behind the content, never part of
 * semantics. [intensity] scales the level's alpha (pressed or focused states raise it gently).
 */
fun Modifier.ambientGlow(color: Color, level: DepthLevel, intensity: Float = 1f): Modifier {
    val spec = Depth.of(level)
    if (spec.glowAlpha <= 0f || intensity <= 0f || color.alpha <= 0f) return this
    return drawBehind {
        val spread = spec.glowSpread.toPx()
        val dy = spec.glowOffsetY.toPx()
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f + dy)
        val radius = max(w, h) / 2f + spread
        val alpha = (spec.glowAlpha * intensity).coerceIn(0f, 1f)
        drawRoundRect(
            Brush.radialGradient(
                0f to color.copy(alpha = color.alpha * alpha),
                0.55f to color.copy(alpha = color.alpha * alpha * 0.45f),
                1f to Color.Transparent,
                center = center, radius = radius,
            ),
            topLeft = Offset(-spread, -spread * 0.4f + dy),
            size = androidx.compose.ui.geometry.Size(w + spread * 2f, h + spread * 1.4f),
            cornerRadius = CornerRadius(spread * 1.6f),
        )
    }
}

/**
 * Press compression for an interactive surface (PWA `:active { transform: scale(.985) }`): a short
 * transform only, never layout. Reduced motion keeps the feedback but shortens it.
 */
@Composable
fun rememberPressScale(interactionSource: InteractionSource, level: DepthLevel = DepthLevel.INTERACTIVE, enabled: Boolean = true): State<Float> {
    val target = Depth.of(level).pressedScale
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = LocalMotion.current
    return animateFloatAsState(if (pressed && enabled) target else 1f, tween(motion.instant, easing = Easings.Standard), label = "pressScale")
}

/** Applies a [rememberPressScale] value in the draw layer (no recomposition, no relayout). */
fun Modifier.pressScale(scale: State<Float>): Modifier = graphicsLayer { scaleX = scale.value; scaleY = scale.value }

/**
 * Tier of the decorative depth effects, derived from the same device policy as the Cosmic Core
 * ([app.focusmodeplus.core.designsystem.cosmic.CosmicQuality]): information and hierarchy are
 * identical on every tier, only the cost of the effect changes.
 */
enum class VisualQuality { HIGH, BALANCED, LOW }

/** Test and preview override; null = the device tier. */
val LocalVisualQuality = staticCompositionLocalOf<VisualQuality?> { null }

/** The tier for this device (low-RAM and battery saver start lower, like the Core). */
@Composable
fun rememberVisualQuality(): VisualQuality {
    LocalVisualQuality.current?.let { return it }
    val context = LocalContext.current
    return remember(context) {
        when (deviceCosmicQuality(context)) {
            CosmicQuality.HIGH -> VisualQuality.HIGH
            CosmicQuality.BALANCED -> VisualQuality.BALANCED
            CosmicQuality.LOW -> VisualQuality.LOW
        }
    }
}

/** How one Mission step recedes behind the current step (PWA `mission-depth-near/far`). */
@Immutable
data class RecedeStyle(val alpha: Float, val scale: Float, val blur: Dp, val offsetY: Dp) {
    val isIdentity: Boolean get() = alpha >= 1f && scale >= 1f && blur.value <= 0f && offsetY.value == 0f

    companion object { val None = RecedeStyle(1f, 1f, 0.dp, 0.dp) }
}

/**
 * The v23 receding policy for the Mission route. Pure, so it is unit-tested.
 *
 * - The current step and an intentionally opened (or focused) step are always sharp.
 * - Completed steps stay readable: a gentle alpha and scale, never blurred, so progress is visible.
 * - Future steps recede progressively: the next one stays identifiable, farther ones get softer.
 * - True blur only on [VisualQuality.HIGH] (restrained) and [VisualQuality.BALANCED] (smaller),
 *   only for the three nearest future steps (no RenderEffect on many items), and never with
 *   reduced motion or on [VisualQuality.LOW]: those keep alpha and scale only.
 * - Reduced motion also removes the vertical depth offset (no spatial shift).
 *
 * Blur is a draw effect only: semantics (TalkBack) always read the full step.
 */
object StepRecede {
    const val MAX_BLURRED_DISTANCE = 3

    fun style(distance: Int, completed: Boolean, opened: Boolean, quality: VisualQuality, reducedMotion: Boolean): RecedeStyle {
        if (distance <= 0 || opened) return RecedeStyle.None
        if (completed) {
            val near = distance == 1
            return RecedeStyle(if (near) 0.9f else 0.8f, if (near) 0.99f else 0.98f, 0.dp, if (reducedMotion) 0.dp else 3.dp)
        }
        val alpha = when (distance) { 1 -> 0.78f; 2 -> 0.58f; else -> 0.46f }
        val scale = when (distance) { 1 -> 0.978f; 2 -> 0.962f; else -> 0.952f }
        val blurAllowed = !reducedMotion && quality != VisualQuality.LOW && distance <= MAX_BLURRED_DISTANCE
        val blur = when {
            !blurAllowed -> 0.dp
            quality == VisualQuality.HIGH -> when (distance) { 1 -> 1.1.dp; 2 -> 1.8.dp; else -> 2.3.dp }
            else -> when (distance) { 1 -> 0.6.dp; 2 -> 1.0.dp; else -> 1.3.dp }
        }
        return RecedeStyle(alpha, scale, blur, if (reducedMotion) 0.dp else (-4).dp)
    }
}

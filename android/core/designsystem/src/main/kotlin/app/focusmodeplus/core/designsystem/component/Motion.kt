package app.focusmodeplus.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.focusmodeplus.core.designsystem.theme.Easings
import app.focusmodeplus.core.designsystem.theme.FocusPalette
import app.focusmodeplus.core.designsystem.theme.LocalMotion
import kotlinx.coroutines.delay

/**
 * v23 shared reveal: a brief fade and a short rise, [index] × the stagger token after the first
 * composition. Used for sheet rows and the Briefing sections so the eye reads them in order.
 *
 * - Start: transparent, 12 dp lower. End: opaque, in place.
 * - Interruption: none needed; it only animates draw-layer properties of content that is already
 *   laid out and interactive (a tap during the reveal works).
 * - Reduced motion: no rise, no stagger, a short fade.
 * - Disposal: the animation belongs to the composition and stops with it.
 * - It plays once per screen instance: the played flag survives recomposition, configuration
 *   changes and Flow emissions, so data updates never replay it.
 */
@Composable
fun Reveal(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val motion = LocalMotion.current
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (played) return@LaunchedEffect
        played = true
        if (motion.stagger > 0 && index > 0) delay(index.toLong() * motion.stagger)
        progress.animateTo(1f, tween(motion.reveal, easing = Easings.Standard))
    }
    val travel = motion.travel
    Box(
        modifier.graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = if (travel) (1f - p) * 12.dp.toPx() else 0f
        },
    ) { content() }
}

/**
 * The shared modal sheet: the Focus Mode+ surface, a soft aubergine scrim (the background dims,
 * it never goes black) and the platform's vertical rise. Content may use [Reveal] for a brief
 * stagger. Closing through [SheetState.hide] keeps the reverse motion instead of an abrupt
 * removal; the caller's state changes (navigation, persistence) never wait for it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor: Color = FocusPalette.Surface,
    contentColor: Color = contentColorFor(containerColor),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        containerColor = containerColor,
        contentColor = contentColor,
        scrimColor = SheetScrim,
        content = content,
    )
}

/** PWA `#missionSheetV116` backdrop rgba(24,16,32,.46): an aubergine dim, never black. */
val SheetScrim = Color(0x75181020)

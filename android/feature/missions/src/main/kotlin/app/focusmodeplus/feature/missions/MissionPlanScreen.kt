package app.focusmodeplus.feature.missions

import app.focusmodeplus.core.designsystem.theme.rememberVisualQuality
import app.focusmodeplus.core.designsystem.theme.depthShadow
import app.focusmodeplus.core.designsystem.theme.ambientGlow
import app.focusmodeplus.core.designsystem.theme.TouchTarget
import app.focusmodeplus.core.designsystem.theme.StepRecede
import app.focusmodeplus.core.designsystem.theme.RecedeStyle
import app.focusmodeplus.core.designsystem.theme.LocalMotion
import app.focusmodeplus.core.designsystem.theme.LabelType
import app.focusmodeplus.core.designsystem.theme.Easings
import app.focusmodeplus.core.designsystem.theme.DepthLevel
import app.focusmodeplus.core.designsystem.cosmic.launchSetupLayer
import app.focusmodeplus.core.designsystem.cosmic.LocalFocusLaunch
import app.focusmodeplus.core.designsystem.cosmic.LaunchSource
import app.focusmodeplus.core.designsystem.cosmic.LaunchOrigin
import app.focusmodeplus.core.designsystem.cosmic.LaunchAnchor
import app.focusmodeplus.core.designsystem.component.lerpColor
import app.focusmodeplus.core.designsystem.component.MissionButton
import androidx.compose.ui.unit.em
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.runtime.remember
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.focusmodeplus.core.designsystem.component.AubergineSurface
import app.focusmodeplus.core.designsystem.component.EmptyState
import app.focusmodeplus.core.designsystem.component.FocusCard
import app.focusmodeplus.core.designsystem.component.FocusTopBar
import app.focusmodeplus.core.designsystem.component.ReadableWidth
import app.focusmodeplus.core.designsystem.component.SecondaryButton
import app.focusmodeplus.core.designsystem.icon.FocusIcons
import app.focusmodeplus.core.designsystem.theme.FocusPalette
import app.focusmodeplus.core.designsystem.theme.MissionTone
import app.focusmodeplus.core.designsystem.theme.MissionTones
import app.focusmodeplus.core.designsystem.theme.Radii
import app.focusmodeplus.core.designsystem.theme.Spacing
import app.focusmodeplus.core.domain.mission.MissionCalendar
import app.focusmodeplus.core.domain.mission.MissionRules
import app.focusmodeplus.core.domain.mission.StepState
import app.focusmodeplus.core.model.Mission
import app.focusmodeplus.core.model.MissionStatus
import app.focusmodeplus.core.model.MissionStep
import java.time.format.DateTimeFormatter
import java.util.Locale

data class MissionDetailActions(
    val onBack: () -> Unit,
    val onOpenSession: () -> Unit,
    val onOpenResult: (String) -> Unit = {},
)

@Composable
fun MissionPlanRoute(actions: MissionDetailActions, snackbar: SnackbarHostState, viewModel: MissionDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launch = LocalFocusLaunch.current
    LaunchedEffect(viewModel) {
        viewModel.events.collect { e ->
            when (e) {
                MissionDetailEvent.OpenSession -> actions.onOpenSession()
                is MissionDetailEvent.OpenResult -> actions.onOpenResult(e.sessionId)
                MissionDetailEvent.Closed -> actions.onBack()
                is MissionDetailEvent.Message -> { launch?.disarm(); snackbar.showSnackbar(e.text) }
            }
        }
    }
    MissionPlanScreen(
        state, actions.onBack,
        PlanCallbacks(viewModel::startCurrentStep, viewModel::openSession, viewModel::openReview, viewModel::archive, viewModel::restore, viewModel::delete, viewModel::rename),
    )
}

data class PlanCallbacks(
    val onStart: () -> Unit = {},
    val onOpenSession: () -> Unit = {},
    val onReview: () -> Unit = {},
    val onArchive: () -> Unit = {},
    val onRestore: () -> Unit = {},
    val onDelete: () -> Unit = {},
    /** PWA "Umbenennen": the title only; id, colour, steps, History and reminders stay. */
    val onRename: (String) -> Unit = {},
)

private val PLAN_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d. MMM yyyy", Locale.GERMAN)

/** PWA hero status line (`aiPlanStatus`). */
internal fun planStatus(m: Mission): String = when {
    m.status == MissionStatus.COMPLETED -> "Mission abgeschlossen"
    m.status == MissionStatus.ARCHIVED -> "Archiviert"
    m.completedStepCount == 0 -> "Bereit für den ersten Schritt"
    else -> m.currentStep?.let { "Schritt ${m.steps.indexOf(it) + 1} von ${m.steps.size} als Nächstes" } ?: "Alle Schritte bearbeitet"
}

@Composable
fun MissionPlanScreen(state: MissionDetailUiState, onBack: () -> Unit, callbacks: PlanCallbacks) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmArchive by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    // PWA `toggleFutureStepV81`: one future step may be opened at a time; it is shown sharp.
    var openedStep by rememberSaveable { mutableStateOf(-1) }
    // v23 launch: "Schritt starten" arms the Cosmic Core transition from the step's number tile,
    // then starts the step exactly as before; the Plan fades as one surface under the Focus wash.
    val launch = LocalFocusLaunch.current
    val reduced = LocalMotion.current.reduced
    val anchor = remember { LaunchAnchor() }
    val startStep = {
        val tone = state.item?.let { MissionTones.of(it.theme) }
        if (tone != null && anchor.ready && state.canStartCurrent && !state.busy) {
            val minutes = state.mission?.currentStep?.durationMinutes ?: 25
            launch?.arm(LaunchSource(LaunchOrigin.MISSION, anchor.center, anchor.size, accent = tone.accentStrong, energy = (minutes / 60f).coerceIn(0f, 1f)), reduced)
        }
        callbacks.onStart()
    }
    val stepCallbacks = callbacks.copy(onStart = startStep)
    ReadableWidth(Modifier.fillMaxSize().background(FocusPalette.Cream)) {
        LazyColumn(
            Modifier.fillMaxSize().launchSetupLayer(launch, LaunchOrigin.MISSION).systemBarsPadding().testTag("mission_detail"),
            contentPadding = PaddingValues(start = Spacing.screenHorizontal, end = Spacing.screenHorizontal, top = Spacing.sm, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item {
                FocusTopBar(onBack = onBack, title = "Focus Mission") {
                    if (state.mission != null) {
                        androidx.compose.material3.IconButton(onClick = { renaming = true }, enabled = !state.busy, modifier = Modifier.size(48.dp).testTag("plan_rename")) {
                            Icon(FocusIcons.Pencil, contentDescription = "Mission umbenennen", tint = FocusPalette.Graphite)
                        }
                    }
                }
            }
            val item = state.item
            if (state.notFound || item == null) {
                if (!state.loading) item { EmptyState(FocusIcons.Info, "Mission nicht gefunden", "Diese Mission existiert auf diesem Gerät nicht (mehr).") }
                return@LazyColumn
            }
            val m = item.mission
            val tone = MissionTones.of(item.theme)
            item { PlanHero(m, tone, state) }
            item {
                Row(Modifier.padding(top = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    Text("Deine Missionsschritte", style = MaterialTheme.typography.titleMedium, color = FocusPalette.Graphite, modifier = Modifier.weight(1f).semantics { heading() })
                    Text("${m.completedStepCount} von ${m.steps.size} erledigt", style = MaterialTheme.typography.labelMedium, color = FocusPalette.GraphiteSoft)
                }
            }
            item {
                val currentIndex = m.steps.indexOfFirst { (state.stepStates[it.id] ?: StepState.UPCOMING).isCurrent }
                val quality = rememberVisualQuality()
                Column(Modifier.semantics { collectionInfo = CollectionInfo(m.steps.size, 1) }) {
                    m.steps.forEachIndexed { i, step ->
                        val stepState = state.stepStates[step.id] ?: StepState.UPCOMING
                        val recede = StepRecede.style(
                            distance = if (currentIndex < 0) 0 else kotlin.math.abs(i - currentIndex),
                            completed = stepState == StepState.COMPLETED, opened = openedStep == i, quality = quality, reducedMotion = reduced,
                        )
                        RouteStep(
                            index = i, total = m.steps.size, step = step, state = stepState, tone = tone,
                            canStart = state.canStartCurrent && !state.busy, callbacks = stepCallbacks,
                            recede = recede, opened = openedStep == i, onToggle = { openedStep = if (openedStep == i) -1 else i },
                            anchor = anchor,
                        )
                    }
                }
            }
            if (m.summary.isNotBlank()) item { WhyCard(m.summary) }
            if (state.otherSessionActive) {
                item { Text("Eine andere Fokus-Sitzung läuft gerade. Beende sie, um diesen Schritt zu starten.", style = MaterialTheme.typography.bodySmall, color = FocusPalette.GraphiteSoft) }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(top = Spacing.sm)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        when (m.status) {
                            MissionStatus.ACTIVE -> SecondaryButton("Archivieren", { confirmArchive = true }, Modifier.weight(1f).testTag("plan_archive"), enabled = !state.busy, icon = FocusIcons.Archive)
                            MissionStatus.ARCHIVED -> SecondaryButton(
                                "Wieder aktivieren", callbacks.onRestore, Modifier.weight(1f).testTag("plan_restore"),
                                enabled = !state.busy && state.activeCount < 2, icon = FocusIcons.Rotate,
                            )
                            MissionStatus.COMPLETED -> Unit
                        }
                        SecondaryButton("Löschen", { confirmDelete = true }, Modifier.weight(1f).testTag("plan_delete"), enabled = !state.busy, icon = FocusIcons.Trash)
                    }
                    Text("Abgeschlossene Sitzungen dieser Mission bleiben im Verlauf erhalten.", style = MaterialTheme.typography.bodySmall, color = FocusPalette.GraphiteSoft, modifier = Modifier.padding(top = Spacing.xs))
                }
            }
        }
    }
    if (confirmArchive) {
        AlertDialog(
            onDismissRequest = { confirmArchive = false },
            title = { Text("Mission archivieren?") },
            text = { Text("Sie verschwindet von Home und zählt nicht mehr als aktiv. Fortschritt und Verlauf bleiben erhalten; du kannst sie später wieder aktivieren.") },
            confirmButton = { TextButton(onClick = { confirmArchive = false; callbacks.onArchive() }, Modifier.testTag("plan_archive_confirm")) { Text("Archivieren") } },
            dismissButton = { TextButton(onClick = { confirmArchive = false }) { Text("Abbrechen") } },
        )
    }
    if (renaming) {
        state.mission?.let { m -> RenameDialog(m.title, onDismiss = { renaming = false }, onSave = { renaming = false; callbacks.onRename(it) }) }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Mission löschen?") },
            text = { Text("Die Mission, ihre Schritte, ihr Fortschritt und ihre Erinnerungen werden von diesem Gerät entfernt. Deine Fokus-Sitzungen bleiben im Verlauf erhalten. Das kann nicht rückgängig gemacht werden.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; callbacks.onDelete() }, Modifier.testTag("plan_delete_confirm")) { Text("Löschen") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun PlanHero(m: Mission, tone: MissionTone, state: MissionDetailUiState) {
    AubergineSurface(Modifier.fillMaxWidth().testTag("plan_hero"), tone = tone, contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(Radii.sm).background(Color.White.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(FocusIcons.Target, null, tint = tone.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(Spacing.xs))
            Text(typeKicker(m.type).uppercase() + (m.subject.takeIf { it.isNotBlank() && it != "Allgemein" }?.let { " · ${it.uppercase()}" } ?: ""),
                style = MaterialTheme.typography.labelSmall, color = FocusPalette.HeroKicker, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            MissionCalendar.deadlineOf(m)?.let { d ->
                Row(Modifier.clip(Radii.pill).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = 10.dp, vertical = 5.dp).semantics(mergeDescendants = true) { contentDescription = "Frist: ${PLAN_DATE.format(d)}" }, verticalAlignment = Alignment.CenterVertically) {
                    Icon(FocusIcons.Calendar, null, tint = tone.accent, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(PLAN_DATE.format(d), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp), color = tone.accent)
                }
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(m.title, style = MaterialTheme.typography.headlineMedium, color = Color.White, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(Spacing.md))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.semantics(mergeDescendants = true) {
                contentDescription = "Fortschritt ${m.progressPercent} Prozent, ${m.completedStepCount} von ${m.steps.size} Schritten erledigt. ${planStatus(m)}"
                progressBarRangeInfo = ProgressBarRangeInfo(m.progressPercent / 100f, 0f..1f)
            },
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${m.progressPercent}", style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp), color = Color.White)
                Text("%", style = MaterialTheme.typography.titleLarge, color = tone.accent, modifier = Modifier.padding(bottom = 6.dp))
            }
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(planStatus(m), style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text("${m.completedStepCount} von ${m.steps.size} Schritten erledigt", style = MaterialTheme.typography.bodySmall, color = FocusPalette.HeroCopy)
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        // PWA `.mp-route`: one segment per step; done = tone, current = white glow. Decorative.
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            m.steps.forEach { s ->
                val st = state.stepStates[s.id]
                val color = when (st) {
                    StepState.COMPLETED -> tone.accent
                    StepState.CURRENT, StepState.IN_PROGRESS, StepState.NEEDS_REVIEW -> Color.White
                    else -> Color.White.copy(alpha = 0.14f)
                }
                Box(Modifier.weight(1f).height(6.dp).then(if (color == Color.White) Modifier.shadow(6.dp, Radii.pill, ambientColor = tone.glow, spotColor = tone.glow) else Modifier).clip(Radii.pill).background(color))
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Row(Modifier.fillMaxWidth()) {
            Meta("Offen", "${m.openStepCount}", Modifier.weight(1f))
            Meta("Restzeit", if (m.remainingMinutes > 0) formatTotal(m.remainingMinutes) else "–", Modifier.weight(1f))
            Meta("Nächster Fokus", m.currentStep?.let { "${it.durationMinutes} Min." } ?: "–", Modifier.weight(1f))
        }
    }
}

@Composable
private fun Meta(label: String, value: String, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = FocusPalette.HeroCopy, maxLines = 2)
        Text(value, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
    }
}

private val StepState.isCurrent: Boolean get() = this == StepState.CURRENT || this == StepState.IN_PROGRESS || this == StepState.NEEDS_REVIEW

/**
 * One stop on the plotted route: a node on a continuous line, then the step. The current step is
 * the dominant card with its action (v23: the PWA's light Mission card); completed steps stay
 * readable and future steps recede by distance ([StepRecede]) unless the user opens one.
 */
@Composable
private fun RouteStep(
    index: Int,
    total: Int,
    step: MissionStep,
    state: StepState,
    tone: MissionTone,
    canStart: Boolean,
    callbacks: PlanCallbacks,
    recede: RecedeStyle = RecedeStyle.None,
    opened: Boolean = false,
    onToggle: () -> Unit = {},
    anchor: LaunchAnchor? = null,
) {
    val current = state.isCurrent
    val spoken = when (state) {
        StepState.COMPLETED -> "erledigt"
        StepState.CURRENT -> "aktueller Schritt"
        StepState.IN_PROGRESS -> "läuft gerade"
        StepState.NEEDS_REVIEW -> "Ergebnis offen"
        StepState.UPCOMING -> "noch offen"
    }
    Box(
        Modifier.fillMaxWidth()
            .semantics { collectionItemInfo = CollectionItemInfo(index, 1, 0, 1) }
            .testTag("plan_step_$index"),
    ) {
        // Route column: line above, node, line below. It takes the card's height through
        // matchParentSize (measured after the card), so no child is ever asked for intrinsics:
        // the cards animate their size and must not be measured twice.
        Box(Modifier.matchParentSize().clearAndSetSemantics { }) {
        Box(Modifier.width(36.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Canvas(Modifier.fillMaxSize()) {
                val x = size.width / 2f
                val nodeY = 30.dp.toPx()
                val doneColor = tone.accentStrong
                val upcoming = FocusPalette.OutlineStrong
                if (index > 0) drawLine(if (state == StepState.COMPLETED || current) doneColor else upcoming, Offset(x, 0f), Offset(x, nodeY), strokeWidth = 3.dp.toPx())
                if (index < total - 1) {
                    drawLine(
                        if (state == StepState.COMPLETED) doneColor else upcoming, Offset(x, nodeY), Offset(x, size.height), strokeWidth = 3.dp.toPx(),
                        pathEffect = if (state == StepState.COMPLETED) null else PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                    )
                }
            }
            Box(
                Modifier.padding(top = if (current) 16.dp else 18.dp).size(if (current) 28.dp else 24.dp).clip(CircleShape)
                    .background(
                        when (state) {
                            StepState.COMPLETED -> tone.accentStrong
                            StepState.UPCOMING -> FocusPalette.Surface
                            else -> tone.base
                        },
                    )
                    .border(BorderStroke(if (current) 3.dp else 1.5.dp, if (state == StepState.UPCOMING) FocusPalette.OutlineStrong else tone.accentStrong), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (state == StepState.COMPLETED) Icon(FocusIcons.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                else Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = if (state == StepState.UPCOMING) FocusPalette.GraphiteSoft else Color.White)
            }
        }
        }
        Box(Modifier.fillMaxWidth().padding(start = 36.dp + Spacing.xs, top = 6.dp, bottom = 6.dp)) {
            if (current) {
                CurrentStepCard(index, total, step, state, spoken, tone, canStart, callbacks, anchor)
            } else {
                RecedingStepCard(index, total, step, state, spoken, recede, opened, onToggle)
            }
        }
    }
}

/**
 * PWA `#aiPlanSteps .mission-step-active`: a warm light card that fades into the Mission tint,
 * a Mission-colored border and ambient light, the gradient number tile, the green "Aktueller
 * Schritt" pill (restrained green: this is the active state), the dark duration pill, the tools,
 * the optional "Warum dieser Schritt?" disclosure and the Mission-gradient start action.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrentStepCard(
    index: Int,
    total: Int,
    step: MissionStep,
    state: StepState,
    spoken: String,
    tone: MissionTone,
    canStart: Boolean,
    callbacks: PlanCallbacks,
    anchor: LaunchAnchor?,
) {
    val shape = RoundedCornerShape(26.dp)
    // Compact on 320 dp class windows. Read from the window, not BoxWithConstraints: the route row
    // asks its children for intrinsic heights, which a SubcomposeLayout cannot answer.
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val compact = windowWidth > 0.dp && windowWidth < 360.dp
    Box(Modifier.fillMaxWidth()) {
        val tile = if (compact) 46.dp else 52.dp
        Column(
            Modifier.fillMaxWidth()
                .ambientGlow(tone.accentStrong, DepthLevel.PRIMARY, intensity = 0.55f)
                .depthShadow(DepthLevel.PRIMARY, shape, tint = tone.base)
                .clip(shape)
                .background(Brush.verticalGradient(0f to CurrentCardTop, 0.55f to CurrentCardTop, 1f to tone.tint))
                .border(BorderStroke(1.5.dp, lerpColor(FocusPalette.Outline, tone.accentStrong, 0.42f)), shape)
                .padding(if (compact) 16.dp else 18.dp)
                .testTag("plan_current_step"),
        ) {
            Column(Modifier.semantics(mergeDescendants = true) { stateDescription = spoken; contentDescription = "Schritt ${index + 1} von $total: ${step.title}, ${step.durationMinutes} Minuten, $spoken" }) {
                // Pills share a line and the duration sits right; on narrow cards with large text the
                // duration wraps below instead of being squeezed (320 dp at 160 %).
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.heightIn(min = 30.dp), contentAlignment = Alignment.CenterStart) { StatusPill(state, tone) }
                    Spacer(Modifier.weight(1f))
                    Row(
                        Modifier.heightIn(min = 30.dp).clip(Radii.pill).background(tone.base).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(FocusIcons.Clock, null, tint = tone.accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("${step.durationMinutes} Min.", style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold), color = Color.White, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Gradient number tile: the launch source of a Mission Session.
                    Box(
                        Modifier.size(tile)
                            .then(if (anchor == null) Modifier else Modifier.onGloballyPositioned { c -> val b = c.boundsInRoot(); anchor.center = b.center; anchor.size = b.width })
                            .depthShadow(DepthLevel.INTERACTIVE, Radii.md, tint = tone.base)
                            .clip(Radii.md)
                            .background(Brush.linearGradient(listOf(tone.accentStrong, tone.base), start = Offset(0f, 0f), end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${index + 1}", style = MaterialTheme.typography.headlineSmall.copy(fontSize = if (compact) 20.sp else 22.sp, fontWeight = FontWeight.Black), color = Color.White)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            when (state) {
                                StepState.IN_PROGRESS -> "LÄUFT GERADE"
                                StepState.NEEDS_REVIEW -> "ERGEBNIS OFFEN"
                                else -> "SCHRITT ${index + 1} VON $total"
                            },
                            style = LabelType.Kicker.copy(letterSpacing = 0.06.em), color = tone.ink,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(step.title, style = MaterialTheme.typography.titleLarge.copy(fontSize = if (compact) 20.sp else 22.sp, fontWeight = FontWeight.Black, lineHeight = 1.16.em, letterSpacing = (-0.025).em), color = FocusPalette.Graphite)
                    }
                }
                if (step.task.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(step.task, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 1.5.em), color = StepTaskInk)
                }
            }
            if (step.requiredTools.isNotEmpty()) {
                // PWA `mp-tools` ("Du brauchst"): the Worker's tools for this step, text only.
                Spacer(Modifier.height(12.dp))
                Column(Modifier.semantics(mergeDescendants = true) {}.testTag("plan_step_tools")) {
                    Text("Du brauchst", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold), color = ToolLabelInk)
                    Spacer(Modifier.height(6.dp))
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        step.requiredTools.forEach {
                            Text(
                                it, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp), color = ToolInk, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clip(Radii.pill).background(ToolSurface).border(BorderStroke(1.dp, FocusPalette.Outline), Radii.pill).padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            val reason = step.reason.trim()
            if (reason.isNotEmpty() && reason != step.task.trim()) StepWhy(reason, tone)
            Spacer(Modifier.height(16.dp))
            when (state) {
                StepState.IN_PROGRESS -> MissionButton("Sitzung öffnen", callbacks.onOpenSession, tone, Modifier.fillMaxWidth().testTag("plan_open_session"), icon = FocusIcons.Clock)
                StepState.NEEDS_REVIEW -> MissionButton("Ergebnis bewerten", callbacks.onReview, tone, Modifier.fillMaxWidth().testTag("plan_review"), icon = FocusIcons.Check)
                else -> MissionButton("Schritt ${index + 1} starten", callbacks.onStart, tone, Modifier.fillMaxWidth().testTag("mission_start_step"), enabled = canStart, icon = FocusIcons.PlayFilled)
            }
        }
    }
}

/** PWA `.mp-active-chip`: green with a live dot only for the active state; review is a neutral tint. */
@Composable
private fun StatusPill(state: StepState, tone: MissionTone) {
    val active = state != StepState.NEEDS_REVIEW
    Row(
        Modifier.heightIn(min = 28.dp).clip(Radii.pill).background(if (active) FocusPalette.GreenTint else tone.tint).padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (active) {
            Box(Modifier.size(13.dp).clip(CircleShape).background(FocusPalette.GreenInk.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(LiveDot))
            }
            Spacer(Modifier.width(5.dp))
        }
        Text(
            when (state) {
                StepState.IN_PROGRESS -> "Läuft gerade"
                StepState.NEEDS_REVIEW -> "Ergebnis offen"
                else -> "Aktueller Schritt"
            },
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold),
            color = if (active) FocusPalette.GreenInk else tone.ink, maxLines = 1,
        )
    }
}

/** PWA `.mp-step-why`: a quiet disclosure inside the current step; the text expands smoothly. */
@Composable
private fun StepWhy(reason: String, tone: MissionTone) {
    var open by rememberSaveable { mutableStateOf(false) }
    val motion = LocalMotion.current
    val chevron by animateFloatAsState(if (open) 180f else 0f, tween(motion.fast, easing = Easings.Standard), label = "whyChevron")
    Column(
        Modifier.padding(top = 12.dp).fillMaxWidth().clip(Radii.md).background(Color.White.copy(alpha = 0.72f)).border(BorderStroke(1.dp, FocusPalette.Outline), Radii.md)
            .testTag("plan_step_why"),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = TouchTarget.min).clickable(role = Role.Button, onClickLabel = if (open) "Begründung ausblenden" else "Begründung anzeigen") { open = !open }
                .semantics { stateDescription = if (open) "geöffnet" else "geschlossen" }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(FocusIcons.Sparkle, null, tint = tone.ink, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Warum dieser Schritt?", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold), color = tone.ink, modifier = Modifier.weight(1f))
            Icon(FocusIcons.ChevronDown, null, tint = tone.ink, modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = chevron })
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(motion.expand, easing = Easings.Standard), expandFrom = Alignment.Top) + fadeIn(tween(motion.expand, delayMillis = if (motion.travel) motion.instant else 0)),
            exit = shrinkVertically(tween(motion.fast, easing = Easings.Exit), shrinkTowards = Alignment.Top) + fadeOut(tween(motion.fast)),
        ) {
            Text(reason, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp, lineHeight = 1.5.em), color = StepTaskInk, modifier = Modifier.padding(start = 36.dp, end = 12.dp, bottom = 12.dp))
        }
    }
}

/**
 * Completed and future steps. Completed: readable, never blurred. Future: recede by distance
 * (alpha, scale, a small offset towards the current step and, on capable tiers, a restrained
 * blur); a tap opens one future step sharp with its full task and reason (PWA `expanded`).
 * Depth changes settle with the plan's easing; the blur itself is a draw effect only.
 */
@Composable
private fun RecedingStepCard(
    index: Int,
    total: Int,
    step: MissionStep,
    state: StepState,
    spoken: String,
    recede: RecedeStyle,
    opened: Boolean,
    onToggle: () -> Unit,
) {
    val motion = LocalMotion.current
    val spec = tween<Float>(motion.normal, easing = Easings.Settle)
    val alpha by animateFloatAsState(recede.alpha, spec, label = "recedeAlpha")
    val scale by animateFloatAsState(recede.scale, spec, label = "recedeScale")
    val offset by animateFloatAsState(recede.offsetY.value, spec, label = "recedeOffset")
    val completed = state == StepState.COMPLETED
    val future = state == StepState.UPCOMING
    val reason = step.reason.trim().takeIf { it.isNotEmpty() && it != step.task.trim() }
    FocusCard(
        Modifier.fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                translationY = offset.dp.toPx()
            }
            .then(if (recede.blur.value > 0f) Modifier.blur(recede.blur, BlurredEdgeTreatment.Unbounded) else Modifier)
            .then(if (future) Modifier.animateContentSize(tween(motion.expand, easing = Easings.Standard)) else Modifier)
            .semantics(mergeDescendants = true) {
                stateDescription = if (future) (if (opened) "$spoken, aufgeklappt" else "$spoken, zugeklappt") else spoken
                contentDescription = "Schritt ${index + 1} von $total: ${step.title}, ${step.durationMinutes} Minuten, $spoken"
            }
            .testTag("plan_step_card_$index"),
        color = if (completed) FocusPalette.Surface else FocusPalette.Surface.copy(alpha = 0.86f),
        depth = if (completed) DepthLevel.SUPPORTING else if (opened) DepthLevel.INTERACTIVE else DepthLevel.SUPPORTING,
        onClick = if (future) onToggle else null,
        onClickLabel = if (future) (if (opened) "Schritt zuklappen" else "Schritt aufklappen") else null,
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    step.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (completed) FontWeight.Bold else FontWeight.ExtraBold),
                    color = if (completed) FocusPalette.GraphiteSoft else FocusPalette.Graphite, maxLines = if (opened) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
                )
                if (step.task.isNotBlank() && !completed) {
                    Text(step.task, style = MaterialTheme.typography.bodySmall, color = FocusPalette.GraphiteSoft, maxLines = if (opened) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
                }
                if (opened && reason != null) {
                    Text(reason, style = MaterialTheme.typography.bodySmall, color = StepTaskInk, modifier = Modifier.padding(top = 6.dp))
                }
            }
            Spacer(Modifier.width(Spacing.xs))
            Text(
                if (completed) "Erledigt" else "${step.durationMinutes} Min.",
                style = MaterialTheme.typography.labelMedium,
                color = if (completed) FocusPalette.GreenInk else FocusPalette.GraphiteSoft,
                modifier = Modifier.clip(Radii.pill).background(if (completed) CompletedPill else Color.Transparent).padding(horizontal = if (completed) 8.dp else 0.dp, vertical = 3.dp),
            )
        }
    }
}

/** PWA plan card colors: `#FFFDF9` face, `#5C544D` task copy, `.mp-tool` chips, the live dot. */
private val CurrentCardTop = Color(0xFFFFFDF9)
private val StepTaskInk = Color(0xFF5C544D)
private val ToolLabelInk = Color(0xFF8A8178)
private val ToolInk = Color(0xFF3D3631)
private val ToolSurface = Color(0xFFF3EEE4)
private val LiveDot = Color(0xFF16A34A)
private val CompletedPill = Color(0xFFE3F4EA)

@Composable
private fun WhyCard(text: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    FocusCard(Modifier.fillMaxWidth().padding(top = Spacing.xs), contentPadding = PaddingValues(Spacing.md)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(Radii.sm).clickable(role = Role.Button, onClickLabel = "So ist deine Mission aufgebaut") { open = !open }
                .semantics { stateDescription = if (open) "geöffnet" else "geschlossen" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Warum so?", style = MaterialTheme.typography.titleSmall, color = FocusPalette.Graphite)
                Text("So ist deine Mission aufgebaut", style = MaterialTheme.typography.bodySmall, color = FocusPalette.GraphiteSoft)
            }
            Icon(if (open) FocusIcons.ChevronDown else FocusIcons.ChevronRight, null, tint = FocusPalette.GraphiteSoft, modifier = Modifier.size(18.dp))
        }
        val motion = LocalMotion.current
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(motion.expand, easing = Easings.Standard), expandFrom = Alignment.Top) + fadeIn(tween(motion.expand)),
            exit = shrinkVertically(tween(motion.fast, easing = Easings.Exit), shrinkTowards = Alignment.Top) + fadeOut(tween(motion.fast)),
        ) {
            Text(text, style = MaterialTheme.typography.bodySmall, color = FocusPalette.Graphite, modifier = Modifier.padding(top = Spacing.xs))
        }
    }
}

/** PWA `openRenameMissionV116`: one field (80 characters), "Speichern" only with a usable title. */
@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(current) }
    val clean = MissionRules.cleanTitle(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mission umbenennen") },
        text = {
            Column {
                Text("Der Plan und die bisherige Historie bleiben unverändert.", style = MaterialTheme.typography.bodyMedium, color = FocusPalette.GraphiteSoft)
                Spacer(Modifier.height(Spacing.sm))
                androidx.compose.material3.OutlinedTextField(
                    value = text, onValueChange = { text = it.take(MissionRules.TITLE_MAX) }, singleLine = true,
                    label = { Text("Titel") }, supportingText = { Text("${text.length} / ${MissionRules.TITLE_MAX}") },
                    modifier = Modifier.fillMaxWidth().testTag("plan_rename_field"),
                )
            }
        },
        confirmButton = { TextButton(onClick = { clean?.let(onSave) }, enabled = clean != null && clean != current, modifier = Modifier.testTag("plan_rename_save")) { Text("Speichern") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}

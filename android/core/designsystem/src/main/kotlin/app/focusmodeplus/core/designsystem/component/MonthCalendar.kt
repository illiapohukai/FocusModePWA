package app.focusmodeplus.core.designsystem.component

import java.time.DayOfWeek
import app.focusmodeplus.core.designsystem.theme.rememberPressScale
import app.focusmodeplus.core.designsystem.theme.pressScale
import app.focusmodeplus.core.designsystem.theme.TouchTarget
import app.focusmodeplus.core.designsystem.theme.LocalMotion
import app.focusmodeplus.core.designsystem.theme.Easings
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.focusmodeplus.core.designsystem.icon.FocusIcons
import app.focusmodeplus.core.designsystem.theme.FocusPalette
import app.focusmodeplus.core.designsystem.theme.Radii
import app.focusmodeplus.core.designsystem.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class CalendarMarkKind { DEADLINE, START, DONE, FOCUS }

/** An existing Mission date on a day (PWA `.hc-mark`), drawn in the Mission's identity tone. */
@Immutable data class CalendarMark(val kind: CalendarMarkKind, val color: Color)

/**
 * One day cell. [label] is the full spoken description (date, "Heute", every Mission date on it,
 * "nicht wählbar"); [enabled] decides whether the cell is interactive at all.
 */
@Immutable
data class CalendarDay(
    val date: LocalDate,
    val inMonth: Boolean,
    val marks: List<CalendarMark> = emptyList(),
    val deadlineColor: Color? = null,
    val enabled: Boolean = true,
    val label: String = "",
)

/** The new Mission's chosen dates in the Creation planner (PWA `is-new-deadline`, `is-new-start`, range). */
@Immutable data class CalendarSelection(val deadline: LocalDate? = null, val start: LocalDate? = null)

val GermanMonthTitle: DateTimeFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.GERMAN)
private val WEEKDAYS = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

/**
 * German, Monday-first month grid shared by the Home Mission calendar and the Mission Creation
 * planner (PWA `mission-calendar.js` markup). It only renders: the owning screen derives the
 * cells from the one calendar-event owner and decides what a tap means.
 *
 * v23 motion and selection (PWA `.mg-planner`):
 * - A month change slides the grid in the direction of travel (next: from the right) with a short
 *   fade; reduced motion keeps the fade only. Interrupting (tapping again) simply retargets.
 * - The new Mission's range is one continuous soft band behind the numbers, from the preparation
 *   start (a ringed white number) to the deadline (a filled purple number); week ends round it.
 * - Today stays identifiable (purple number on a tint), existing Mission dates keep their tones.
 * - Selection changes animate the number's fill and ring; the band fades in.
 */
@Composable
fun MonthCalendar(
    month: YearMonth,
    days: List<CalendarDay>,
    today: LocalDate,
    focused: LocalDate?,
    onDay: (LocalDate) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    previousEnabled: Boolean = true,
    selection: CalendarSelection = CalendarSelection(),
    subtitle: String? = null,
    /** Day number disc: 30 dp on Home, 34 dp in the Creation planner (PWA `.mg-planner .hc-num`). */
    numberSize: Dp = 30.dp,
) {
    val motion = LocalMotion.current
    Column(modifier.fillMaxWidth().testTag("month_calendar")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AnimatedContent(
                    month,
                    transitionSpec = { fadeIn(tween(motion.month, easing = Easings.Standard)) togetherWith fadeOut(tween(motion.fast)) },
                    label = "calendarTitle",
                ) { m ->
                    Text(
                        GermanMonthTitle.format(m).replaceFirstChar { it.titlecase(Locale.GERMAN) },
                        style = MaterialTheme.typography.titleMedium, color = FocusPalette.Graphite,
                        modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
                    )
                }
                subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = FocusPalette.GraphiteSoft, maxLines = 2) }
            }
            NavButton(FocusIcons.ChevronLeft, "Vorheriger Monat", previousEnabled, onPrevious, "calendar_prev")
            Spacer(Modifier.width(4.dp))
            NavButton(FocusIcons.ChevronRight, "Nächster Monat", true, onNext, "calendar_next")
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
            WEEKDAYS.forEach {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp), color = FocusPalette.GraphiteSoft, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(4.dp))
        AnimatedContent(
            targetState = MonthGrid(month, days),
            contentKey = { it.month },
            transitionSpec = {
                val forward = targetState.month > initialState.month
                if (!motion.travel) {
                    fadeIn(tween(motion.month)) togetherWith fadeOut(tween(motion.fast))
                } else {
                    (slideInHorizontally(tween(motion.month, easing = Easings.Standard)) { w -> (if (forward) w else -w) / 5 } + fadeIn(tween(motion.month))) togetherWith
                        (slideOutHorizontally(tween(motion.month, easing = Easings.Exit)) { w -> (if (forward) -w else w) / 5 } + fadeOut(tween(motion.fast)))
                } using SizeTransform(clip = true) { _, _ -> tween(motion.month, easing = Easings.Standard) }
            },
            label = "calendarMonth",
        ) { grid ->
            Column(Modifier.fillMaxWidth()) {
                grid.days.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day -> DayCell(day, today, focused, selection, onDay, numberSize, Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** The grid content of one month (the cells change with data; the month keys the transition). */
@Immutable private data class MonthGrid(val month: YearMonth, val days: List<CalendarDay>)

@Composable
private fun NavButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit, tag: String) {
    val interaction = remember { MutableInteractionSource() }
    val press = rememberPressScale(interaction, enabled = enabled)
    Box(
        Modifier.size(TouchTarget.min).pressScale(press).clip(Radii.control).background(FocusPalette.SurfaceMuted.copy(alpha = if (enabled) 1f else 0.4f))
            .clickable(interaction, LocalIndication.current, enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label }.testTag(tag),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (enabled) FocusPalette.Graphite else FocusPalette.GraphiteSoft.copy(alpha = 0.5f), modifier = Modifier.size(20.dp)) }
}

/** Where a day sits in the new Mission's preparation range (PWA `is-range-start/in-range/range-end`). */
internal enum class RangePart { NONE, START, INSIDE, END }

internal fun rangePart(date: LocalDate, selection: CalendarSelection): RangePart {
    val start = selection.start ?: return RangePart.NONE
    val end = selection.deadline ?: return RangePart.NONE
    if (!start.isBefore(end)) return RangePart.NONE
    return when {
        date == start -> RangePart.START
        date == end -> RangePart.END
        date.isAfter(start) && date.isBefore(end) -> RangePart.INSIDE
        else -> RangePart.NONE
    }
}

@Composable
private fun DayCell(day: CalendarDay, today: LocalDate, focused: LocalDate?, selection: CalendarSelection, onDay: (LocalDate) -> Unit, numberSize: Dp, modifier: Modifier) {
    if (!day.inMonth) {
        Box(modifier.heightIn(min = 46.dp).clearAndSetSemantics { }, contentAlignment = Alignment.TopCenter) {
            Text("${day.date.dayOfMonth}", style = MaterialTheme.typography.bodySmall, color = FocusPalette.GraphiteSoft.copy(alpha = 0.35f), modifier = Modifier.padding(top = 9.dp))
        }
        return
    }
    val motion = LocalMotion.current
    val isToday = day.date == today
    val isNewDeadline = selection.deadline == day.date
    val isNewStart = selection.start != null && selection.start == day.date && selection.start != selection.deadline
    val part = rangePart(day.date, selection)
    val isFocused = focused == day.date
    val past = day.date.isBefore(today)
    val blocked = !day.enabled && day.marks.isEmpty()
    // Selection feedback animates (a soft spring for the endpoints, a fade for the band).
    val deadlineP by animateFloatAsState(if (isNewDeadline) 1f else 0f, tween(motion.normal, easing = Easings.SoftSpring), label = "dayDeadline")
    val startP by animateFloatAsState(if (isNewStart) 1f else 0f, tween(motion.normal, easing = Easings.SoftSpring), label = "dayStart")
    val bandP by animateFloatAsState(if (part != RangePart.NONE) 1f else 0f, tween(motion.normal, easing = Easings.Standard), label = "dayBand")
    val baseColor = when {
        blocked -> BlockedInk
        isToday -> FocusPalette.Purple
        isNewStart -> FocusPalette.PurpleInk
        past -> FocusPalette.GraphiteSoft
        else -> FocusPalette.Graphite
    }
    val numberColor = lerp(baseColor, Color.White, deadlineP)
    val states = listOfNotNull(
        if (isToday) "Heute" else null,
        if (isNewStart) "Vorbereitungsstart" else null,
        if (part == RangePart.INSIDE) "Im Vorbereitungszeitraum" else null,
    )
    val firstOfWeek = day.date.dayOfWeek == DayOfWeek.MONDAY
    val lastOfWeek = day.date.dayOfWeek == DayOfWeek.SUNDAY
    val tone = day.deadlineColor
    Column(
        modifier
            .heightIn(min = 46.dp)
            .clickable(
                interactionSource = null,
                indication = ripple(bounded = false, radius = numberSize / 2 + 4.dp),
                enabled = day.enabled, role = Role.Button,
            ) { onDay(day.date) }
            .semantics {
                contentDescription = day.label
                selected = isNewDeadline || isNewStart || isFocused
                if (states.isNotEmpty()) stateDescription = states.joinToString(", ")
            }
            .testTag("calendar_day_${day.date}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(2.dp))
        Box(
            Modifier.fillMaxWidth().height(numberSize).drawBehind {
                if (bandP <= 0f || part == RangePart.NONE) return@drawBehind
                val mid = size.width / 2f
                val left = if (part == RangePart.START) mid else 0f
                val right = if (part == RangePart.END) mid else size.width
                val r = CornerRadius(size.height / 2f)
                val roundLeft = firstOfWeek && part != RangePart.START
                val roundRight = lastOfWeek && part != RangePart.END
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left, 0f, right, size.height,
                            topLeftCornerRadius = if (roundLeft) r else CornerRadius.Zero, bottomLeftCornerRadius = if (roundLeft) r else CornerRadius.Zero,
                            topRightCornerRadius = if (roundRight) r else CornerRadius.Zero, bottomRightCornerRadius = if (roundRight) r else CornerRadius.Zero,
                        ),
                    )
                }
                drawPath(path, RangeBand.copy(alpha = bandP))
            },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(numberSize).drawBehind {
                    val c = center
                    val rad = size.minDimension / 2f
                    // Plain day backgrounds first: today's tint (white inside the range), then rings.
                    if (isToday) drawCircle(if (part != RangePart.NONE) Color.White else FocusPalette.PurpleTint, rad, c)
                    if (startP > 0f) {
                        drawCircle(Color.White.copy(alpha = startP), rad, c)
                        drawCircle(FocusPalette.Purple.copy(alpha = startP), rad - 1.dp.toPx(), c, style = Stroke(2.dp.toPx()))
                    }
                    if (tone != null && deadlineP < 1f) drawCircle(tone.copy(alpha = 1f - deadlineP), rad - 0.75.dp.toPx(), c, style = Stroke(1.5.dp.toPx()))
                    if (isFocused && !isNewDeadline) drawCircle(FocusPalette.Ink, rad - 1.dp.toPx(), c, style = Stroke(2.dp.toPx()))
                    if (deadlineP > 0f) {
                        // PWA `0 4px 10px rgba(109,40,217,.28)`: a soft purple pool beneath the filled day.
                        drawCircle(
                            Brush.radialGradient(listOf(FocusPalette.Purple.copy(alpha = 0.28f * deadlineP), Color.Transparent), center = c + Offset(0f, 4.dp.toPx()), radius = rad * 1.45f),
                            rad * 1.45f, c + Offset(0f, 4.dp.toPx()),
                        )
                        val s = 0.82f + 0.18f * deadlineP
                        drawCircle(FocusPalette.Purple.copy(alpha = deadlineP), rad * s, c)
                        if (tone != null) {
                            // The new deadline lands on an existing Mission deadline: white gap, tone ring.
                            drawCircle(Color.White.copy(alpha = deadlineP), rad + 2.dp.toPx(), c, style = Stroke(2.dp.toPx()))
                            drawCircle(tone.copy(alpha = deadlineP), rad + 4.dp.toPx(), c, style = Stroke(2.dp.toPx()))
                        }
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${day.date.dayOfMonth}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (numberSize >= 34.dp) 15.sp else MaterialTheme.typography.bodySmall.fontSize,
                        fontWeight = when {
                            isToday || isNewDeadline || isNewStart -> FontWeight.Black
                            blocked -> FontWeight.Medium
                            else -> FontWeight.SemiBold
                        },
                    ),
                    color = numberColor,
                )
            }
        }
        Row(Modifier.height(8.dp).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            day.marks.distinct().take(3).forEach { mark ->
                val shape = if (mark.kind == CalendarMarkKind.DEADLINE) RoundedCornerShape(1.dp) else CircleShape
                Box(
                    Modifier.size(if (mark.kind == CalendarMarkKind.FOCUS) 4.dp else 5.dp).clip(shape)
                        .then(if (mark.kind == CalendarMarkKind.START) Modifier.border(BorderStroke(1.dp, mark.color), shape) else Modifier.background(mark.color)),
                )
            }
            if (day.marks.distinct().size > 3) Text("+${day.marks.distinct().size - 3}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.sp), color = FocusPalette.GraphiteSoft)
        }
    }
}

/** PWA planner band `#F1EAFB` and blocked numbers `#C9C2B8`. */
private val RangeBand = Color(0xFFF1EAFB)
private val BlockedInk = Color(0xFFC9C2B8)

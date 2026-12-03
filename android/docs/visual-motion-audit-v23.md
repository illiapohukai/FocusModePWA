# Visual depth & motion audit v23 (Android ↔ PWA)

Scope: visual quality, depth, motion, hierarchy and the Focus transition of the native Android app
(`android/`). The PWA in the repository root is the reference and was **not** changed. Product
logic, data, sync, Rules, Room schema, Mission generation/adaptation and Session ownership were not
changed either.

Evidence: PWA source (`styles/missions.css`, `styles/navigation.css`, `styles/motion.css`,
`src/core/motion-controller.js`, `src/features/missions/mission-renderer.js`,
`mission-calendar.js`), the three reference images supplied with the task (A: PWA Mission Plan
current step, B: Android v22 plan, C: Android v22 Creation calendar), and deterministic Robolectric
screenshots (`v23_*`). **No physical device and no emulator were used**; anything that depends on a
real GPU, real fonts or frame pacing is listed in
[device-visual-validation-v23.md](device-visual-validation-v23.md).

Classifications: **Matched** · **Native equivalent** · **Visual drift** · **Motion drift** ·
**Missing depth** · **Missing transition** · **Intentional difference** · **Deferred** ·
**Requires device validation**. "Before" is the v22 state. "After" is this change.

## 1. Bottom navigation and Plus (priority 1)

| | |
|---|---|
| PWA | `.fm-nav-plus-btn` sits in its own slot (`nav-plus-slot`) and rises above the floating capsule; press `:active` compresses it; the plus sheet opens through `MotionController.openPlusSheet` and closes through `closePlusSheet`. |
| Before | The 56 dp Plus circle was offset upwards inside the capsule, so the capsule's clipped background cut the top of the circle and its shadow (visible clipping at 320 dp and 160 % font). |
| After | Layered geometry: `bottom_nav_frame` (whole component) → `bottom_nav` (capsule, padded down by `NavGeometry.plusRaise` = 16 dp) → `nav_plus` (56 dp circle in a 68 dp glow box aligned top-center of the frame). The circle lies entirely inside the composable that draws it, so nothing can clip it. Press scale (0.985, transform only), a purple glow pool, `stateDescription` "Startmenü geöffnet/geschlossen". The sheet uses the shared `FocusSheet` with staggered `Reveal` rows; a choice navigates at once and the sheet slides away afterwards (navigation never waits). There is only one sheet (`showStartSheet` toggles a single instance). After closing, focus returns to Plus for keyboard and TalkBack users only (`shouldRestoreFocus`). |
| Tests | `MotionV23ComposeTest.plusIsRaisedAboveTheCapsuleAndNeverClipped`, `plusStaysWholeAt320dpAndLargeFont` (bounds assertions plus screenshots `v23_nav_plus_360`, `v23_nav_plus_320_font160`), `NavigationMotionV23Test`. |
| Status | **Matched** (geometry). Shadow softness on real GPUs: **Requires device validation**. |

## 2. Mission Plan current step (priority 2)

| | |
|---|---|
| PWA (image A) | Warm card `#FFFDF9` fading into the Mission tint, 26 px radius, Mission border and glow; 52 px gradient number tile; green "Aktueller Schritt" pill (`#E7F5EC` / `#15803D`, `#16A34A` dot); dark duration pill; kicker; heavy title; task text; "Du brauchst" tool chips (`.mp-tool` `#F3EEE4`); "Warum dieser Schritt?" disclosure (`mp-step-why`, rotating chevron); full-width gradient start button (`.mission-active-start`, 18 px radius). |
| Before (image B) | A flat aubergine card with the same information but no hierarchy against the other steps; plain primary button. |
| After | `CurrentStepCard` ports the card: vertical gradient `#FFFDF9` → `tone.tint`, 26 dp radius, 1.5 dp border blended towards the Mission accent, `depthShadow(PRIMARY)` in the Mission base color, `ambientGlow(PRIMARY)`. Status pill (green with dot; Mission tint for "Ergebnis offen"), duration pill with clock icon, 52 dp gradient tile (46 dp below 300 dp width), kicker ("SCHRITT n VON m" / "LÄUFT GERADE" / "ERGEBNIS OFFEN"), 22 sp black title, 15 sp task text, "Du brauchst" chips, `StepWhy` disclosure (≥ 48 dp row, `stateDescription` geöffnet/geschlossen, animated expand), `MissionButton` with the PWA 18 dp radius: "Schritt n starten", "Sitzung öffnen" or "Ergebnis bewerten". Header semantics are merged so TalkBack reads one coherent summary. |
| Tests | `MissionVisualV23Test`: hierarchy, why disclosure, start arms the launch, 320 dp / 160 %, tablet; screenshots `v23_plan_current_step`, `v23_plan_start_action`, `v23_plan_why_open`, `v23_plan_320_font160`, `v23_plan_tablet`. |
| Status | **Matched** (structure, colors, radii). The colored shadow on API < 28 falls back to a neutral shadow: **Native equivalent**. |

## 3. Future and completed steps (priority 3)

| | |
|---|---|
| PWA | `#aiPlanSteps .mission-depth-near` (opacity .72, blur 1.2 px, saturate .88, scale .978), `.mission-depth-far` (opacity .45, blur 2.3 px, saturate .76, scale .952), `mission-depth-before/after` (±5 px), settling with `cubic-bezier(.16,1,.3,1)`. |
| Before | Every step had the same weight; no depth. |
| After | `StepRecede.style(distance, completed, opened, quality, reduced)`: the next step at 0.78 alpha / 0.978 scale, then 0.58 / 0.962 and 0.46 / 0.952; −4 dp offset; true blur only for the three nearest future steps and only on HIGH (1.1/1.8/2.3 dp) and BALANCED (0.6/1.0/1.3 dp). LOW and reduced motion keep alpha and scale without blur; reduced motion also removes the offset. Completed steps stay readable (0.9/0.8 alpha, never blurred) with an "Erledigt" pill. A tapped future step becomes sharp and expands (`animateContentSize`), stated as "noch offen, aufgeklappt/zugeklappt". Blur is a draw effect: semantics always read the full step. Changes animate with the `Settle` easing. |
| Tests | `DepthMotionV23Test` (5 policy tests), `MissionVisualV23Test` (toggle, LOW + reduced screenshot `v23_plan_low_reduced`). |
| Status | **Native equivalent** (no `saturate()` filter on Android; alpha carries the desaturation). Blur appearance: **Requires device validation**. |

## 4. Creation calendar open/close (priority 4)

| | |
|---|---|
| PWA | `.mg-planner` enters with `mgPlannerIn` (opacity 0 → 1, translateY −6 px → 0, `--motion-normal` 350 ms, `--ease-enter`). |
| Before (image C) | The planner, start-mode block and rhythm options appeared and vanished abruptly. |
| After | A shared `Disclosure` (expandVertically + delayed fade; fade only with reduced motion) for the planner, the start-mode block and the rhythm options, with a rotating `DisclosureChevron`. Month changes slide by ±w/5 with a fade (`AnimatedContent`, `SizeTransform(clip = true)`, fade only with reduced motion); the month title cross-fades. Navigation buttons are 48 dp with press scale. The selection lives in the ViewModel, so closing and reopening the planner keeps it. |
| Tests | `MotionV23ComposeTest.calendarMonthChangeShowsTheNewMonth`. |
| Status | **Matched** / **Native equivalent** (height expansion instead of a 6 px drop). |

## 5. Calendar selected range (priority 5)

| | |
|---|---|
| PWA | Band `#F1EAFB` with the number height; `is-range-start` band from 50 %, `is-range-end` band to 50 %; start number white with a 2 px `#6D28D9` inset ring and `#4C1D95` ink; deadline filled `#6D28D9` with a shadow; today purple on `#F1EAFB` (white inside the range); blocked days `#C9C2B8`. |
| Before (image C) | Rough rectangles: endpoints and inside looked alike, today and existing Mission deadlines competed with the selection. |
| After | `rangePart(date, selection)` → START / INSIDE / END / NONE. One continuous band (rounded only at week edges, so it reads as a single range), a ring for the preparation start, a filled deadline with a shadow pool, a white gap and the Mission tone ring, existing Mission deadlines as a tone ring, the inspected day as a graphite ring, today in purple on the band tint (white inside the range). Endpoint changes animate with `SoftSpring`. TalkBack: "Heute", "Vorbereitungsstart", "Im Vorbereitungszeitraum", plus `selected` for both endpoints. The legend is a `FlowRow` (wraps at 160 %). |
| Tests | `DepthMotionV23Test.calendarRangeHasDistinctEndpointsAndAContinuousInside`, `MotionV23ComposeTest.calendarRangeSpeaksEveryStateAndShowsOneContinuousBand` (screenshot `v23_calendar_range`). |
| Status | **Matched**. |

## 6. Generation operator (priority 6)

| | |
|---|---|
| PWA | The pixel operator sprite at native pixel multiples on a lit stage. |
| Before | The sprite was scaled to an arbitrary width (soft or uneven pixels at some sizes) and floated without a floor. |
| After | `OperatorScale.widthPx` picks the largest whole multiple of the 266 px frame that fits 156–224 dp, 62 % of the width and 42 % of the window height (falling back to 1× when nothing fits), and draws with `FilterQuality.None`, so pixels stay sharp. The stage adds a floor light and an aubergine contact shadow (Canvas, no blur). Only the existing original sprites are used. |
| Tests | `MissionVisualV23Test.operatorScale*` (266, 532, fallback, height 716). |
| Status | **Matched**. Perceived sharpness on real screen densities: **Requires device validation**. |

## 7. Quick Focus / Mission Focus → Cosmic Core (priority 7)

| | |
|---|---|
| PWA | `animateQuickFocusLaunch` (Quick only, fresh Session < 2.5 s): setup fades 40–360 ms, the dial face shrinks, the Focus environment washes in 210–750, the sphere grows and travels from the dial, dust is pulled in, a halo and ring settle, a digits replica glides into place and lights up (220–540) before it hands off to the real readout at 960 ms, and meta rows reveal from 980 ms. 1260 ms total, 300 ms reduced. A Mission start uses the plain `animateFocusEnter`. |
| Before | A generic route fade into Focus; the Core appeared at full size. |
| After | One `FocusLaunchCoordinator` (app scope, one clock) drives a ported timeline (`LaunchTimeline`, 1260 ms / 300 ms reduced). Start arms it with the source geometry (`LaunchAnchor` from the dial or the current-step tile) and **then** starts the Session at once: Session creation never waits for the animation. The route enters with no transition of its own while the source screen fades out behind the wash. Focus attaches only for a fresh RUNNING Session (`elapsed < 2500 ms`) of the matching type; otherwise (Recovery, frozen, ended, type mismatch) it declines to the short fade. The live `CosmicCore` grows and travels from the source; dust, halo and ring are drawn in one `drawBehind`; **the live timer itself** glides from the dial digits (no replica and no hand-off, so there is never a second timer on screen); meta rows reveal in order from 900 ms (40 ms stagger). All values are read in draw/layer lambdas (no recomposition per frame). A soft radial mask hides the scaled Core's rectangular bounds until shortly before the launch settles (found in the `v23_launch_quick_0480` frame). An error during start disarms at once. |
| Mission | Android extends the PWA: the same timeline from the step tile, without the digit glide (the timer fades in at 620–960 ms). |
| Tests | `DepthMotionV23Test` (6 timeline tests), `MotionV23ComposeTest` (arm once, attach, settle; decline, disarm), `QuickFocusLaunchV23Test`, `FocusLaunchV23Test` (frames `v23_launch_quick_0240/0480/0760/1040`, settled, `v23_launch_mission_0600`; non-fresh and type mismatch decline). |
| Status | Quick: **Matched** (timeline). Mission: **Intentional difference** (an extension the task asked for). Frame pacing on real hardware: **Requires device validation**. The Home Mission card's direct "Starten" is not armed and uses the short fallback: **Deferred**. |

## 8. Home depth (priority 8)

| | |
|---|---|
| PWA | The Mission hero is the one lit surface; supporting cards carry a light shadow only. |
| Before | Several cards had comparable glow and shadow, so nothing led. |
| After | `FocusCard` takes a `DepthLevel` (SUPPORTING by default, INTERACTIVE when clickable). Only `MissionHero` in the single-Mission mode passes `glow = true` (PRIMARY ambient light). Multi-Mission carousels and the remaining cards stay unlit. |
| Status | **Matched**. |

## 9. Shared motion (priority 9)

| Moment | PWA | Android v23 | Status |
|---|---|---|---|
| Route push/pop | `MotionController` screen transitions | unchanged `routeEnter`/`routeExit` (one owner per route change; the launch replaces the Focus enter instead of running beside it) | Matched |
| Focus → Result | screen fade | fade + scale-in 0.97 → 1 (`Settle`); exit fade + scale 1.02; reduced = fade | Native equivalent |
| Sheets | plus sheet rise, aubergine scrim | `FocusSheet` for the Plus sheet, Quick Focus protection and the Focus end sheet (aubergine scrim, staggered rows, `hide()` before dismissal) | Matched |
| Dialogs | system | Material dialogs unchanged | Intentional difference |
| Briefing reveal | staggered section entrance | `Reveal(0..5)` for header, hero (now lit), route, unclear, steps and source | Matched |
| Press | `:active scale(.985)` | `rememberPressScale` / `pressScale` (transform only, `instant` duration) | Matched |
| Reduced motion | `@media (prefers-reduced-motion: reduce)` | `MotionTokens.Reduced`: `travel = false`, no stagger, 80–120 ms fades, launch 300 ms | Matched |

## 10. Secondary polish

| Item | Status |
|---|---|
| Completed steps (readable, "Erledigt", never blurred) | Matched |
| Briefing reveal | Matched |
| Result transition | Native equivalent |
| Month animation | Native equivalent |
| Plus press, sheet, focus return, no duplicate sheet | Matched |
| TalkBack states (plan, calendar, Plus) | Matched in semantics tests; real TalkBack: Requires device validation |
| 48 dp targets (why row, calendar nav, Plus) | Matched |
| 160 % font at 320 dp (plan, Plus) | Matched in Robolectric; real fonts: Requires device validation |
| Landscape and tablet plan | Tablet screenshot `v23_plan_tablet`; landscape: Requires device validation |

## Not changed and still open

- The PWA orbital Mission route stays vertical on Android (**Deferred**, unchanged from v20).
- Chart bars still reveal together without a per-bar stagger (**Motion drift**, unchanged).
- No side-by-side rendering of the PWA was repeated in v23; image A is the PWA reference.

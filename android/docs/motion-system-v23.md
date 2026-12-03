# Motion & depth system v23

One shared system in `core/designsystem` instead of per-screen values. The PWA counterparts are
`styles/motion.css` (`--motion-*`, `--ease-*`) and `src/core/motion-controller.js`.

## Rules

1. **Transform and opacity only.** Animations change `graphicsLayer` scale, translation and alpha,
   or values read inside draw lambdas. Layout animation is limited to disclosures
   (`expandVertically`, `animateContentSize`), where height must change.
2. **Business logic never depends on animation.** Session creation, navigation, persistence,
   deletion, export and import never wait for an animation to finish. An animation can always be
   interrupted or skipped without changing state.
3. **One owner per route change.** `routeEnter`/`routeExit` in `FocusApp.kt` own route transitions.
   When the Focus launch is active, the Focus route enters with `EnterTransition.None` and the
   launch owns the motion; the transitions never run side by side.
4. **Every animation defines** its start, end, interruption behavior, reduced-motion behavior and
   disposal (the table below).
5. **Reduced motion** (system "Remove animations" or the app setting) selects
   `MotionTokens.Reduced`: no spatial travel (`travel = false`), no stagger, 80–120 ms fades, and a
   300 ms launch made only of fades.
6. **Quality tiers** (`VisualQuality` HIGH / BALANCED / LOW, from the same device policy as the
   Cosmic Core) change only the cost of decorative effects (blur), never information or hierarchy.

## Tokens (`theme/Tokens.kt`)

| Token | Standard | Reduced | Use |
|---|---|---|---|
| `instant` | 90 ms | 1 ms | press feedback |
| `fast` | 160 ms | 80 ms | small state changes, source exit fade |
| `normal` | 350 ms | 110 ms | routes, sheets, Result |
| `emphasized` | 390 ms | 120 ms | Result enter |
| `focusEnter` | 720 ms | 120 ms | Focus enter without launch |
| `expand` | 320 ms | 110 ms | disclosures (planner, why, step cards) |
| `stagger` | 45 ms | 0 | staggered rows (`Reveal`) |
| `reveal` | 300 ms | 110 ms | section entrance |
| `month` | 280 ms | 110 ms | calendar month change |
| `launch` | 1260 ms | 300 ms | Focus launch |

Easings: `Standard` (.22,1,.36,1), `Exit` (.4,0,.2,1), `SoftSpring` (.34,1.16,.64,1), `In`
(.55,0,.85,.35, PWA launch `easeIn`), `InOut` (.65,0,.35,1, PWA launch `easeInOut`), `Settle`
(.16,1,.3,1, PWA plan depth).

## Depth (`theme/Depth.kt`)

| Level | Elevation | Glow | Press | Used for |
|---|---|---|---|---|
| `ENVIRONMENT` | 0 | — | — | cream background |
| `SUPPORTING` | 6 dp | none | — | supporting cards, completed steps |
| `INTERACTIVE` | 10 dp | 0.10 | 0.985 | tappable cards, controls |
| `PRIMARY` | 16 dp | 0.30 | 0.985 | Mission hero (one Mission), current step, Plus |
| `MODAL` | 24 dp | 0.22 | — | sheets, dialogs |

Shadows are aubergine-tinted (`depthShadow`). Colored ambient and spot colors apply from API 28;
older devices fall back to a neutral shadow. `ambientGlow` is a radial pool drawn behind the
surface (no blur, every API level). `StepRecede` is the receding policy for the Mission route
(see the audit, §3).

## Components

| Component | Start → end | Interruption | Reduced motion | Disposal |
|---|---|---|---|---|
| `rememberPressScale` / `pressScale` | 1 → level press scale | follows the pressed state | `instant` (1 ms) | state of the composable |
| `Reveal(index)` | alpha 0 → 1, 12 dp rise, delayed `index × stagger` | plays once (saved across recreation); the content is in the semantics tree from the start | 110 ms fade, no rise, no delay | with the composable |
| `FocusSheet` | Material sheet rise, aubergine `SheetScrim` | swipe or scrim dismisses; choices call `hide()` and dismiss on completion | shortened by the platform setting | sheet state |
| `Disclosure` (Creation) | expandVertically + delayed fade | reverses from its current value | fade only | with the composable |
| `StepWhy` / receding step cards | expand/shrink, alpha/scale/offset with `Settle` | `animate*AsState` retargets | no offset, no blur | with the composable |
| `MonthCalendar` month | slide ±w/5 + fade, `SizeTransform(clip = true)` | `AnimatedContent` keyed by month retargets | fade only | with the composable |
| Calendar endpoints | `SoftSpring` progress 0 → 1 for start and deadline | retargets | short tween | with the composable |
| Result route | fade + scale 0.97 → 1 | navigation pop cancels it | fade only | NavHost |

## The Focus launch (`cosmic/FocusLaunch.kt`)

**Owner:** `FocusLaunchCoordinator`, created once in `FocusApp` (app scope) and provided through
`LocalFocusLaunch`. It has one `Animatable` clock; every layer reads `frame()` inside a
`graphicsLayer` or draw lambda, so the launch causes no recomposition per frame.

**Timeline** (`LaunchTimeline`, a pure function of time): setup fade 40–360 ms, dial face shrink
60–480, wash 210–750, sphere alpha 160–420, sphere growth and travel 160–1000 (keys
.05/.22/.42/.7/.97, reaching 1 by 1120), dust while t < 560 (12–26 motes by energy), halo 300–1120,
ring 260–1120 (rotating −30° → 200°), digit travel 0–560 and light 220–540 (Quick only), Mission
timer fade 620–960, meta rows from 900 ms + 40 ms each for 240 ms. Reduced: setup 0–170, wash 40–260,
timer 60–260, meta 120–300, nothing else.

While the Core is scaled down, a soft radial mask (`coreMaskOpen`, a `DstIn` gradient in the
Core's own offscreen layer) keeps its rectangular bounds from reading as a box over the
half-washed screen. It opens from 880 to 1180 ms, so the settled frames equal normal rendering;
the offscreen layer exists only during that part of the launch and never with reduced motion or a
declined launch.

**Lifecycle:**

| Step | Who | What |
|---|---|---|
| arm | Quick Focus start / current-step start | records the source geometry (`LaunchAnchor`), then the screen calls its normal start. Ignored while a launch is already active (one launch per tap). |
| start | ViewModel (unchanged) | the Session is created at once; the launch never delays it. |
| route | `FocusApp` | Focus enters with no transition; the source fades out after the wash. |
| attach | `FocusScreen` | only for a RUNNING Session that is fresh (`elapsed < 2500 ms`, as in the PWA) and of the launch's type. |
| decline | `FocusScreen` | Recovery, frozen, ended or type mismatch: the clock restarts as the 300 ms fade (no growth, travel or matter). |
| disarm | start error / Mission message | clears the launch at once; the source screen stays fully visible. |
| settle | coordinator | at the end the clock stops and `frame()` returns `LaunchFrame.Settled` (all layers identity). The `finally` block clears state only for its own job, so a newer launch is never cleared by an older one. |

**What it never does:** create a second timer (the live `BasicText` timer moves; there is no
replica), create a second Session owner, block input or persistence, or run beside a route
transition for the same navigation.

## Device notes

- `Modifier.blur` needs API 31 (RenderEffect); older devices draw no blur, so alpha and scale carry
  the hierarchy, as on LOW.
- Frame pacing of the launch, blur cost and shadow softness were not measured on hardware. See
  [device-visual-validation-v23.md](device-visual-validation-v23.md).

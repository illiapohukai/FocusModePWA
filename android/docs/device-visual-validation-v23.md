# Device visual validation v23 (pending)

**Status: not performed.** v23 was verified only on the JVM: pure unit tests and Robolectric
Compose tests with native graphics (`@GraphicsMode(NATIVE)`), which render through the host's Skia
and not through a device GPU, real OEM fonts or a real display pipeline. No physical device and no
emulator were used, and **no frame-rate measurement was taken**. Nothing in v23 claims a
measured performance improvement.

Run this checklist on at least one low-end device (API 26–30, ≤ 3 GB RAM), one mid-range device
(API 31+) and one tablet or foldable. Record the results here (device, Android version, date,
pass/fail, notes) and attach screen recordings for the motion items.

## How to measure

- Frame pacing: `adb shell dumpsys gfxinfo app.focusmodeplus.debug reset`, run the scenario, then
  `adb shell dumpsys gfxinfo app.focusmodeplus.debug framestats`; or Android Studio's System Trace
  / Perfetto (look for janky frames during the 1.26 s launch).
- GPU overdraw: Developer options → Debug GPU overdraw (Mission Plan with blurred steps).
- Reduced motion: Developer options → Remove animations, and the app's own motion setting.
- TalkBack: Settings → Accessibility → TalkBack; font: Display size and text → 160 %/200 %.

## Checklist

| # | Area | Scenario | Expected | Result |
|---|---|---|---|---|
| 1 | Plus | Open Home at 320 dp width (or the smallest display size) and 160 % font | The Plus circle and its glow are whole, raised above the capsule, never cut | pending |
| 2 | Plus | Tap Plus repeatedly and quickly; open the sheet with TalkBack | One sheet only; "Startmenü geöffnet/geschlossen"; focus returns to Plus after closing (TalkBack, keyboard) | pending |
| 3 | Plan | Open a Mission Plan with 5+ steps | Current-step card matches image A (warm card, Mission border and glow, green pill, gradient tile, tools, why, gradient button); future steps recede | pending |
| 4 | Plan blur | Same on API 31+ HIGH, BALANCED and a LOW device; API 26–30 | Blur visible but subtle on HIGH, smaller on BALANCED, none on LOW and below API 31; hierarchy identical without blur | pending |
| 5 | Plan blur cost | Scroll the plan quickly with gfxinfo running | No sustained jank from the three blurred cards | pending |
| 6 | Plan TalkBack | Swipe through the plan | Current step read as one summary; future steps read in full ("noch offen, zugeklappt") despite the blur | pending |
| 7 | Calendar | Mission Creation → open and close "Frist & Vorbereitung" | Smooth expansion and fade; the selection is still there after closing and reopening | pending |
| 8 | Calendar range | Choose a deadline and a preparation start across a week boundary | One continuous band, distinct start ring and filled deadline, today and existing deadlines distinguishable | pending |
| 9 | Calendar month | Change months quickly in both directions | Slide and fade without flicker; reduced motion fades only | pending |
| 10 | Operator | Generate a plan on mdpi/xhdpi/xxhdpi/xxxhdpi screens | The pixel operator stays sharp (no soft or uneven pixels) and stands on its floor light | pending |
| 11 | Quick launch | Quick Focus → Starten (30 min) | The dial shrinks, the Core grows and travels to its place, dust and ring settle, the digits glide into the live timer, details reveal last; ≈ 1.26 s | pending |
| 12 | Quick launch timing | Same, with gfxinfo | Session timer starts counting immediately; no long frames at the start of the launch | pending |
| 13 | Mission launch | Mission Plan → Schritt starten | Same environment wash and Core growth from the step tile; the timer fades in | pending |
| 14 | Launch fallback | Start, kill the process within 2 s, reopen (Recovery) | No launch; a short fade only | pending |
| 15 | Launch errors | Provoke a start the app rejects (Quick Focus error, or a Mission start answered with a message) | No launch artifacts; the source screen stays fully visible with the message | pending |
| 16 | Reduced motion | Repeat 7, 9, 11, 13 with Remove animations | Fades only, ≤ 300 ms, no travel, no blur | pending |
| 17 | Result | End a Session | The Result screen settles in (fade + slight scale) | pending |
| 18 | Home depth | Home with one Mission and with two Missions | Only the single-Mission hero glows; supporting cards are quiet | pending |
| 19 | Shadows | Compare API 26–27 and API 28+ | Aubergine-tinted shadows on 28+; neutral fallback on older devices still separates surfaces | pending |
| 20 | Landscape / tablet | Rotate the plan, Creation and Focus; open them on a tablet | No clipped content; the plan stays readable at the maximum width | pending |
| 21 | Dark Focus | Launch, then leave and return during the first second | The launch never replays; the settled Focus screen is shown | pending |

## Robolectric evidence already available

Screenshots from CI (`android-reports` artifact, `**/build/screenshots/v23_*.png`): Plus at
360 dp and 320 dp / 160 %, calendar range, plan current step, start action, why open, LOW +
reduced, 320 dp / 160 %, tablet, the Quick launch at 240/480/760/1040 ms and settled, and the Mission
launch at 600 ms. They show layout, colors and hierarchy as rendered by Robolectric, not device
rendering.

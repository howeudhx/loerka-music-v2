# Conventions

## Guards (added after a mistake repeated)
- Before finishing, stop the servers and background commands you started; long-lived work goes in a job or the preview.
- Report a test, build or fix as passing only after running it in the same task; quote the command and its result, and write "Not verified:" otherwise.

## Canvas frames and stills
- Read a video frame with `PixelCopy` into a `CanvasFrameBuffers` slot, never
  `TextureView.getBitmap()` on the main thread: that calls `PixelCopy.request`
  on a waitable handler and stalls a frame. Hand a slot back with `release()`
  when done; the ring (`BufferSlots`, three slots) keeps a picture a caller is
  still drawing from being painted over.
- A frame-rate or size ceiling on an ExoPlayer source filters renditions out
  instead of scaling one down, so a source whose only rendition is above the
  ceiling needs the ceiling dropped at READY (see `newCanvasDecoder`), or the
  sleeve goes blank.
- `.mlai/DECISIONS.md` is at its 8 KB cap: put the next decision in a new file
  or trim an entry that no longer holds, not one on top of the limit.

## Motion
- A spring, not a tween, for anything the player moves. `Motion.PLAYER_MS`
  (507) is a *perceptual* duration, not a settle time, and `Motion.springAt`
  is the only way to build the spec — it derives the stiffness from the
  duration, so the written number and the physics cannot drift apart. A
  transition that has to work in pixels (a slide) asks for
  `Motion.stiffnessFor()` instead of copying the constant.
- A row that trails is drawn from one number: the same lag moves it, dims it
  and blurs it. Never give the fade or the blur a tween of its own — the lag
  is the movement, and a second animation would have to be kept in step.
- Blur is one `BlurEffect` per row and only while the row moves; the falloff
  blur and the motion blur never stack on the same row, and both are off with
  reduced motion, with `reduceDynamicBlur`, and where
  `renderEffectBlurSupported` is false.
- A list that reacts to a hand scroll reads its own scroll state inside the
  layer (`LazyListState.edgeFade`, `since`/`arrival` clocks), never in
  composition: scrolling must redraw, not recompose.
- A browse list softens by the speed of the frame that moved it, not by a
  switched-on constant: `Modifier.scrollMotionBlur` (`components/ScrollBlur.kt`)
  is sharp under 420 px/s, carries all 3 dp from 3 200 px/s, and the frame where
  `isScrollInProgress` turns false is the frame that writes the zero, so nothing
  is left animating. It goes on the browse lists only — not the player, not the
  settings sheet — and is off with the heat mode, Low Performance, reduced
  motion, `reduceDynamicBlur` and `renderEffectBlurSupported` false.

## Thermal and battery
- The efficiency mode engages itself at the thresholds (49 °C or the platform's
  SEVERE, 15 % battery) — `ThermalPolicy.engagesAutomatically` is the rule,
  `mayRestore` the way back (44 °C and above 15 %). The notice explains a
  change the app has already made, and its buttons are the opt-outs:
  เพิกเฉย releases the mode for this episode, ไม่แจ้งเตือนอีกในวันนี้ for the
  rest of the day (stored as a date). Nothing about the mode is persisted, so
  a force-stop returns the app to normal.
- The player's backdrop is a still flat colour (`MeshGradientBackground`'s
  `still`), the same path `DetailLevel.Reduced` takes. The player is the one
  surface that may not spend a full-screen redraw per frame on an effect.
- Accepting the notice borrows the Low Performance mode for the episode:
  `savingLevel` draws at `DetailLevel.Minimal` and the glass goes off everywhere
  while it lasts, and the settings switch reads on for the duration with turning
  it off there as the opt-out. The episode never writes the switch, the animated
  covers or the blur settings — `setLowPerformance` would overwrite them silently.

## Desktop mode (Samsung DeX)
- `DesktopMode` (`ui/perf/DesktopMode.kt`) treats a desk UI mode or a
  non-default display as a desktop session. The session holds Liquid Glass off
  and overlays `DevicePerformanceNoticeHost` once; it never writes the saved
  switch, and the Settings row reads off with `liquid_glass_desktop` while
  disconnected, then restores the user's choice. Any new string key must go
  into all 20 `values*/strings.xml` files (LocaleStringsTest).
- With the screen off, the lyrics ticker stops (`PlaybackService` screen
  receiver) and the crossfade ticker backs off to `IDLE_FAR_SCREEN_OFF_STEP_MS`
  (5 s) far from an arm point; SCREEN_ON restarts both.

## Typography
- A text column in a fixed-height bar (the `GlassNavBar` accessory title and
  artist lines) sets `lineHeightStyle` with `trim = LineHeightStyle.Trim.Both`
  and pins the column height to the sum of the line heights. `Trim.None` keeps
  the fallback font's natural metrics, so a Thai title stretches its line box
  past the pinned `lineHeight` and grows the bar and the circles sharing its
  `IntrinsicSize.Max` row. `SourcesTest` pins the accessory constants and trim.

## The hidden environment page (`Kawnew ui`)
- `UiLabHost` in `ui/screens/ThermalNotice.kt` lis
- Make the final message self-contained: what changed, how it was checked and what is open; do not point to earlier messages.

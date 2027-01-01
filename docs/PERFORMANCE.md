# Visual performance verification

Use the same signed APK, device, refresh rate, brightness, battery saver, temperature range and content for each comparison. Change one preference at a time. Repeat each case at least three times after warm-up; separate steady scrolling from cold startup and GPU shader compilation.

## Device scenarios

1. Scroll a long list, fling and stop; repeat with a grid, pager and regular scroll view. Verify scrolling settles smoothly without idle callbacks.
2. Open and dismiss feature settings, including predictive back. Check the edge gradient at zero and nonzero insets, dimming behind menus and restoration after a cancelled gesture. Repeat with reduced motion.
3. On the Island, compare backdrop blur alone, exact progressive blur and feathered pulse. Keep radius fixed; check compact/expanded, camera clearance, notification pulses, rotation, tapping and gestures.
4. Compare glow enabled/disabled, music paused/playing, particles at full and reduced quality. Verify colors, masks and controls.
5. Apply each preset, manually adjust an option, restart, and verify persisted settings. Verify existing master switches and backdrop radius are unchanged.
6. Start a short upward pull on the quick panel, reverse it, then repeat above the threshold. Cancel and commit system Back. Check the scrim, surface, content and final window removal. Repeat during entrance and a list resize, with Android animations disabled and with a reply open. Scroll a long list to the end in one gesture and verify that closing requires a new gesture.
7. Re-grab the compact Island, a bubble, an expanded element and a notification during return motion. Switch rows during dismissal. Check that the new gesture keeps control and the original action fires at most once. Repeat in the isolated preview, at minimum and maximum animation speeds, and on a high refresh rate display.
8. Check repeated Back gestures in single and split layouts, including a direction reversal near the dock threshold. Compare glow and particle cadence with lightweight effects enabled on displays whose refresh rate is not a multiple of 30 Hz.
9. Select Unfold for expansion and Reveal for collapse. Check that width leads height on opening. Interrupt an automatic close by dragging, then expand the same item again during another close. Confirm the item remains usable and a subsequent close completes once.
10. Let a layered item finish opening while its pulse continues. Compare traces with blur and particles on and off, including a static playback attachment with no beat or moving lights. After collapse, keep the player in the compact Island and check for background drawing.

11. Alternate two transfers and update one faster than four times per second. Repost it as a silent install, then as a normal alert. Check that the spinner disappears, the second transfer stays usable and stale buttons cannot fire.
12. Compare a running countdown with its clock notification across 1:00, 0:01 and overtime. Pause every timer and check for idle wakeups. Rotate during a large Creator image load, replace its page and check for stale images and retained bitmaps.

13. During a Playground slider drag, verify that opening the review is the first operation to validate the entire draft. Apply a bubble setting, leave the session and check the corresponding live source. Repeat with an independent Tasker edit.
14. With status bar width detection enabled, check that screen off and suppression suspend accessibility tree reads. Repeated layout changes should leave one polling job. Confirm that disabling Starlink unregisters Wi-Fi observation and changing networks discards the previous response.

## Quick panel reference frames

These Compose captures use synthetic notifications on an API 34 Robolectric window. During an upward swipe, the panel and its contents should shrink together. Reversing the gesture before release should restore the first frame. The figures show geometry and opacity only.

| Open | Short pull | Longer pull |
| --- | --- | --- |
| ![Open panel](images/quick-panel-open.png) | ![Panel follows the finger](images/quick-panel-pull.png) | ![Content fades inside the closing panel](images/quick-panel-collapse.png) |

## Motion styles

IslandMotion observes one application-scoped snapshot of the main style, phase overrides and speed. A phase reads its preference once. Changes from automation reach both settings and runtime without reopening the app. A notification hold uses a fixed 120 ms delay and 420 ms recognition window. Navigation requests its line preview on successful collapse completion and rechecks the current route and display rules. Test Quick with Glide collapse, cancellation and route replacement.

The Smooth family includes Classic (the established default), Spring (bounded elastic rebound), Quick (short zoom pop), Glide (a gentle content slide) and Minimal (size and opacity). Unfold, Bloom, Fusion and Reveal are separate geometry/content presentations. Switching families preserves the most recently selected Smooth variant. Expansion, collapse, appearance and disappearance may independently override the main style; inherited phases continue to follow it. All are independent of the existing speed setting; shared animation deadlines, spring characteristics and gesture settle durations follow the same profile. Finger tracking, gesture thresholds and non-animation timeouts do not change. Check each style with the quick panel, bubble splitting, provider content, previews and reduced system animation scales.

## Island animation hot path

The opening style is resolved before measurement. A drag interrupts the close request without committing it, and renewed focus cancels the previous transition even if the item key stays the same. Media geometry, camera clearance and pulse intensity have separate draw dependencies. The background layer is released once the compact surface covers it. Static playback glows and styles with zero stretch skip their decoration clocks.

The media surface and its attachment share one frame clock and playback sample per Island. An isolated preview has no live playback source. Check this by opening the preview during playback and then pausing and resuming playback.

The renderer test uses a controlled Compose clock and a synthetic layered item. In `IslandRenderWorkTest`, moving a separated bubble 144 times requested 144 bridge frames before the scheduling change and zero afterwards. The updated loop also skipped all presence callbacks until edge contact. Moving a connected bubble away still animates the tear, while moving an unrelated bubble leaves a settled connection idle. These tests do not measure display FPS.

Initial opening observes the measured growth even before its first sample and shares one effective opacity limit across the geometry and entrance fade. It uses a bounded size transition; ordinary later content changes remain spring-driven. The surface outline reads its animated values in its modifier rather than the root model. The expanded content uses the layer's measured size for collapse fit. Geometry is transformed directly without temporary corner lists, and the liquid bridge clock wakes only for actual pairs and invalidates on strength changes. These changes do not establish frame-rate improvement until the device scenarios below are measured.

## Measurements

Use `adb shell dumpsys gfxinfo pl.nes0x.nesland reset`, run the scenario, then save `adb shell dumpsys gfxinfo pl.nes0x.nesland framestats`. Record total frames, janky frames and frame duration percentiles when available. Window metrics are not a full measure of the accessibility overlay or compositor; use Android System Trace / Perfetto with FrameTimeline, graphics, view and scheduling tracks to compare Island and underlying-app frames separately.

Run `python3 scripts/visual_frame_report.py BEFORE.txt AFTER.txt` on captured gfxinfo reports. Do not compare unlike refresh rates or platform jank definitions. The script reports available system counters without inventing missing metrics. CI unit tests and emulator smoke tests are functional checks, not physical-device performance benchmarks.

A change passes the performance gate only after measured improvement or no regression in repeated comparable traces, with unchanged touch, notification, navigation and SDK behavior. In Settings, the 10-second frame timing diagnostic is an optional app-window-only sample (median, p95, known deadline misses and missing callbacks). It removes its listener on timeout, early stop or window detachment. Adaptive visual quality is opt-in on API 29+; severe thermal status temporarily selects lightweight rendering, restoring saved preferences at light/normal status. Test with Android's thermal-service status override on a development device or emulator and reset the override afterwards. Automatic frame-jank-driven switching and dedicated Macrobenchmark instrumentation remain follow-up work after baseline traces exist.

For lightweight progressive blur, compare strength 0%, 85%, and 100% and reach 6, 18, and 32 dp in the local preview. Confirm the preview and real layered card soften visibly, the silhouette and camera clearance return to normal at rest, and switching to exact blur hides the light controls. On device, compare the light pulse with blur off and exact blur; no pixel-identical equivalence is expected.

For the December 26 upstream adaptation, also compare idle and expanded memory with same notification fixtures, bounded icon cache usage, rich-picture decoding, provider reconnect and split-bubble motion on center/corner cameras. Upstream reported a memory reduction; Nesland has not measured it on a physical device. Resting-window shrink and new GPU motion blur were deferred until dedicated window/gesture and frame timing verification.

### Clock and timer digits

Clock-formatted counters share finite, synchronized per-digit transitions in compact, line, bubble and expanded views. Stable numeral columns prevent changing digit widths from resizing the Island every tick. Separators do not animate, the duration is bounded before the next normal tick, and the selected motion style still governs the easing and travel distance.

Use the next displayed second as the wake deadline. Countdowns round up and elapsed time rounds down. Pausing captures the remaining milliseconds at the tap. During a Playground session, run a call and a timer with different start offsets, pause the timer between seconds, then end the call. Check that the paused counter no longer wakes the renderer and resumes on its original fractional boundary. Check an unrelated static icon for unexpected entrance animation or width changes.

For overlay recovery, detach the input layer while the drawing layer stays attached, then unlock and rotate. Repeat with a rejected root reattachment and with compatibility mode paused. Only still-registered, eligible layers should return. Compare frame times on the same device before drawing conclusions about smoothness.

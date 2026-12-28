# Visual performance verification

Use the same signed APK, device, refresh rate, brightness, battery saver, temperature range and content for each comparison. Change one preference at a time. Repeat each case at least three times after warm-up; separate steady scrolling from cold startup and GPU shader compilation.

## Device scenarios

1. Scroll a long list, fling and stop; repeat with a grid, pager and regular scroll view. Verify scrolling settles smoothly without idle callbacks.
2. Open and dismiss feature settings, including predictive back. Check the edge gradient at zero and nonzero insets, dimming behind menus and restoration after a cancelled gesture. Repeat with reduced motion.
3. On the Island, compare backdrop blur alone, exact progressive blur and feathered pulse. Keep radius fixed; check compact/expanded, camera clearance, notification pulses, rotation, tapping and gestures.
4. Compare glow enabled/disabled, music paused/playing, particles at full and reduced quality. Verify colors, masks and controls.
5. Apply each preset, manually adjust an option, restart, and verify persisted settings. Verify existing master switches and backdrop radius are unchanged.

## Measurements

Use `adb shell dumpsys gfxinfo pl.nes0x.nesland reset`, run the scenario, then save `adb shell dumpsys gfxinfo pl.nes0x.nesland framestats`. Record total frames, janky frames and frame duration percentiles when available. Window metrics are not a full measure of the accessibility overlay or compositor; use Android System Trace / Perfetto with FrameTimeline, graphics, view and scheduling tracks to compare Island and underlying-app frames separately.

Run `python3 scripts/visual_frame_report.py BEFORE.txt AFTER.txt` on captured gfxinfo reports. Do not compare unlike refresh rates or platform jank definitions. The script reports available system counters without inventing missing metrics. CI unit tests and emulator smoke tests are functional checks, not physical-device performance benchmarks.

A change passes the performance gate only after measured improvement or no regression in repeated comparable traces, with unchanged touch, notification, navigation and SDK behavior. In Settings, the 10-second frame timing diagnostic is an optional app-window-only sample (median, p95, known deadline misses and missing callbacks). It removes its listener on timeout, early stop or window detachment. Adaptive visual quality is opt-in on API 29+; severe thermal status temporarily selects lightweight rendering, restoring saved preferences at light/normal status. Test with Android's thermal-service status override on a development device or emulator and reset the override afterwards. Automatic frame-jank-driven switching and dedicated Macrobenchmark instrumentation remain follow-up work after baseline traces exist.

For lightweight progressive blur, compare strength 0%, 85%, and 100% and reach 6, 18, and 32 dp in the local preview. Confirm the preview and real layered card soften visibly, the silhouette and camera clearance return to normal at rest, and switching to exact blur hides the light controls. On device, compare the light pulse with blur off and exact blur; no pixel-identical equivalence is expected.

For the December 26 upstream adaptation, also compare idle and expanded memory with same notification fixtures, bounded icon cache usage, rich-picture decoding, provider reconnect and split-bubble motion on center/corner cameras. Upstream reported a memory reduction; Nesland has not measured it on a physical device. Resting-window shrink and new GPU motion blur were deferred until dedicated window/gesture and frame timing verification.

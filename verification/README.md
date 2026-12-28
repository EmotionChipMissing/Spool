# Verification without a printer

Run `moi test .` in the main project first. This checks model transitions, compatibility, geometry, generators and the printer framing functions. The test runner works without a display.

## Rendering and packet verification

1. In a separate scratch directory copy the project’s `app`, `vendor`, `shaders` and `assets` directories, `moi.json`, `.moi-version`, `icon.ico` and `icon.png`.
2. Use [this entry point](main.moi) as `main.moi` in that directory. Build that copy on each host with the isolated GPU tree prepared according to the project README. Use the Windows and Linux target names in the project README.
3. Launch the scratch executable from its own directory. On Linux without a real display, use a D-Bus session and Xvfb with access to hardware graphics. Confirm the adapter name in the startup log. Check stderr for `PASS Spool renderer` and no earlier errors. Close the window once it finishes.

The program creates test images under the separate SpoolNextTests data root. It does not mount a Bluetooth service or invoke any discovery, connection, write or feed operation. The same renderer, layers and packet generator as the app are used. Each of the 145 built-in templates must produce ink and a framed packet. Each of the 22 codes is decoded from its generated symbol bitmap. Scanning the final physical labels is a separate check.

The harness exercises all nine printer profiles, 44 fonts, 144 schematic symbols, 13 E12 batch jobs, an embedded PNG round trip, four text layouts, image masks and tone controls, the border styles, arrows, dimensions, tables, inverted text and ink strokes. It checks for errors and nonempty output. It does not assert pixel identity or judge legibility.

## 2.0.3 artwork and Windows upgrade

The GPU renderer now also checks every symbol, ornament and the Nidec crop over black. Any white pixel from a rectangular stamp background fails the test. The original Nidec packet remains the reference. To rebuild the thumbnails and launcher icons, use the same isolated GPU project with [gallery.moi](gallery.moi) as its entry point. On Windows run [install-art.ps1](install-art.ps1) after the host reports 145 tiles. On another host, pass the path to the SpoolGalleryAA data directory as `-Source`. The script installs three sizes of transparent ink previews, the multi-resolution Windows ICO and the density-specific PNGs. The launcher and the in-app logo use the same [vector drawing](../assets/icons/spool-mark.svg).

The renderer check verifies ink, paper and partial coverage across 435 thumbnails and five logo heights. Review the wide gallery, English search and Farsi search screenshots at native resolution. Click the magnifying glass in both directions. The caret and the full pill outline should appear together. The sidebar selection should glide and settle. With reduced motion enabled it should switch immediately.

Run `./verification/windows-launch.ps1` from a Visual Studio Developer PowerShell with the Windows SDK installed. It compiles the startup logic with Shell folder queries redirected to temporary folders. It checks a filename collision, rollback after a failed launch, exact shortcut targets, arguments, working directories, custom icons and a legacy relaunch.

## Desktop interaction checks

Run the app with a fresh preview store. Open a template, move a layer, release it and close the app without saving. Relaunch and verify the same position. Export via **Tools → Export .spool**, then import through **Saved → Project files** in a second profile. Compare the entire exported design with the recovered document, including the layer vector. Try a four-row table and undo back to three rows. Switch to Persian from Printer and inspect both a narrow and a wide window. Check **Workshop → Resistors** with the defaults and verify 13 labels in the preview. Do not select Connect or Print in these checks.

The screenshots in this folder are from the Linux x64 build in an isolated Ubuntu 24.04 Xvfb session. They use sample data.

## Reference packet

The render check writes `nidec.bin` under SpoolNextTests. Its SHA-256 must equal the digest of [the original M220 reference packet](../tests/fixtures/reference.bin). The check also repeats the job with each paper finish, requiring every byte to remain the same. Keep that reference immutable when making renderer changes. The test packet is never sent.

## Pixel checks

Run `python verification/device.py` from the project directory to assemble the isolated `studio.spool.proof` project, then `./.local/PixelProof/tool/android.ps1`. Install that SDK output only on a test device. Run it in the foreground. The tour reuses the app, the screenshot fixtures and the renderer suite, with disposable synthetic state. It logs `PASS Spool renderer`, `PASS actions en`, `PASS actions fa` and `TOUR PASS 123 states per language`. A successful frame is not a visual approval. Check keyboard, touch, scroll, animation and system UI separately on the normal preview.

## Windows read-only service probe

Use [host.moi](host.moi) instead of the renderer entry point in a scratch copy. In the SpoolNextTests data directory, put the official 1.14.1 signed Windows archive as `upgrade.zip`, its update manifest as `upgrade.json` and an oversized test PNG as `sample.bin`. The probe lists queues without printing, checks network cost, tests downsampling, verifies the publisher signature and rejects a different expected digest. It does not invoke installation.

## Wireless transport exercises

Run `python verification/transport.py` from the project root and build the generated `.local/Transport` project using Moi. Run its desktop executable and check for `PASS transport`. The generator substitutes recording service calls and fixed synthetic pixels in a scratch copy. The BLE scan, service discovery, notification subscription, flow control, GB03 framing, partial writes, history, disconnect and TCP timeout paths exercise Spool's state machine. A failed transfer must never repeat itself automatically. No radio or printer is required.

For the TCP socket test, use [stream.moi](stream.moi) as the scratch entry point and retain the current manifest and host package. Start [loopback.py](loopback.py) on the same host, wait for `READY`, then launch the scratch app. The test sink must receive an empty connection and one containing exactly 32,768 asterisks on loopback TCP port 9100. Require both the app and the sink to report a pass. If port 9100 is busy, stop this check. On Android test with a corresponding receiver on the device itself. ADB reverse can report a completed write even if the host sink receives zero bytes.

## Scroll tracking

Use [scroll.moi](scroll.moi) as the scratch entry point from the rendering check above. Use normal motion settings and look for `PASS scroll`. On each page it checks one wheel step in each direction and 80 drag updates over a 320-unit path. It logs the intervals between paint callbacks after eight warm-up frames. This tests the real Moi page tree and input handler. It does not measure OS event queues or the panel.

### Pixel 3 XL input queue check

Use an isolated copy with a separate app ID and empty store. Use the same Android build script for both comparisons. For a baseline remove just the two SDL_ENV metadata lines from the **scratch copy** of the variant overlay. Keep Vulkan and all app code identical. In the scratch copy only, log the scroll position at the end of painting by adding this just after the `set! live` expression in the ripple painter of `app/screen.moi`.

```scheme
(let [n (find (fn [x] (member (view/node-key x) '(body "gallery0"))) (view/nodes tree))]
  (when n (moi/log-line (format "TRACE ~a ~a" (view/scroll-position n) height))))
```

1. On a 1440 × 2960 Pixel with display scale 3.5, check the test app has focus and wait for the page to become stationary. For Home and Templates use `adb shell input swipe 700 2240 700 1230 1000`. For Printer use y = 2330 to 1510. On each page go up, down, up with at least two seconds between gestures. Recheck the target before each input.
2. Collect monotonic logcat timestamps filtered to the test process and the TRACE lines. Use the test app's BLAST SurfaceView from `adb shell dumpsys SurfaceFlinger --list` with `dumpsys SurfaceFlinger --latency`. Snapshot before the gesture and about 280 ms after release. Keep only new rows with valid presentation times. Match consecutive paint records and frame rows starting at touch down. Check for dropped or shifted rows. On this device the first column fell within 18 ms after its matching paint during the analysis interval.
3. Use the first down paint as the time origin. For a one-second linear swipe a position change of d logical units represents 1000 × d × display scale / signed swipe distance in physical pixels, in milliseconds. Subtract this reference time from each elapsed paint time and each elapsed presentation time (second column, converted from ns). Take medians between 200 and 910 ms of elapsed paint time. Count identical adjacent positions separately within each gesture. Exclude release and inertia.
4. Compare both builds with the same density, speed and page content. This estimates relative lag with injected events. The down paint is a proxy for the start and the result excludes physical touch sampling. Recheck taps, a long drag, direction changes and page navigation in the uninstrumented package. Keep diagnostic logging out of builds for users.

## GPU screenshot suite

Run `python tool/gpu_screenshots.py PATH_TO_PREPARED_SDK` once on the isolated GPU SDK. It changes only the test runner and its screenshot capture target. Use `moi test . --screenshots` on a machine with a working GPU. These reference images are Windows Direct3D 12 captures. For Linux copy the tests to a separate disposable project with the same version of Spool and use `--update-baselines` there once, inspect the output, then run again without that flag. Different font and graphics backends can produce different edge pixels. A repeat pass verifies consistency within the renderer. It cannot establish cross-platform visual equivalence.

## Desktop search motion

Use [search.moi](search.moi) as the scratch entry point in a hardware GPU build on Windows or Linux. It drives 23 successive query changes on Templates and Home in English, then Templates in Farsi, including backspacing, zero results and clearing the field. The model and grid are the ordinary Spool implementation. Each change is five simulated frames apart. Watch for `PASS desktop search`.

The query time covers filtering, layout, drawing and command submission for the first frame of a change. The motion time covers subsequent frames. Intervals measure time between paint callbacks. They include host scheduling and can vary with display refresh rate, compositing and system load. None of these numbers measures input-to-photon latency or the time until every thumbnail has appeared. Compare repeated runs on the same backend with the same workload.

The UI suite checks moving card hit targets, reversing an unfinished search, English and Farsi positions, reduced motion, and virtualized results after scrolling. For a manual check, type `nidec` into Home, backspace while the card moves and clear the query. Repeat in Templates after scrolling. Inspect the first and last cards in each row, and try clicking a result before it settles.

## Standalone desktop layer trial

Run `python verification/layers/prepare.py` from the repository root, then enter `.local/LayerDemo`. It uses the same desktop editor canvas and gesture handlers as the application and runs with the separate ID `studio.spool.layertrial`. Run `moi fmt .`, `moi fmt . --check`, `moi lint . --check`, `moi check .`, and `moi test .`. Run `moi test . --screenshots --update-baselines` inside the scratch copy only, review the trial screenshot, then run `moi test . --screenshots`. Use the hardware-only desktop SDK and build commands in the main README. This trial has no library, draft, update or print operations.

Start with Circle selected and drag across the text. Proposed is the behavior now used by the desktop app. The ring moves and the lettering stays in place. Reset, choose Current to simulate the old behavior and repeat. The lettering moves. Switch back to Proposed and try a click, a four-pixel drag, dragging outside the selection, Alt-click, locked layers, resizing, Undo and Redo. Reset keeps the chosen mode. All edits are temporary.

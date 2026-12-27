# Moi feedback from Spool

Local maintainer notes for Moi 2.12.0. No reports submitted.

## Desktop workspace in 2.0.1

- Moi 2.12.0 on Windows and Linux starts a standard view at 360 × 640 in the desktop runs here. A resizable desktop editor needs an initial size suited to the usable monitor area. Launch a minimal view without a window override to reproduce. Spool queries the current display via `moi/display` and uses `moi/window` to resize and center the primary window at startup. A declarative desktop launch size and minimum client dimensions would avoid the first resize. No new native code was needed.
- The standalone Windows CLI test runner fails with a missing `moi_preferences` entry when a model test imports the Workshop UI and its view dependencies. Moving the layer and typography operations to the geometry module keeps model tests independent of the window runtime. A headless test backend or a diagnostic naming the host-only import would help. Renderer tests still run on both desktop hosts.

## Host capabilities checked before adding spool-host

On the Windows SDK host export the public API with `moi api export --project . --output sdk.json` and compare against `moi search --json`, plugin source and the pinned platform sources. The following operations had no provider among 1,149 API entries and the official registry. Recheck at each upgrade.

* Android launcher widgets. Install the stock preview and inspect the APK manifest with aapt. No receiver is generated, and the plugin manifest schema supports permissions and resources but no receiver or activity. Use a temporary app-specific manifest overlay and RemoteViews receiving only translated lines from Moi. A widget provider with a durable tap event and manifest fragment support would remove this exception.
* Android package handoff, Bluetooth pairing settings and metering. Try opening a settings intent with system/open-url! which accepts web URLs only. Bluetooth discovery returns unpaired entries but Classic transport accepts paired targets. The network plugin exposes sockets, no network cost. Expose system pairing, metering and PackageInstaller with package identity checks. Until then use the OS for these calls only.
* Windows queues. Searching the export for printer, spooler and WritePrinter returns no RAW transport. A connected Bluetooth service cannot list USB print queues. Expose an asynchronous queue picker and byte write with error reporting. The Windows adapter passes through the packets composed by Moi.
* Primary desktop shortcuts. Focus the canvas and press Ctrl+K. The primary view receives no chord. In platforms/shared/input/ui.c only built-in editing keys are routed and window/watch! concerns secondary windows. Use the plugin event hook for a fixed set of shortcuts outside text fields. A public key-chord binding would avoid this.
* Windows installer. No SDK operation for checking the existing RSA-signed release manifest, invoking an installer after exit or replacing a running executable. The existing update contract needs platform signature verification, archive extraction and restart. Expose a verified installation handoff. Keep release selection and downloads shared.

## Text raster consistency across platforms

Using the Windows and Ubuntu software renderers, export a 400 × 400 offscreen label with packaged DM Sans and runtime Vazirmatn at 32 units, then threshold at 160. The same label produced 2,675 black dots on Windows and 2,633 on Linux. 380 pixel positions differed. The diagnostic source and proofs are in the sibling SpoolLinux assessment. Host-specific metrics are documented. An opt-in deterministic text rasterizer would help with very small thermal print. Until then use legibility tests for glyphs and exact comparisons for command bytes.

## Printer transport

moi-bluetooth 0.3.0 provides paired Classic serial links across the three targets. Its connect API requires a paired device. Android 1.14.1 could also open an unpaired link on compatible hardware. See the plugin README under Classic operations and native/android/java/org/moi/bluetooth/Classic.java. Pair in system settings for now. Consider a capability query for supported connection modes. No radio behavior inferred from service initialization.

No RAW print queue API was found in the SDK capability matrix or the official registry. A queue API that lists printer status, accepts opaque bytes and exposes cancellation would allow Windows spooler support without custom bindings. This is separate from Bluetooth. Recheck the catalog before implementing any adapter.

## File transfers

In 2.12.0, docs/async.md and docs/documents.md describe whole-buffer transfers up to 64 MiB. An Android or Windows update and a full library backup can each consume tens of MiB. Request chunked transfers with progress, cancellation and staging. Check 2.13 when available. Do not implement an alternate downloader for the preview.

## Migrating an existing app

The preview has a new app ID. Stock Android correctly prevents reading the production app's private storage. Legacy Windows data uses WebView2 IndexedDB. A supported migration or export contract for legacy stores would help. For now, use a 1.14.1 library backup and restore copies with the shared version 1 importer. No outside process inspects a live database.

## Desktop shortcuts

On Windows and Linux I expected an application-level shortcut handler in the main view. The SDK's `docs/windows.md` lists key-down and key-up with modifiers for secondary windows. The keyboard section in `docs/ui.md` describes field shortcuts, navigation and synthetic test inputs. I could not find a primary-window chord registration API in the `moi/view` exports or the registry. A shortcut API with focus and IME handling would let Spool preserve Ctrl+K, Ctrl+P and Ctrl+S without intercepting text entry. The preview handles specific chords through the desktop plugin event hook and ignores text input sessions.

## Reproducible lint discrepancy

On Windows with Moi 2.12.0, use the following function in `verification/main.moi` with that file's existing imports. Run `moi lint verification/main.moi --check`. The diagnostic is “invalid syntax” at the outer definition. Both the Windows and Linux app compilers accepted this function, and both ran it in the renderer check.

```scheme
(defn exercise [a profile]
  (let* [d (change (mk '#(50 50 #f)) 4 (vector a))
      s (Studio-update initial {.profile profile .doc (validate-design d) .stock (design-stock d)})]
    (job-packet (queue-data s) 0 (correction s))))
```

In the current verification program I moved the validation into the preceding binding and assigned `.doc d`. Lint now passes. Please compare the linter's treatment of a function call in an update field with the compiler and point diagnostics at the rejected subexpression. The exact internal cause is unknown.

## References for rechecking

Use the [2.12.0 SDK](https://github.com/moi-meta/moi/tree/v2.12.0), [official registry](https://github.com/moi-meta/moi-registry), [Bluetooth package](https://github.com/moi-meta/moi-bluetooth/tree/v0.3.0) and [crypto package](https://github.com/moi-meta/moi-crypto/tree/v0.4.0). Run `moi help`, `moi docs` and `moi api list` with the project SDK. Record target and feature flags when probing a plugin. Check the exported API and implementation as well as examples.

## Compatibility helpers for project files

On all three targets I expected bytevector Base64 encode/decode and SHA-256 for file identities. Check the 2.12.0 public APIs, search `scheme/moi` and the registry for `base64` and `sha256`, then compare the hashing API of moi-crypto 0.4.0. I found BLAKE2b-256 there. Existing Spool font IDs require SHA-256 and embedded PNGs require standard padded Base64. The SDK's download verification code is a build tool. I found no equivalent runtime API in this search. The workaround is shared code in `app/codec.moi` with compatibility vectors in the test suite. A standard bytevector codec and a streaming SHA-256 API would simplify interoperable project formats.

## Large input photos

Reproduced on the Pixel 3 XL. Import a 1440 × 2960 PNG screenshot of the preview through Android Documents. The picker returns the file and imaging/decode returns no bitmap. The same flow succeeds with the 400 × 400 PNG. In the 0.2.0 plugin, src/moi-imaging.sls lines 12–31 reject even requesting a larger pixel budget. The 2.12 canvas documentation also limits textures to 2,097,152 pixels. The exported surface and registry have no scaled source decoder for arbitrary documents. The narrow host operation samples the oversized file into a temporary PNG that fits this budget via Android ImageDecoder, Windows Imaging or the Linux system pixbuf library. The source remains untouched. Standard imports, edits and print processing continue through Moi.

On all three targets moi-imaging 0.2.0 documents 16 MiB encoded and 2,097,152 decoded pixels as limits. Compare a 4000 × 3000 photo with a 1600 × 1200 photo of the same subject via `imaging/decode`. The first exceeds the documented budget even when destined for a 400-dot label. The first preview rejected over-budget inputs. The updated Pixel preview accepted the same screenshot with a scaled OS decode. Please consider decode-to-fit with EXIF orientation, an output pixel budget and an explicit failure reason. See the [package reference](https://github.com/moi-meta/moi-imaging/tree/v0.2.0).

## Text layout on a path

The 2.12.0 canvas and text interfaces expose whole-run text and grapheme boundaries. I could not find a public API for positioned shaped glyphs, cluster advances or text on an arc. Compare the upper arc of an English word with a connected Persian word in Tools → Typography. Rotating each grapheme independently breaks joining. The preview rotates clipped slices of one shaped run to keep letters joined. Windows and Android generated 400-dot curved samples with mixed text. An API for drawing a shaped text run along a path would help. This needs cross-host visual verification.

## Pixel preservation in offscreen image regions

The public Nidec design has six integer source rectangles from a 320 × 320 monochrome PNG. In the harness, render the 40 mm design at 8 dots per mm, cutoff 160, no rotation and no dithering. To reproduce the original behavior in `app/render.moi`, set the `exact-dots` binding to `#f` in a scratch copy. The normal layer painter then uses `canvas/image-region` with integer-sized source and destination, translated and clipped to the layer. Compare the generated 12,816-byte M220 packet with `tests/fixtures/reference.bin`.

On Windows with the Direct3D 12 host, every dot matched. On Ubuntu 24.04 with the software host, 51 of 102,400 pixel positions differed. The tests isolate a backend-dependent difference in this drawing path. They do not establish which sampling or clipping step causes it. The shared workaround decodes the original with moi-imaging and composites unchanged, unscaled source regions into an RGBA buffer. No stored printer packet is used to generate output. A guaranteed one-to-one bitmap blit or explicit nearest-neighbor sampling with pixel-aligned coordinates would be useful for thermal printing. The harness checks the entire reference packet and all eight paper finishes.

## Theme snapshots and focus on newly opened sheets

On Linux software rendering, calling view/draw-frame! inside canvas/render-to-bitmap for the old theme raises "Exception in shadow: window backdrop unavailable during export" for a card using canvas/shadow. The very short transition now tolerates missing window shadows in a snapshot. A render-target capability query or a shadow implementation for offscreen surfaces would help.

On the primary Linux window, open a bottom sheet via a service key event and type immediately into its view/autofocus field. In the first test Ctrl+K opened the sheet but the field did not receive subsequent keystrokes, while Ctrl+F on a page worked. A remount after the entrance transition restored focus. Verified by typing "proj" and pressing Return. An explicit focus-by-key action would remove the timing dependency.

## Things that worked

The editor uses Moi canvas transforms, offscreen bitmaps, gesture and pinch handlers, motion, file snapshots, system document pickers and async workers. The plugins handle image processing, barcode generation and decoding, icons and Bluetooth transport. No need for a platform editor, device renderer or alternate Bluetooth stack. During testing a clipped proof was traced to Spool passing local coordinates to the documented global clip. Transform-aware clipping fixed it. This was an application bug.

## Raw TCP output for network printers

Moi 2.12.0, Android ARM64, Windows x64 and Linux x64. Brother's PT-P750W network flow (Raster Command Reference §5.6) expects the raster byte stream unchanged on a standard TCP/IP print port. The documented protocol does not specify a compatible HTTP request or an IPP document type.

Reproduction with the pinned CLI and the live SDK 2 registry

- Run `moi api search tcp --project .` (zero matches). A minimal project importing `moi/tcp` fails with "library (moi tcp) not found". The SDK guides and implementation offer HTTP and WebSocket framing, neither supplies a raw client stream.
- `moi search --registry https://moi-meta.github.io/moi-registry/registry-sdk2.json --json` includes moi-network 0.2.0. Its README, exported udp.sls interface and native/plugin.c create SOCK_DGRAM / IPPROTO_UDP sockets. No printing or TCP stream package was listed. Sending a datagram would use a different transport.

Workaround in spool-host for these three hosts only. One asynchronous `tcp9100` operation takes four IPv4 bytes then optional opaque data, opens the fixed port with a deadline, writes all bytes and closes. An empty payload checks reachability. Completion signifies a local write only. Moi validates private addresses, implements the protocol, display and pacing. Please add bounded asynchronous TCP connect, partial reads, write-all, close and cancellation to moi-network. Recheck before shipping or upgrading. Cat printer GATT discovery, subscriptions and writes already use moi-bluetooth 0.3.0 with its ble feature and need no bridge.

## Touch events can accumulate behind a steady frame rate

Moi 2.12.0, Android ARM64, SDL 3.4.22, Pixel 3 XL at 60 Hz. Expected a captured scroll to use the newest finger position. With the default input settings a linear one-second swipe fell progressively behind, even at nearly 60 presented frames per second. Reproduce with the [scroll probe](verification/README.md). Over nine swipes on three pages, the median position during paint trailed the reference trajectory by 113 ms. The same test with the two app-scoped hints below measured 13 ms. Switching between Vulkan and OpenGL ES alone made little difference to the presentation queue.

The pinned CLI and API export expose renderer selection and scrolling, with no switch for batching touch samples. No matching input configuration plugin appeared in the SDK 2 registry. In scheme/moi/view.sls the SDK already calls latest-drag! while tracking. In platforms/shared/input/ui.c the native helper only coalesces consecutive motion samples. Mouse copies of touches are ignored by the normal handler but can break those runs, as can poll sentinels. This mechanism is inferred from source and A/B testing.

Workaround in the Android build overlay only. Set SDL_ENV.SDL_TOUCH_MOUSE_EVENTS and SDL_ENV.SDL_POLL_SENTINEL to 0. Real finger and mouse events still go through Moi. Disabling mouse copies alone improved responsiveness but still produced occasional stale frames. No new native code. Please consider suppressing redundant touch-to-mouse synthesis in Moi, and coalescing relevant samples across ignored events without bypassing the poll guard globally. Preserve releases, cancels, additional fingers and path-sensitive gestures. Recheck with every SDL or Moi update, including continuous input, long drags and stylus input.

## One-time access to Android 1.x preferences

Moi 2.12.0, Android only. A production upgrade keeps the same sandbox. Standard Moi snapshots can read the designs and draft. Ordinary binary ports and storage/preferences-directory also handle the flat 1.x image and font files. Android SharedPreferences is a separate OS service and must be read through Android's own decoder, including any backup recovery.

The pinned CLI returns no results for sharedpreferences. The preferences API exposes storage/preferences-directory. An ARM64 compile check passed for storage and open-file-input-port, while importing moi/android-shared-preferences failed with library not found. The files and storage libraries and services guide provide file snapshots. The registry's moi-settings 0.4.0 README and Scheme source describe its own versioned store. There is no Android SharedPreferences import in that plugin. No private XML parsing is assumed.

Use a minimal Android startup adapter in the host to snapshot the two named preferences maps before Moi opens storage. Limit it to keys used by 1.x, do not export to external storage or modify the old values. Moi owns conversion, one-time initialization and asset lookup. A supported read-only import of named Android SharedPreferences into moi-settings would remove this adapter. Recheck at the next SDK upgrade.

The network-enabled 2.12 Android target supplies its own Application class. An overlay declaring a second class fails the manifest merge. Spool uses a non-exported startup provider to avoid replacing MoiStartup. An early read-only preferences hook in Moi would avoid the extra component. The headless test runner also lacks moi_preferences at module load. app/legacy.moi keeps conversion independent of storage so the tests run without an Android process.

## Windows 1.x WebView2 storage handoff

Moi 2.12.0, Windows x64. The old Windows library and fonts live in IndexedDB under the private https://spool.local WebView2 origin. A file picker cannot read that object store. The pinned CLI has no IndexedDB or WebView API results, and a minimal project importing moi/indexeddb fails with library not found. The core file services read ordinary files. The official SDK 2 registry has no IndexedDB adapter. The moi-settings 0.4.0 README and Scheme source handle the plugin's own snapshots. They cannot open WebView2 profiles.

Reuse the old Windows application's existing WebView2 session for a one-time read-only export on that origin. Keep data local. Use the existing Windows launcher for package verification, single-instance coordination and directory replacement. The portable conversion runs in a separate short-lived Moi program built from Spool 2 modules. A release-build probe confirmed top-level code can use files/open-root, receive a job identifier and exit without mounting a UI. No plugin or web runtime is added to Spool 2. Consider a documented recipe for migrating legacy WebView storage to Moi files with a headless entry point.

## Desktop branding and rendering, Moi 2.12.0, Spool 2.0.2

The CLI derives the executable name from the last component of the app ID. The original bundle omitted both `executable` and `windowsIcon`. Setting those documented keys is sufficient on Windows. The ICO is the original desktop Spool artwork. This was an app packaging oversight.

For Linux, build a release with those same keys, run the extracted binary on X11 and check WM_CLASS and _NET_WM_ICON. The class is Spool but the icon property is absent. A portable binary has no launcher file to fall back to. The project schema only documents androidIcon and windowsIcon. The pinned CLI returns zero results for `moi api search window-icon`, the window library has no icon setter and the Linux host has no SDL_SetWindowIcon call. The official registry search and verified sources for moi-icons 0.5.0 (canvas drawing) and moi-cursors 0.1.0 (pointer themes) provide no application window icon operation. Add a Linux PNG key in the CLI with automatic window icon and desktop entry generation. Until then, the existing Linux startup hook can set only the primary SDL window icon from the bundled PNG, with a matching optional per-user desktop entry for shells that use app IDs. No new service, UI or cross-platform API is needed.

On Windows D3D12 at 1392 × 900 open Templates and toggle night mode twice. With the full collection in a scroll view, ordinary texture churn and the old theme bitmap made frames take tens of milliseconds. Even with a lazy collection, large windows can exhaust the separate retained-image budget. This is a workload issue. Use fixed-height virtual rows, release reservations offscreen, sample smaller thumbnails on dense pages and bound the reveal snapshot. Software rendering needs filtered thumbnails as a shader fallback. A cache pressure counter per pool and an image minification filter independent of shaders would help.

## Request for a required GPU mode, Moi 2.12.0

All three platforms need to prevent a software UI at startup and after graphics device loss. The CLI accepts `--renderer gpu` and the manifest specifies `"renderer": "gpu"`. The canvas documentation, project schema and shared runtime explicitly permit falling back to the default renderer and then SDL software. The device loss handler explicitly chooses software. Reproduction on Ubuntu 24.04 with no Vulkan ICD gave “GPU unavailable” followed by “renderer software” even in a GPU build. The canvas backend and accelerated? queries only work after creation and the latter only checks the renderer name. A software Vulkan device can pass that check. The official registry and the CLI renderer API expose no pre-initialization policy or selected device type for an app or a plugin.

Please add a required hardware setting, a query for the selected device and driver, and an accelerated recovery path. Spool's build uses an isolated copy of the exact 2.12.0 runtime with a narrowly scoped startup and recovery policy. Use SDL GPU first, reject known CPU devices before drawing, allow hardware OpenGL on Linux when Vulkan is unavailable, retry hardware on loss and stop with an error on failure. WSL's GPU bridge can expose the physical Radeon through OpenGL even when its Vulkan loader only has software devices. Keep the original SDK intact. No separate renderer or native view is added. Re-evaluate the patch when the pinned SDK changes. Offscreen raster exports, printer simulation and bitmap generation remain independent of the window policy.

## GPU screenshots and Linux text caching

The 2.12.0 screenshot CLI hardcodes a dummy video driver and software renderer. A hardware-only build therefore refused to start in that runner. Forcing a real video driver by itself produced stale sizes or readback errors on hidden windows. The optional `tool/gpu_screenshots.py` prepares the isolated test host to render into a sized GPU texture, keeping production code separate. Please support a renderer option for screenshots and per-backend reference folders.

Under hardware OpenGL on Ubuntu via WSL, opening Home and then Templates and toggling themes twice produced a long delay on the first new text color per page. Keeping a fixed ink in a separate timing probe eliminated it. The implementation now primes at most three alternate label colors per frame, resetting its bounded lookup on navigation. This is measured driver-dependent behavior. No fault in the font library has been established.

## Portable Windows application upgrades and Shell links

Moi 2.12.0, Windows x64, Spool 2.0.3. I expected a launcher migration operation for a renamed executable and application shortcuts. Run `moi api search shell-link --project .` (zero matches) and `moi search --target windows --json`. Neither the Windows registry packages nor the documented files, system and metadata APIs provide a scoped Windows Shell link editor. Checked the pinned SDK source, installed module sources and CLI help. The executable name option changes new builds only.

Reproducer: create Desktop and Programs shortcuts pointing at a portable application's original executable, then change the build name. Existing updaters still install and run the former path. Moving the executable leaves old launchers pointing at a missing file. In an isolated Windows test, retargeting the two exact links preserved arguments and a custom icon. A hard link alone kept the old binary after a file swap.

Workaround in the existing Windows startup and update host only. Hand off to the canonical executable before opening a library, preserve the signed compatibility path for older 1.x launchers and repair matching current-user shortcuts. No additional application API. Suggest an opt-in launcher migration in the desktop packaging plugin with collision protection, rollback and a narrow OS shortcut operation. Taskbar pins belong to the user.

## Moi 2.12.0 · launcher density variants and gallery filtering

On Windows the CLI embeds every resolution from the configured ICO. Supplying only a 256 px layer in Spool made the shell rescale even for small icons. The desktop gallery also selected a half-size source by window area, and a nested field owned only part of the visible search border. These were application choices. The existing SVG, image reservation, shader, field-content and motion APIs cover the fixes. No new native interface was needed.

On Android, set `androidIcon` to a PNG and inspect the built APK. The CLI copies one unqualified mipmap. Spool's existing build overlay supplies the standard density buckets under the same resource name. A CLI option for density-specific PNGs or an adaptive launcher asset would simplify packaging. The Linux installer uses the same generated sizes in the hicolor icon theme. The hardware OpenGL path keeps prefiltered thumbnails because Moi's custom shader variant runs on SDL GPU. This follows the documented backend distinction.

## Moi 2.12.0 · shared elements in a virtual search grid

On Windows and Linux, filtering can move a result to another virtual row. A transition attached only to a row child loses its origin after reparenting. This is documented behavior. Using `view/shared` with the design identity and `view/slide` on each card preserves the visible origin, scroll offset and hit area, including rapid reversals. No native changes were needed.

A separate performance detail concerns `canvas/release-image!`. Filter a grid of retained PNGs, release the absent templates, then clear the field. The pinned implementation destroys the reserved texture on release. Loading a returning image can therefore repeat decoding and uploading, even within a few keystrokes. Spool keeps recently used textures until the reservation pool needs room. On Linux, preparing text for both themes while the new cards arrived also delayed frames. Spool postpones the extra glyphs during that work. Documenting texture lifetime on release and offering a way to return a texture to the ordinary cache would help similar galleries.

## Desktop layer trial • Moi 2.12.0

- On Windows and Linux the general `view/gestures` threshold is eight logical units. This is documented and works well for touch. In the label editor we want a mouse drag to start at four units. On a gesture-enabled spacer, press at (100,100), move to (106,100) and release. The standard gesture is a tap. The desktop trial observes the start point with `view/track-pointer`, `view/local-pointer` and the synchronous `view/pointer-theme!` callback, then previews and commits short drags itself. It still uses Moi's platform move cursor. A per-element drag distance or pointer-down event with a local origin would remove the dependency on cursor callbacks. No native changes.
- In the Windows CLI the lint pass reported `invalid syntax` on a function containing `(Studio-update initial {.doc (change (mk '#(50 50 #f)) 4 art) .page :editor .loaded #t .pick 0})`, although the compiler, tests and GPU build accepted it. Binding the document to a local first cleared the diagnostic. Suggest adding a linter regression for nested expressions in record updates and pointing to the offending form. Observed in the trial, with no change to the SDK.

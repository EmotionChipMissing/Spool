# Desktop milestones for Spool 2.0.2

Spool 1.14.1 is the visual reference. Keep 2.x data, project files and printer behavior. Every milestone includes both Windows and Linux.

| Milestone | Windows x64 | Linux x64 |
| --- | --- | --- |
| 1. Animation and scrolling | Measure Home and Templates at the same window size before and after the change. Check page transitions, search and scrolling. | Repeat in the Linux build. Identify the actual renderer in each run. |
| 2. Anti-aliasing | Check text, images, icons, rounded edges and label previews in both languages. Preserve the printer raster. | Inspect the same pages and verify the fallback when image shaders are unavailable. |
| 3. Theme wave | Test light to dark, dark to light and repeated taps on Home and Templates. Check the first frame and time between frames. | Repeat on Linux with a hardware GPU. Verify that startup stops when only software rendering is available. |
| 4. Executable name | Ship `Spool.exe`, check the process name and both old and new update paths. | Ship `./Spool` and check its actual process and window identity. |
| 5. Spool icon | Check the original artwork in the executable, Windows shell and live window. | Check the original artwork in the launcher and the live window. Check class and application name. |

## Verification on the release builds

| Milestone | Windows results | Linux results |
| --- | --- | --- |
| 1 | Tested the desktop workspace with a 1392 × 900 client. The wheel moved the list, the header stayed fixed and the desktop editor opened. Search has automated coverage. Synthetic typing in a background Windows window did not reliably focus the field. | Scrolled the 145-template collection, searched for Resistor and opened it in the editor on Ubuntu 24.04 under WSL. Checked the scrollbar gutter and Persian layout. |
| 2 | Supersampled UI text on low-density screens, enlarged editor text and filtered template and banner images. Checked English and Persian. | Checked English and Persian text and the filtered cards, including the dense gallery. Hardware OpenGL uses the smaller prefiltered previews. |
| 3 | Both directions passed. Typical frame interval on Templates fell from 34.6–43.3 ms to 6.9 ms. The first new-theme draw took 17–18 ms. | Both directions passed, including repeated toggles. Preparing the alternate text inks as each page loads cut the first Templates switch from 160–169 ms to 22 ms. Typical interval during the wave was 16.7 ms. |
| 4 | The direct ZIP contains a single `Spool.exe`. Verified the process name, signature and updater manifest. Ran the new staging code with each combination of legacy and current names, including rejection of an ambiguous two-executable archive. | Launched `Spool` from the tarball and from the installed desktop entry. Verified the process, window name and class. No `next` binary in the archive. |
| 5 | The 16 and 32 pixel icons extracted via the shell matched the original ICO. The live window inherited matching large and small class icons. Previously pinned shortcuts were not changed. | Validated the optional per-user desktop entry, checked its icon bytes against the original PNG and confirmed a 512 × 512 X11 window icon and WM_CLASS Spool. |

### Required hardware rendering

- The Moi manifest and builds request GPU. The isolated 2.12.0 build tree also enforces a hardware check before starting or recreating a window renderer. The original framework otherwise permits software even with the GPU setting. Spool does not select SDL software or accept a software override. A missing adapter stops startup with an error. SDL exposes adapter names, so identifying software inside a graphics API also depends on the driver reporting its identity accurately.
- Windows used the Radeon RX 580 through SDL GPU and Direct3D 12. The isolated Moi host recovery test recreated the GPU after simulated loss and cleared textures on reset. The full application smoke command had a hidden-window readback failure, so this is a host-level recovery result. Normal window capture and GPU screenshot tests passed.
- Linux used the same GPU through hardware OpenGL on WSL with Xvfb. Hardware Vulkan and a native Wayland session have not been tested. A negative test with no usable graphics adapter and a forced software override exited before an app frame or data file was created.
- Android was checked on a Pixel 3 XL with a separate temporary package. The startup log confirmed the Adreno 630, Vulkan, the GPU renderer and the first frame. Removed the test package afterward. The installed stable and preview packages were left intact.
- Timings use instrumented releases with fresh data and two theme changes on Home followed by two on Templates, 1.35 seconds apart. Frame intervals come from app draw timestamps after the outgoing snapshot. They are not display presentation rates or a guarantee for other hardware.
- Both platforms passed the 106 screenshot-suite tests against their own GPU captures, plus the 107 unit tests and simulated renderer checks. No physical print job was sent.

### Distribution

The 2.0.0 and 2.0.1 Windows updaters expect `next.exe`. New installations use `Spool-Windows-x64.zip` with `Spool.exe`. The separately signed update manifest covers `Spool-Windows-x64-signed.zip`, which contains the same signed binary as `next.exe`. The updater preserves the existing launch path for shortcuts. The 1.14.4 migration package uses the new name.

### Published package checks

- Re-downloaded all eight [2.0.2 release files](https://github.com/EmotionChipMissing/Spool/releases/tag/v2.0.2) and matched each to its local SHA-256 digest. The Android package retains the 2.0.1 signing identity.
- Ran the 107 tests from the public source ZIP. An additional check using the GitHub release feed selected 2.0.2 on Windows and Android and offered no repeat update. Both earlier Windows 2.x verifiers accepted the compatibility ZIP.
- Tested the [Windows 1.14.4 upgrade](https://github.com/EmotionChipMissing/Spool/releases/tag/v1.14.4-windows) with an isolated 1.14.1 updater. It downloaded the signed package, restarted and transferred both test records. Every installed runtime file matched the direct Windows download. A separate migration test covered all 145 templates.

## 2.0.3 launcher follow-up

Existing installations now launch `Spool.exe`. The update package still has the name expected by 2.0.0 and 2.0.1. On startup from `next.exe`, the application creates a matching `Spool.exe` without overwriting an unrelated file. It forwards the arguments and repairs user Desktop and Programs links that target that exact path. Custom titles and icons remain. The old signed entry stays hidden for earlier Windows migration launchers. Future updates refresh the matching hidden entry in the same rollback transaction. A taskbar pin may need to be recreated for its icon to refresh. See [verification](PARITY.md#203-verification).

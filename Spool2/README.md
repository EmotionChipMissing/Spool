# Spool 2.0.4

A label editor for Android, Windows and Linux with a single [Moi 2.12.0](https://github.com/moi-meta/moi/releases/tag/v2.12.0) application. Back up important projects before upgrading. The Android release upgrades 1.14.1 in place. The Windows build uses its own store.

![Spool 2 home on Linux](verification/screens/home.png)

On Windows and Linux the [desktop workspace](verification/screens/windows-editor.png) puts tools and layers on one side, editable properties on the other and a resizable canvas between them. The 2.x library, printer profiles and project format are unchanged. Choose **Batch print** on Home, select a template, enter values and preview each generated label.

## Install Spool

The packages below require a hardware GPU. See [desktop milestones](WINDOWS-MILESTONES.md) for graphics tests. Use the direct Windows ZIP below for new installations. The automatic update ZIP retains the old entry point for older updaters. On first launch from that path, the Windows host starts `Spool.exe` and repairs matching user Desktop and Start Menu shortcuts. A hidden signed copy at the old path keeps legacy launchers working. An unrelated executable is left untouched.

| Platform | [Release packages](https://github.com/EmotionChipMissing/Spool/releases/tag/v2.0.4) | Start |
| --- | --- | --- |
| Android ARM64, API 26+ | `SpoolMoi.apk` | Install over the official 1.x APK. Keep your old installation in place until Android completes the update. |
| Windows x64 | `Spool-Windows-x64.zip` | Extract the whole archive and run `Spool.exe`. The executable is self-signed by EmotionChipMissing. Windows may show an unknown publisher warning. |
| Linux x64 | `Spool-Linux-x64.tar.gz` | Extract into a fresh directory and run `./Spool`. Optionally run `./install-desktop.sh` after choosing the final location to add Spool to your applications menu. Keep the boot files, content, libraries and notices beside it. |

**Android** · The signed release uses `studio.spool.moi` with the original certificate. Your labels, draft, history, paper calibration and imported assets stay on the phone. Development builds use a separate app ID. To move designs from the preview, export a backup there and restore it from Saved in the release.

**Windows** · To upgrade from 1.x, open **Updates → Check now** in the old application and install [1.14.4 for Windows](https://github.com/EmotionChipMissing/Spool/releases/tag/v1.14.4-windows). It bundles the signed 2.0.2 package, copies your library once and opens the new app. [What moves and how to recover](https://github.com/EmotionChipMissing/Spool/blob/main/windows/README.md#upgrade-to-spool-2). Use **Updates** in Spool 2 for 2.0.4 and later.

The Linux package was built on Ubuntu 24.04. It needs the desktop libraries listed in [Moi's Linux guide](https://github.com/moi-meta/moi/blob/v2.12.0/docs/linux.md), plus libsoup 3, a file portal or Zenity for file selection, BlueZ for Bluetooth and GdkPixbuf for optional large-photo decoding. There is no GTK application or WebView in Spool 2.

- For a print-free tour open **Workshop → Resistor → Create label** on desktop or **Workshop → Resistors → Preview** on Android. The default 1 kΩ to 10 kΩ range makes 13 editable E12 labels. Move between pages to inspect the bins.
- Open **Project files → Open project or backup** (under **Saved** on Android) to try [the bilingual project](tests/fixtures/workshop.spool). Restore adds copies. Imported fonts stay local and must be loaded separately.
- Use **Printer → Language** to switch between English and فارسی. The moon or sun toggles the theme. **Workshop → Appearance** changes the accent and black background.
- Check [the migration checklist](PARITY.md) before relying on any device feature. The Bluetooth controls can send real commands. No physical print or paper movement was used to verify this release.

[Resistor preview](verification/screens/series.png) · [Persian home](verification/screens/fa.png) · [Printer profiles](verification/screens/printers-fa.png) · [Project format](PROJECTS.md)

## Wireless printers in 2.0

These new profiles are experimental. The app can send real jobs. Start with one copy and inspect the output before using a batch. No USB path was added for either profile or for the DYMO LabelWriter 320.

**Cat / Kitty** — Open **Printer → Cat / Kitty → Find Kitty printers**. Allow Bluetooth access and select the printer by its advertised name. Keep the app in the foreground. The profile uses Bluetooth LE and checks for a writable AE01 and a notification-capable AE02 on one service. It supports the 384-dot family in [NaitLee's model registry](https://github.com/NaitLee/Cat-Printer/blob/main/printer_lib/models.py). The names are GB01, GB02, GB03, GT01, MX05, MX06, MX08, MX09, MX10, MX11, MXTP, PD01, YT01, SC03h and _ZZ00, including suffixes. A cat-shaped case alone does not identify a protocol.

Use a 57 or 58 mm continuous roll. The head prints 48 mm across. Spool centers the design and shows the margins in the proof. Leave space for the 128-row tear-off feed. The GB03 start sequence and the five MX feed exceptions follow the [driver](https://github.com/NaitLee/Cat-Printer/blob/main/printer.py) and [command definitions](https://github.com/NaitLee/Cat-Printer/blob/main/printer_lib/commander.py). Spool implements the packet format independently in Moi.

**Brother PT-P750W** — Put both devices on the same trusted Wi-Fi network. Select **Printer → Brother PT-P750W**, choose the loaded TZe tape and enter the printer's private IPv4 address. **Check and select printer** probes TCP port 9100 without sending a label. A reachable port cannot identify the device or confirm the cassette. Verify the address before printing. The connection is unencrypted. Spool accepts 10.x.x.x, 172.16–31.x.x and 192.168.x.x addresses. There is no automatic network search.

Design horizontally. The tape width is the short side, and length runs along the feed. Spool offers 6, 9, 12, 18 and 24 mm TZe tapes and lengths of 30–150 mm. Normal 180 dpi raster mode reserves 2 mm at both ends and requests one full cut per copy. Only use standard cuttable TZe. Special tapes, heat-shrink tubes and 3.5 mm media are unsupported. See the [Brother raster reference](https://download.brother.com/welcome/docp100064/cv_pte550wp750wp710bt_eng_raster_102.pdf) §§2.3.5, 4 and 5.6. Older Spool versions may reject projects beyond their size limits.

**Sent** reports a completed transfer to the local transport. Inspect the physical label. After a disconnect or timeout check the paper before retrying.

## Architecture

`main.moi` coordinates a single application model, effects and local snapshots. `app/screen.moi`, `app/gallery.moi`, `app/workbench.moi` and `app/workshop.moi` build the shared UI. `app/geometry.moi` handles gestures, snapping and object layout. `app/render.moi` draws editable layers and monochrome proofs. `app/wire.moi` generates printer bytes. `app/radio.moi` handles discovery, timed transfers and paper mode checks through the official Bluetooth plugin. `app/documents.moi`, `app/projects.moi` and `app/codec.moi` handle system file pickers and version 1 compatibility.

The shared Moi app owns the editor, rendering, project files, printer packets, release selection and downloads. The local [host package](host/README.md) provides the missing OS calls documented in [maintainer feedback](MOI-FEEDBACK.md). It contains no alternative editor. The Android widget opens a preview and never prints on tap. Windows can list local print queues and send preflighted RAW jobs to a selected queue. Choose the exact printer model and check the paper. A queued job is only a Windows handoff. On desktops try **Ctrl+K**, type `proj` and press Enter. Arrow keys move a selected layer one dot. Shift moves it eight dots. Alt bypasses snapping while dragging.

When layers overlap, select one in **Layers** or on the canvas. Start dragging inside its selection outline to move it, even under another item. A click selects the topmost unlocked, visible item. **Alt + click** cycles through the items at that point. Drag the corner dot to resize, or click empty space to clear the selection.

Use **Printer → App updates** for checks on Android and Windows. Automatic checks run daily on startup. Downloads on unmetered connections are verified before installation. Android requires the same package identity and signer. Windows verifies the existing publisher's signed update manifest. The portable Windows package uses the system Windows PowerShell for verification and handoff, with a previous version directory for rollback. Linux opens the project releases page.

The translation catalog from the public 1.14.1 code is retained. The i18n dependency is pinned for the migration and is not yet used to replace that catalog.

## Build and verify

Use the SDK in `.moi-version` with its corresponding host toolchains and the package pins in `moi.json`. From this directory, run `python tool/prepare_gpu.py PATH_TO_MOI NEW_SDK_DIRECTORY` once. Use a fresh directory outside the original SDK. Set `MOI_SOURCE` to the new tree and put it first on `PATH`. This preserves the official SDK and enforces the required GPU policy during startup and device recovery. A plain 2.12.0 SDK permits software fallback. Use `moi.cmd` on Windows if needed. Run each desktop build on its matching OS.

```sh
moi check .
moi test .
moi lint . --check
moi fmt . --check
moi build . --target windows --renderer gpu --release
moi build . --target linux --renderer gpu --release
sh tool/linux-package.sh "$MOI_SOURCE/build/release/studio.spool.next/Spool-2.0.4-linux-x64.tar.gz" Spool-Linux-x64.tar.gz
```

For Android, use the same prepared SDK and run `./tool/android.ps1` from PowerShell. This adds the receiver declarations and Android touch settings during the build, then removes only the overlay it created. A direct CLI build skips both. Use the script for Android. Pass `-Release` only with the maintainer signing environment to select the stable flavor and original application ID. After changes to the host code, increment the local host package version and run `./tool/host.ps1` with PowerShell 7. Edit `tool/services.cpp.in`, `tool/launcher.cpp.in` and `tool/handoff.ps1` for Windows. The script embeds the public certificate and shared shortcut code, builds the local ZIP and updates the dependency checksum. The first HTTP-enabled Android build also needs the SDK’s network dependencies in Gradle. The CLI places its outputs under the SDK build directory.  See [renderer checks](verification/README.md) for running the hardware-free verification program. No signing credentials, personal designs, paired addresses or network credentials belong in this tree.

### Artwork and shortcuts

The editor, picker and printer use the same SVG masks. The checked-in files build offline. To regenerate them from `assets/parts.json`, install fonttools 4.69.1 in a build environment and run `python tool/vector_assets.py`. Use the separate [GPU preview builds](verification/README.md) to refresh the gallery afterward. In a Visual Studio Developer PowerShell, run `./verification/windows-launch.ps1` for the isolated Windows launcher tests.

Spool code is available under the [MIT license](LICENSE). Fonts, SDK components and third-party packages retain their respective licenses and notices.

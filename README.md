<p align="center" dir="ltr"><strong>English</strong> · <a href="README.fa.md">فارسی</a></p>

<div align="center">

<img src="icon.png" alt="" width="68">

# Spool

**Design and print thermal labels offline on Android, Windows and Linux.**

[**Android · APK**](https://github.com/EmotionChipMissing/Spool/releases/latest/download/SpoolMoi.apk)　·　[**Windows x64 · ZIP**](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64.zip)　·　[**Linux x64 · tar.gz**](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Linux-x64.tar.gz)

[Install and update](#install-and-update) · [Printer support](#printer-support) · [Workshop guide](PROJECTS.md) · [Source and builds](#build-and-verify)

<img src="verification/screens/home.png" alt="Spool 2 on Linux" width="72%">

### Android on Pixel 3 XL

<p align="center">
  <a href="verification/screens/android/en-home.png"><img src="verification/screens/android/en-home.png" alt="Spool Home with shortcuts for text, images, QR codes and barcodes" width="30%"></a>&ensp;
  <a href="verification/screens/android/en-electronics.png"><img src="verification/screens/android/en-electronics.png" alt="Electronics templates in dark mode, with resistor and capacitor labels" width="30%"></a>&ensp;
  <a href="verification/screens/android/en-editor.png"><img src="verification/screens/android/en-editor.png" alt="Editing the Colombia text layer on a coffee label with Khaki paper" width="30%"></a>
</p>

[Choose label paper](verification/screens/android/en-paper.png) · [Set up a printer](verification/screens/android/en-printer.png)

</div>

## What's new in 2.0.4

- **Move an object underneath another one.** On Windows and Linux, select an item in **Layers**, then drag anywhere inside its outline. A click selects the top visible, unlocked item. **Alt + click** cycles through the stack, and **Alt + drag** temporarily turns off snapping.
- **Follow individual templates as you search.** Desktop results glide to their new positions as you type or delete characters. You can click a moving card. [See the search field](tests/baselines/desktop-search-focused.png)
- **Sharper artwork and clearer focus.** Android, Windows and Linux have smoother icons, improved label thumbnails and a focus ring around the entire search field. Tap or click the magnifying glass to start typing.

Try it with **Pantry** on desktop. Select **Circle** in the layer list and drag over **Basil**. The ring moves and the lettering stays put. Press **Ctrl + Z** to undo.

**Hardware graphics acceleration is required on all three platforms.** If Spool cannot start a supported GPU, it stops and asks you to check your graphics driver. See the [desktop test results](WINDOWS-MILESTONES.md).

[Linux templates](verification/screens/linux-templates.png) · [Windows Home](verification/screens/windows-home.png) · [Windows editor](verification/screens/windows-editor.png) · [Choose paper](verification/screens/new-label.png)

![Desktop editor with the resistor label and its text properties](verification/screens/windows-editor.png)

## Spool 2 features

- The same [Moi editor](app/) runs on all three platforms. On desktop, tools and layers sit beside the canvas, with the selected layer’s properties on the other side. Choose English or فارسی under **Printer → Language**. Use **Ctrl+K** for desktop commands.
- Try **Cat / Kitty** over Bluetooth LE or **Brother PT-P750W** over Wi-Fi. Both profiles are experimental.
- Android keeps closer to your finger. On a Pixel 3 XL, median estimated delay during scripted swipes fell from 168 to 68 ms. [Measurements and limitations](PARITY.md)
- Open **Workshop → Resistors**, select E12 and enter 1000 to 10000 Ω. Review all 13 labels before printing. You can also make IC, battery and datasheet QR labels.

[Resistor batch](verification/screens/series.png) · [Persian interface](verification/screens/fa.png) · [Printer profiles](verification/screens/printers-fa.png)

## Install and update

Back up important projects before upgrading. [Release notes and checksums](https://github.com/EmotionChipMissing/Spool/releases/tag/v2.0.4)

**Android 8+ · ARM64** — Open the signed `SpoolMoi.apk` or check for updates inside the official 1.14.1 app. Install over it without uninstalling. The 2.0 app reads your library, draft, images, fonts, history and calibration. The release keeps the original signing certificate and package ID `studio.spool.moi`. Preview builds use a separate ID. Export a backup in the preview and restore it from **Saved** in the release.

**Windows x64** — Already using Spool 1.x? Close other copies, open **Updates → Check now** and accept [1.14.4 for Windows](https://github.com/EmotionChipMissing/Spool/releases/tag/v1.14.4-windows). Choose **Install and restart**. The update opens Spool 2.0.2 automatically and copies your library locally, including templates, images, custom fonts and your draft. Keep using the same shortcut. [How migration and recovery work](GUIDE.md#upgrade-to-spool-2)

If you already use Spool 2, open **Updates** in the sidebar and install 2.0.4. For a fresh install, extract [Spool-Windows-x64.zip](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64.zip) into a writable folder and run `Spool.exe`. The separate `-signed.zip` is for existing updaters. When upgrading from `next.exe`, Spool repairs matching Desktop and Start Menu shortcuts and keeps a hidden signed copy at the old path for older launchers. Existing custom shortcut names and icons are kept. If the taskbar still shows an old icon, unpin the shortcut and pin `Spool.exe` again. Windows may show an unknown publisher warning for the self-signed EmotionChipMissing certificate. No trust-store changes are required.

**Linux x64** — Extract the archive, keep its files together and run `./Spool`. To add the Spool icon to your applications menu, run `./install-desktop.sh` after moving the folder to its permanent location. Built on Ubuntu 24.04. See [desktop dependencies](GUIDE.md#linux-dependencies).

## Design and print

Edit text in English and Persian, import fonts and images, draw, add barcodes or symbols, and use guides, layers, tables and alignment tools. Recover unfinished work and open a recent print for review. Stock textures stay on screen. Only the monochrome artwork goes to the printer.

## Try a batch

Open **RF attenuator** from the [RF collection](tests/baselines/radio.png). Choose **Print → Batch print** and enter `3 dB, 6 dB, 10 dB`. Keep numbering on to generate three labels with matching drawer IDs and barcodes, from F05 to F07. [See the walkthrough](GUIDE.md#rf-and-communications).

## 145 editable templates

| Collection | Designs | Examples |
| --- | ---: | --- |
| [RF & Comms](tests/baselines/radio.png) | 30 | Antennas, filters, handheld radios, Ethernet cables and fiber pairs |
| [Electronics](tests/baselines/electronics.png) | 50 | Resistors, capacitors, transistors, ICs and connectors |
| [General](tests/baselines/templates.png) | 50 | Pantry jars, storage bins, tool drawers, price tags and parcel IDs |
| [Gothic](tests/baselines/gothic.png) | 15 | Bookplates, candles, apothecary bottles and round seals |

## Printer support

| Printer | Paper | Printable width | Status |
| --- | --- | --- | --- |
| [Phomemo M220](GUIDE.md#phomemo) | 20–75 mm gap labels | Up to 72 mm | Bluetooth tested in 1.x (Q198) |
| Phomemo M221 | 20–75 mm gap labels | Up to 72 mm | Experimental |
| Phomemo M02 | 53 mm continuous roll | 48 mm | Experimental |
| Phomemo M02S | 53 mm continuous roll | 48 mm at 300 dpi | Experimental |
| Phomemo M110 | 20–50 mm gap labels | Up to 48 mm | Experimental |
| Phomemo M120 | 20–50 mm gap labels | Up to 48 mm | Experimental |
| [Meva TP-P300](GUIDE.md#meva-tp-p300) | 80 mm continuous roll | 72 mm | Experimental, awaiting a hardware test |
| Cat / Kitty | 57–58 mm continuous | 48 mm | Experimental BLE, 15 model prefixes |
| Brother PT-P750W | 6, 9, 12, 18 or 24 mm TZe | Tape-dependent | Experimental Wi-Fi, TCP 9100 |

[Check the model list and connection steps](GUIDE.md#wireless-printers). Test with a single label. The new wireless profiles have been checked with simulations and still need hardware verification. USB and DYMO LabelWriter 320 are outside this release.

## Architecture

[`main.moi`](main.moi) coordinates a single application model, effects and local snapshots. [`app/screen.moi`](app/screen.moi), [`app/gallery.moi`](app/gallery.moi), [`app/workbench.moi`](app/workbench.moi) and [`app/workshop.moi`](app/workshop.moi) build the shared UI. [`app/geometry.moi`](app/geometry.moi) handles gestures, snapping and object layout. [`app/render.moi`](app/render.moi) draws editable layers and monochrome proofs. [`app/wire.moi`](app/wire.moi) generates printer bytes. [`app/radio.moi`](app/radio.moi) handles discovery, timed transfers and paper mode checks through the official Bluetooth plugin. [`app/documents.moi`](app/documents.moi), [`app/projects.moi`](app/projects.moi) and [`app/codec.moi`](app/codec.moi) handle system file pickers and version 1 compatibility.

The [host package](host/README.md) provides the operating system calls described in [Moi SDK feedback](MOI-FEEDBACK.md). The editor, renderer, printer protocols, project format and update selection live in shared Moi code. Spool uses the translation catalog from 1.14.1 and keeps the i18n dependency pinned for migration.

## Build and verify

Start in the repository root, alongside [`moi.json`](moi.json) and [`main.moi`](main.moi). Install [Moi 2.12.0](https://github.com/moi-meta/moi/releases/tag/v2.12.0) as pinned in [`.moi-version`](.moi-version) and the toolchain for your target. On Windows, use `moi.cmd` if needed.

### Prepare the SDK

Spool requires a hardware GPU. Moi 2.12.0 permits software fallback, so prepare a separate SDK tree once to enforce hardware rendering at startup and after device loss. Replace the paths below with the original SDK directory and a fresh destination outside it.

```sh
python tool/prepare_gpu.py PATH_TO_MOI NEW_SDK_DIRECTORY
```

Set `MOI_SOURCE` to the new directory and put it first on `PATH`. Use that environment for all three targets. To run the GPU screenshot suite, apply [the screenshot test setup](verification/README.md#gpu-screenshot-suite) to the prepared SDK.

### Check the project

```sh
moi check .
moi test .
moi lint . --check
moi fmt . --check
```

See [verification without a printer](verification/README.md) for renderer checks and device tests. The CLI writes build output under the SDK build directory. Keep signing keys and personal data out of the repository.

### Android

From PowerShell, run the wrapper so the APK includes the receiver declarations and Android touch settings. It removes its temporary manifest overlay after the build.

```powershell
./tool/android.ps1
```

The default build uses a separate preview ID. Use `-Release` only with the maintainer signing environment to select the original application ID. Gradle also needs the SDK network dependencies on the first HTTP-enabled Android build.

### Windows

Build on Windows with the desktop toolchain.

```powershell
moi.cmd build . --target windows --renderer gpu --release
```

### Linux

Build on Linux, then package the launcher and desktop integration.

```sh
moi build . --target linux --renderer gpu --release
sh tool/linux-package.sh "$MOI_SOURCE/build/release/studio.spool.next/Spool-2.0.4-linux-x64.tar.gz" Spool-Linux-x64.tar.gz
```

### Host package

When changing host code, increment the local host package version and run `./tool/host.ps1` in PowerShell 7. Make Windows changes in `tool/services.cpp.in`, `tool/launcher.cpp.in` and `tool/handoff.ps1`. The script embeds the public certificate and shortcut code, builds the local ZIP and refreshes the dependency checksum.

### Artwork and shortcuts

The editor, picker and printer use the same SVG masks. The checked-in files build offline. To regenerate them from `assets/parts.json`, install fonttools 4.69.1 in a build environment and run `python tool/vector_assets.py`. Use the separate [GPU preview builds](verification/README.md) to refresh the gallery afterward. In a Visual Studio Developer PowerShell, run `./verification/windows-launch.ps1` for the isolated Windows launcher tests.

## Source and license

[User guide](GUIDE.md) · [Architecture](#architecture) · [Build guide](#build-and-verify) · [Verification](verification/README.md) · [MIT license](LICENSE)

Android, Windows and Linux share [one Moi application](main.moi). Run the build and test commands from the repository root.

[1.x source](https://github.com/EmotionChipMissing/Spool/tree/v1.14.1) · [1.x Android guide](https://github.com/EmotionChipMissing/Spool/blob/v1.14.1/GUIDE.md) · [Windows migration and recovery](GUIDE.md#upgrade-to-spool-2)

Fonts, third-party libraries, product imagery and trademarks retain their respective terms. Spool is independent of the printer manufacturers.

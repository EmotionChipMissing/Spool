<p align="center" dir="ltr"><strong>English</strong> · <a href="README.fa.md">فارسی</a></p>

<div align="center">

<img src="Spool2/icon.png" alt="" width="68">

# Spool

**Design and print thermal labels offline on Android, Windows and Linux.**

[**Android · APK**](https://github.com/EmotionChipMissing/Spool/releases/latest/download/SpoolMoi.apk)　·　[**Windows x64 · ZIP**](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64.zip)　·　[**Linux x64 · tar.gz**](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Linux-x64.tar.gz)

[Install and update](#install-and-update) · [Printer support](#printer-support) · [Workshop guide](Spool2/PROJECTS.md) · [Source and builds](Spool2/README.md#build-and-verify)

<img src="Spool2/verification/screens/home.png" alt="Spool 2 on Linux" width="72%">

### Android on Pixel 3 XL

<p align="center">
  <a href="Spool2/verification/screens/android/en-home.png"><img src="Spool2/verification/screens/android/en-home.png" alt="Spool Home with shortcuts for text, images, QR codes and barcodes" width="30%"></a>&ensp;
  <a href="Spool2/verification/screens/android/en-electronics.png"><img src="Spool2/verification/screens/android/en-electronics.png" alt="Electronics templates in dark mode, with resistor and capacitor labels" width="30%"></a>&ensp;
  <a href="Spool2/verification/screens/android/en-editor.png"><img src="Spool2/verification/screens/android/en-editor.png" alt="Editing the Colombia text layer on a coffee label with Khaki paper" width="30%"></a>
</p>

[Choose label paper](Spool2/verification/screens/android/en-paper.png) · [Set up a printer](Spool2/verification/screens/android/en-printer.png)

</div>

## What's new in 2.0.4

- **Move an object underneath another one.** On Windows and Linux, select an item in **Layers**, then drag anywhere inside its outline. A click selects the top visible, unlocked item. **Alt + click** cycles through the stack, and **Alt + drag** temporarily turns off snapping.
- **Follow individual templates as you search.** Desktop results glide to their new positions as you type or delete characters. You can click a moving card. [See the search field](Spool2/tests/baselines/desktop-search-focused.png)
- **Sharper artwork and clearer focus.** Android, Windows and Linux have smoother icons, improved label thumbnails and a focus ring around the entire search field. Tap or click the magnifying glass to start typing.

Try it with **Pantry** on desktop. Select **Circle** in the layer list and drag over **Basil**. The ring moves and the lettering stays put. Press **Ctrl + Z** to undo.

**Hardware graphics acceleration is required on all three platforms.** If Spool cannot start a supported GPU, it stops and asks you to check your graphics driver. See the [desktop test results](Spool2/WINDOWS-MILESTONES.md).

[Linux templates](Spool2/verification/screens/linux-templates.png) · [Windows Home](Spool2/verification/screens/windows-home.png) · [Windows editor](Spool2/verification/screens/windows-editor.png) · [Choose paper](Spool2/verification/screens/new-label.png)

![Desktop editor with the resistor label and its text properties](Spool2/verification/screens/windows-editor.png)

## Spool 2 features

- The same [Moi editor](Spool2/) runs on all three platforms. Choose English or فارسی under **Printer → Language**. Use **Ctrl+K** for desktop commands.
- Try **Cat / Kitty** over Bluetooth LE or **Brother PT-P750W** over Wi-Fi. Both profiles are experimental.
- Android keeps closer to your finger. On a Pixel 3 XL, median estimated delay during scripted swipes fell from 168 to 68 ms. [Measurements and limitations](Spool2/PARITY.md)
- Open **Workshop → Resistors**, select E12 and enter 1000 to 10000 Ω. Review all 13 labels before printing. You can also make IC, battery and datasheet QR labels.

[Resistor batch](Spool2/verification/screens/series.png) · [Persian interface](Spool2/verification/screens/fa.png) · [Printer profiles](Spool2/verification/screens/printers-fa.png)

## Install and update

Back up important projects before upgrading. [Release notes and checksums](https://github.com/EmotionChipMissing/Spool/releases/tag/v2.0.4)

**Android 8+ · ARM64** — Open the signed `SpoolMoi.apk` or check for updates inside the official 1.14.1 app. Install over it without uninstalling. The 2.0 app reads your library, draft, images, fonts, history and calibration. The development preview has a different app ID. Export preview projects and import copies if needed.

**Windows x64** — Already using Spool 1.x? Close other copies, open **Updates → Check now** and accept [1.14.4 for Windows](https://github.com/EmotionChipMissing/Spool/releases/tag/v1.14.4-windows). Choose **Install and restart**. The update opens Spool 2.0.2 automatically and copies your library locally, including templates, images, custom fonts and your draft. Keep using the same shortcut. [How migration and recovery work](windows/README.md#upgrade-to-spool-2)

If you already use Spool 2, open **Updates** in the sidebar and install 2.0.4. For a fresh install, extract [Spool-Windows-x64.zip](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64.zip) into a writable folder and run `Spool.exe`. The separate `-signed.zip` is for existing updaters. When upgrading from `next.exe`, a hidden signed copy stays in place for older launchers. Existing custom shortcut names and icons are kept. If the taskbar still shows an old icon, unpin the shortcut and pin `Spool.exe` again. Windows may show an unknown publisher warning for the self-signed EmotionChipMissing certificate. No trust-store changes are required.

**Linux x64** — Extract the archive, keep its files together and run `./Spool`. To add the Spool icon to your applications menu, run `./install-desktop.sh` after moving the folder to its permanent location. Built on Ubuntu 24.04. See [desktop dependencies](Spool2/README.md#install-spool).

## Design and print

Edit text in English and Persian, import fonts and images, draw, add barcodes or symbols, and use guides, layers, tables and alignment tools. Recover unfinished work and open a recent print for review. Stock textures stay on screen. Only the monochrome artwork goes to the printer.

## Try a batch

Open **RF attenuator** from the [RF collection](Spool2/tests/baselines/radio.png). Choose **Print → Batch print** and enter `3 dB, 6 dB, 10 dB`. Keep numbering on to generate three labels with matching drawer IDs and barcodes, from F05 to F07. [See the walkthrough](GUIDE.md#rf-and-communications).

## 145 editable templates

| Collection | Designs | Examples |
| --- | ---: | --- |
| [RF & Comms](Spool2/tests/baselines/radio.png) | 30 | Antennas, filters, handheld radios, Ethernet cables and fiber pairs |
| [Electronics](Spool2/tests/baselines/electronics.png) | 50 | Resistors, capacitors, transistors, ICs and connectors |
| [General](Spool2/tests/baselines/templates.png) | 50 | Pantry jars, storage bins, tool drawers, price tags and parcel IDs |
| [Gothic](Spool2/tests/baselines/gothic.png) | 15 | Bookplates, candles, apothecary bottles and round seals |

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

[Check the model list and connection steps](Spool2/README.md#wireless-printers-in-20). Test with a single label. The new wireless profiles have been checked with simulations and still need hardware verification. USB and DYMO LabelWriter 320 are outside this release.

## Source and license

[User guide](GUIDE.md) · [Build guide](Spool2/README.md#build-and-verify) · [Verification](Spool2/verification/README.md) · [MIT license](LICENSE)

Android, Windows and Linux share one Moi project. Run build and test commands from [Spool2/](Spool2/).

[1.x source](https://github.com/EmotionChipMissing/Spool/tree/v1.14.1) · [1.x Android guide](https://github.com/EmotionChipMissing/Spool/blob/v1.14.1/GUIDE.md) · [Windows migration and recovery](windows/README.md#upgrade-to-spool-2)

Fonts, third-party libraries, product imagery and trademarks retain their respective terms. Spool is independent of the printer manufacturers.

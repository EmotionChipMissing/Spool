<p align="center" dir="ltr"><strong>English</strong> · <a href="README.fa.md">فارسی</a></p>

<div align="center">

<img src="icon.png" alt="" width="68">

# Spool

**Design labels offline on Android and Windows. Print one label or a batch of up to 100.**

[**Android · Signed APK**](https://github.com/EmotionChipMissing/Spool/releases/latest/download/SpoolMoi.apk)　·　[**Windows x64 · ZIP**](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64-signed.zip)

[Printer support](#printer-support) · [Android guide](GUIDE.md) · [Windows guide](windows/README.md) · [Source and MIT license](#source-and-license)

<p align="center" dir="ltr">
  <a href="screenshots/1.14.0/pixel-garden-en.png"><img src="screenshots/1.14.0/pixel-garden-en.png" alt="Editing the round Night Garden candle label with curved text around a moth on rainbow paper" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-workshop-en.png"><img src="screenshots/1.14.0/pixel-workshop-en.png" alt="Workshop set to generate E12 resistor labels from 1 kΩ to 10 kΩ, starting at drawer A01" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-batch-en.png"><img src="screenshots/1.14.0/pixel-batch-en.png" alt="Print preview of label 13 of 13, a 10 kΩ resistor for drawer A13" width="31%"></a>
</p>

**Pixel 3 XL** · Curved text, the resistor generator and a 13-label batch preview

</div>

## New in 1.14.1 for Android and Windows

**Preview clear labels on the canvas.** Open **Parts bin**, tap the size chip on Android or choose **Paper** on Windows, then select **Transparent**. The glossy edge follows the label shape, and the canvas dots show through the center. Zoom in to inspect fine text, symbols and barcode edges on small labels.

<p align="center" dir="ltr">
  <a href="screenshots/1.14.1/pixel-clear-round.png"><img src="screenshots/1.14.1/pixel-clear-round.png" alt="A round 20 mm transparent parts label in dark mode on a Pixel 3 XL" width="24%"></a>
  <a href="screenshots/1.14.1/windows-clear-en.png"><img src="screenshots/1.14.1/windows-clear-en.png" alt="The same M3 × 8 parts label on a rectangular 50 by 30 mm transparent sheet in light mode on Windows" width="71%"></a>
</p>

The film and reflections appear only on screen. **Print preview** lets you check the actual printer dots, and **Export PNG** saves just the monochrome artwork. Changing the preview finish leaves your print data unchanged.

## Workshop and project tools

**Label a resistor drawer in a few taps.** Open **Workshop → Resistor**, select E12, and enter 1000 to 10000 Ω. Preview the 13 labels from 1 kΩ to 10 kΩ, numbered A01 to A13. Workshop also creates IC and battery labels and turns a datasheet link into a QR code.

- Move editable **[.spool projects](PROJECTS.md)** between devices, back up your saved library and restore it as copies. Photos travel with the project. Install custom TTF and OTF fonts separately.
- Recover an unfinished draft after an interruption. Reopen a recent transfer from **Print history**, check the preview and confirm before reprinting.
- Snap layers to guides, distribute them evenly, lock or hide them, and turn on millimeter rulers and a grid. Add freehand strokes, borders, tables, arrows and dimensions.
- Curve text around a circle, set it vertically, or reverse it to white on black. Choose text direction and digits independently for Persian and English.
- Crop and mask photos, adjust them for thermal paper and calibrate print position and darkness for your printer model and stock.
- Try **Appearance** for accent colors and AMOLED black. Use **Ctrl+K** for Windows commands or add the Android reprint widget.

Open **Updates** to check for releases. Windows 1.12.2 users can [download this version once](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64-signed.zip) and extract it to a new writable folder for future in-app updates.

### One design on Windows and Android

We made this 50 mm candle label on Windows and opened the same file on the Pixel above. [Download Night Garden (.spool)](https://github.com/EmotionChipMissing/Spool/raw/refs/heads/main/examples/Night-Garden-en.spool) and open it in **Project files** to edit the curved lettering, moth and border as separate layers.

<a href="screenshots/1.14.0/windows-editor-en.png"><img src="screenshots/1.14.0/windows-editor-en.png" alt="The same Night Garden label in the Windows editor, with the layer stack on the left and the curved title selected on the right" width="100%"></a>

### From a part number to a datasheet QR code

In **Workshop → Integrated circuit** on Windows, paste the datasheet URL alongside the part details. Spool adds the QR code as a separate layer.

<p align="center" dir="ltr">
  <a href="screenshots/1.14.0/windows-ic-form-en.png"><img src="screenshots/1.14.0/windows-ic-form-en.png" alt="The Windows Workshop form with the eight-pin NE555 timer and its datasheet URL" width="48%"></a>
  <a href="screenshots/1.14.0/windows-ic-label-en.png"><img src="screenshots/1.14.0/windows-ic-label-en.png" alt="The generated NE555 label in the Windows editor with its datasheet QR layer selected" width="48%"></a>
</p>

[Editable bilingual sample](tests/fixtures/workshop.spool) · [Workshop guide](PROJECTS.md)

## Highlights from 1.12.2

- **Spool for Windows** lets you design with a mouse and keyboard, preview the print dots and print over Bluetooth Classic or a compatible Windows RAW queue. Use **Printer → Check connection** to ask an M220 for its paper mode without feeding a label.
- **[Layer alignment](GUIDE.md#align-layers)** moves a selected object to the left, center, right, top, middle or bottom. Choose the label or another layer as your reference. **Center both** moves it along both axes in one undo step.
- **Three new Phomemo profiles** cover M221 gap labels and 53 mm continuous rolls on the M02 and M02S. M02S renders at 300 dpi.
- **Theme and search animations** reveal the new theme in a wave from the sun or moon and move matching results into place as you type. Both respect reduced motion.

## Try a batch

Open **RF attenuator** from the [RF collection](screenshots/rf-comms.png). Choose **Print → Batch print** and enter `3 dB, 6 dB, 10 dB`. Keep numbering on to generate three labels with matching drawer IDs and barcodes, from F05 to F07. [See the walkthrough](GUIDE.md#rf-and-communications).

## 145 editable templates

| Collection | Designs | Examples |
| --- | ---: | --- |
| [RF & Comms](screenshots/rf-comms.png) | 30 | Antennas, filters, handheld radios, Ethernet cables and fiber pairs |
| [Electronics](screenshots/resistor.png) | 50 | Resistors, capacitors, transistors, ICs and connectors |
| [General](screenshots/home.png) | 50 | Pantry jars, storage bins, tool drawers, price tags and parcel IDs |
| [Gothic](screenshots/gallery.png) | 15 | Bookplates, candles, apothecary bottles and round seals |

## Design and print

Start from scratch or edit a template. Drag, resize and rotate layers, then save the label or a reusable template on your device.

- [**Batch printing**](GUIDE.md#batch-print-resistor-drawers) lets you change a text field, QR code or Code 128 barcode for each row in a list of up to 100 values.
- **144 searchable symbols** cover circuits and communications. Add photos, shapes and decorative artwork alongside them.
- **44 offline fonts** preview your text in [34 Latin](screenshots/font-guide.png) and [10 Persian](screenshots/persian-fonts.png) typefaces. On Android you can also [import IRANSans](GUIDE.md#choose-a-font).
- **Eight paper finishes** include Rainbow stars, Blue stars and Transparent. Preview round or rectangular labels in color. Only the monochrome artwork prints.
- **[Print preview](GUIDE.md#preview-and-print)** flags small text and lets you adjust darkness, dithering and rotation or export a PNG.
- **English and [فارسی](GUIDE.md#use-spool-in-persian)** are available under **Printer** on Android and in the Windows sidebar. Tap the moon or sun for [dark or light mode](GUIDE.md#switch-themes).

## Printer support

Both editions use **Bluetooth Classic SPP**. Windows also accepts compatible RAW print queues. BLE-only models are unsupported.

| Printer | Paper | Printable width | Status |
| --- | --- | --- | --- |
| [Phomemo M220](GUIDE.md#phomemo) | 20–75 mm gap labels | Up to 72 mm | Bluetooth tested on Android and Windows (Q198) |
| Phomemo M221 | 20–75 mm gap labels | Up to 72 mm | Experimental |
| Phomemo M02 | 53 mm continuous roll | 48 mm | Experimental |
| Phomemo M02S | 53 mm continuous roll | 48 mm at 300 dpi | Experimental |
| Phomemo M110 | 20–50 mm gap labels | Up to 48 mm | Experimental |
| Phomemo M120 | 20–50 mm gap labels | Up to 48 mm | Experimental |
| [Meva TP-P300](GUIDE.md#meva-tp-p300) | 80 mm continuous roll | 72 mm | Experimental, awaiting a hardware test |

Choose your model under **Printer**. Spool sets the print width and checks the paper size. On Android with an M220, [Recover first label](GUIDE.md#recover-a-blank-first-label) guides you through repositioning a blank label by hand after loading a roll.

## Install and update

### Windows x64

[Download the Windows ZIP](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64-signed.zip), extract the whole **Spool** folder and run **Spool.exe**. Keep the **web** folder beside it. The executable is self-signed by **EmotionChipMissing**. Windows may show an unknown publisher warning. [Verify the ZIP with GitHub](windows/signing/README.md) before extracting it. Leave your Windows trust settings unchanged. Spool needs the [Microsoft Edge WebView2 Runtime](https://developer.microsoft.com/microsoft-edge/webview2/). Use a writable folder in your Windows profile. Under **Updates**, daily checks and automatic downloads on unmetered connections are on by default. You can turn either off. [Updates and privacy](windows/README.md#app-updates)

### Android 8.0 or later · ARM64

1. [Download SpoolMoi.apk](https://github.com/EmotionChipMissing/Spool/releases/latest/download/SpoolMoi.apk) on your phone. If Android asks, allow installs from your browser or file manager.
2. [Connect your printer](GUIDE.md#connect-your-printer), select the loaded paper and preview one label before printing a batch.
3. Check **Printer → App updates** or enable automatic downloads on unmetered connections. Install over your existing copy to keep your library. Revisit the release notes under **Printer → What’s New**.

[How updates and privacy work](GUIDE.md#updates-and-privacy)

## Source and license

[Download the Android and Windows source for 1.14.1](https://github.com/EmotionChipMissing/Spool/releases/download/v1.14.1/Spool-1.14.1-source.zip) · [Build Android](BUILDING.md) · [Build Windows](windows/BUILDING.md)

Spool’s original code is open source under the **[MIT License](LICENSE)**. The Android project lives at the repository root, including the [Moi UI](app/) and [native printer module](device/). The [Windows project](windows/) uses the same catalog and includes its own editor, printer transport and tests.

Fonts, third-party libraries, product imagery and trademarks retain their respective terms. See the [credits](GUIDE.md#credits), [font notices](assets/fonts/) and [Windows notices](windows/web/vendor/).

Spool is an independent app. Neither Phomemo nor Meva sponsors or endorses it.

<p align="center" dir="ltr"><strong>English</strong> · <a href="README.fa.md">فارسی</a></p>

<div align="center">

<img src="icon.png" alt="" width="68">

# Spool

**Design labels offline on Android. Print over Bluetooth with Phomemo and Meva thermal printers.**

Make a pantry label or turn a parts list into 100 numbered drawer labels.

**[Download the signed APK](https://github.com/EmotionChipMissing/Spool/releases/latest/download/SpoolMoi.apk)** · [Supported printers](#printer-support) · [User guide](GUIDE.md) · [Build from source](BUILDING.md)

Android 8.0+ · ARM64 · English and فارسی · [Release notes](https://github.com/EmotionChipMissing/Spool/releases/latest)

<img src="screenshots/radio.png" alt="RF templates for Yagi antennas, coax spools and feed lines" width="31%"> <img src="screenshots/label.png" alt="Editing a Gothic lavender label on rainbow paper" width="31%"> <img src="screenshots/persian-font-picker.png" alt="Persian font picker previewing a resistor label in different typefaces" width="31%">

</div>

## New in 1.11.0

Open **Templates → RF** for [30 RF and communications designs](screenshots/rf-comms.png). Search for `RG58`, `LPF`, `RJ45` or `433 MHz`. The editor also has **24 new symbols** in [RF parts](screenshots/radio-parts.png) and **Radio links**.

**[Try an RF batch](GUIDE.md#rf-and-communications)**

1. Open **RF attenuator** on page two and choose **Print → Batch print**.
2. Paste `3 dB, 6 dB, 10 dB` and leave **Number bins from F05** on.
3. Preview the three labels. Each one gets its own drawer ID and matching barcode, from F05 to F07.

## 145 editable templates

| Collection | Designs | Examples |
| --- | ---: | --- |
| [RF & Comms](screenshots/rf-comms.png) | 30 | Antennas, filters, handheld radios, Ethernet cables and fiber pairs |
| [Electronics](screenshots/resistor.png) | 50 | Resistors, capacitors, transistors, ICs and connectors |
| [General](screenshots/home.png) | 50 | Pantry jars, storage bins, tool drawers, price tags and parcel IDs |
| [Gothic](screenshots/gallery.png) | 15 | Bookplates, candles, apothecary bottles and round seals |

## Design and print

Start from scratch or edit a template. Drag, resize and rotate layers, then save the label or a reusable template on your phone.

- [**Batch printing**](GUIDE.md#batch-print-resistor-drawers) lets you change a text field, QR code or Code 128 barcode for each row in a list of up to 100 values.
- **144 searchable symbols** cover circuits and communications. Add photos, shapes and decorative artwork alongside them.
- **44 offline fonts** preview your text in [34 Latin](screenshots/font-guide.png) and [10 Persian](screenshots/persian-fonts.png) typefaces. You can also [import IRANSans](GUIDE.md#choose-a-font).
- **Eight paper finishes** include Rainbow stars, Blue stars and Transparent. Preview round or rectangular labels in color. Only the monochrome artwork prints.
- **[Print preview](GUIDE.md#preview-and-print)** flags small text and lets you adjust darkness, dithering and rotation or export a PNG.
- **English and [فارسی](GUIDE.md#use-spool-in-persian)** are available under **Printer**. Tap the moon or sun on Home for [dark or light mode](GUIDE.md#switch-themes).

<p dir="rtl" lang="fa">برای فارسی کردن برنامه، در بخش <b>Printer</b> روی دکمهٔ زبان بزنید. برای دیدن ۳۰ طرح جدید، <b>قالب‌ها ← رادیو</b> را باز کنید. می‌توانید اندازه‌ها را با رقم‌های فارسی یا انگلیسی وارد کنید.</p>

## Printer support

Spool uses **Bluetooth Classic SPP**. BLE-only printers are unsupported.

| Printer | Paper | Printable width | Status |
| --- | --- | --- | --- |
| [Phomemo M220](GUIDE.md#phomemo) | 20–75 mm gap labels | Up to 72 mm | Tested on an M220 (Q198) |
| Phomemo M110 | 20–50 mm gap labels | Up to 48 mm | Experimental |
| Phomemo M120 | 20–50 mm gap labels | Up to 48 mm | Experimental |
| [Meva TP-P300](GUIDE.md#meva-tp-p300) | 80 mm continuous roll | 72 mm | Experimental, awaiting a hardware test |

Choose your model under **Printer**. Spool sets the print width and checks the paper size. On the M220, [Recover first label](GUIDE.md#recover-a-blank-first-label) guides you through repositioning a blank label by hand after loading a roll.

## Install and update

1. [Download SpoolMoi.apk](https://github.com/EmotionChipMissing/Spool/releases/latest/download/SpoolMoi.apk) on your phone. If Android asks, allow installs from your browser or file manager.
2. [Connect your printer](GUIDE.md#connect-your-printer), select the loaded paper and preview one label before printing a batch.
3. Check **Printer → App updates** or enable automatic downloads on unmetered connections. Install over your existing copy to keep your library. Revisit the release notes under **Printer → What’s New**.

[How updates and privacy work](GUIDE.md#updates-and-privacy)

## Source code

[Browse the 1.11.0 source](https://github.com/EmotionChipMissing/Spool/tree/source-v1.11.0) · [Download the source ZIP](https://github.com/EmotionChipMissing/Spool/releases/download/v1.11.0/Spool-1.11.0-source.zip) · [Build instructions](BUILDING.md)

The [Moi app](app/) and [Android printer module](device/) are included with tests, fonts, templates and build tools. For 1.11.0, choose **Spool-1.11.0-source.zip**. GitHub’s automatic archives for the original `v1.11.0` tag contain only the guide and screenshots.

Spool is an independent app. Neither Phomemo nor Meva sponsors or endorses it.

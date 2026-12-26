<div align="center">

# Spool

Design labels on Android and print over Bluetooth with Phomemo printers or a Meva TP-P300.

**[Download the signed APK](https://github.com/EmotionChipMissing/Spool/releases/latest/download/SpoolMoi.apk)** · [User guide](GUIDE.md) · [Build from source](BUILDING.md) · [Release notes](https://github.com/EmotionChipMissing/Spool/releases/latest)

Android 8.0 or newer · ARM64 · Bluetooth Classic

<img src="screenshots/gallery.png" alt="Gothic template gallery" width="30%"> <img src="screenshots/label.png" alt="Editable lavender label on rainbow stock" width="30%"> <img src="screenshots/resistor.png" alt="Resistor drawer label with a circuit symbol and bin code" width="30%">

</div>

## Make a label

Start with a blank roll or choose from 145 editable templates. Move and resize text, images, QR codes, Code 128 barcodes, shapes and artwork. Save the finished label or keep a reusable template on your phone.

- **English and فارسی** · [Switch languages](GUIDE.md#use-spool-in-persian) in the Printer tab. Design and print Persian labels in either language.
- **44 offline fonts** · Preview your own words in [10 Persian fonts](screenshots/persian-fonts.png) and [34 more typefaces](screenshots/font-guide.png). Filter by style or search by name.
- **Parts drawers** · 50 electronics templates, 144 circuit and communications symbols and numbered batches of up to 100 labels.
- **[RF & Comms](GUIDE.md#rf-and-communications)** · [30 editable templates](screenshots/rf-comms.png) for antennas, cables, RF components, radios and network equipment.
- **Everyday labels** · 50 designs for storage, the kitchen, the workshop and small businesses.
- **Gothic collection** · 15 bookplates, bottle labels, seals and other designs with blackletter type and reusable ornaments.
- **Print preview** · Check the paper shape, dimensions and artwork. Export a monochrome PNG or print directly. The stock color stays out of the print data.

## Printer support

| Model | Roll width | Print width | Status |
| --- | --- | --- | --- |
| M220 | 20–75 mm | Up to 72 mm | Tested with an M220 (Q198) |
| M110 | 20–50 mm | Up to 48 mm | Experimental |
| M120 | 20–50 mm | Up to 48 mm | Experimental |
| [Meva TP-P300](GUIDE.md#meva-tp-p300) | 80 mm continuous | 72 mm | Experimental, awaiting a hardware test |

Use gap labels with the Phomemo profiles. Choose **Printer → Meva TP-P300** for the portable Meva printer. Spool sets the print width automatically. All printers need Bluetooth Classic SPP. BLE-only models are unsupported.

Spool is an independent app. Neither Phomemo nor Meva sponsors or endorses it.

## Install and update

Open **SpoolMoi.apk** on your phone. Android may ask you to allow installs from your browser or file manager. Install future versions over the existing app to preserve your library.

Spool can check GitHub for updates and download them on unmetered connections. Choose **Install update** when you’re ready. Manage checks under **Printer → App updates**. Read the changes after installation or revisit them in **Printer → What’s New**. [How updates and privacy work](GUIDE.md#updates-and-privacy)

## Source code

[Browse the 1.11.0 source](https://github.com/EmotionChipMissing/Spool/tree/source-v1.11.0) · [Download the source ZIP](https://github.com/EmotionChipMissing/Spool/releases/download/v1.11.0/Spool-1.11.0-source.zip) · [Build instructions](BUILDING.md)

The [Moi app](app/) and [Android printer module](device/) are included with tests, fonts, templates and build tools. Use the named **Spool-1.11.0-source.zip** asset for this version. GitHub’s automatic archives for the original `v1.11.0` tag contain the guide and screenshots published with the APK.

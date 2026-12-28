# Using Spool 2

[Install or update](README.md#install-and-update) · [Move a Windows library](windows/README.md#upgrade-to-spool-2) · [Projects and backups](Spool2/PROJECTS.md#move-a-project-or-restore-a-library) · [فارسی](README.fa.md)

## Design your first label

1. Open **Printer** and choose your model. Match the shape, width across the roll, length along the feed and finish to the paper in the printer.
2. Open **Templates** and search for a design, or start a blank label. Edit the text and artwork. Paper textures only appear in the preview.
3. Save your design. Open **Print** and check the printer, label size, number of copies and monochrome preview. Start with one label.

[Paper settings](Spool2/verification/screens/new-label.png) · [Editor](Spool2/verification/screens/windows-editor.png) · [Layers and typography](Spool2/PROJECTS.md#edit-a-label) · [Calibration](Spool2/PROJECTS.md#calibrate-for-your-paper)

## Connect a printer

### Phomemo

Use gap labels with an M110, M120, M220 or M221. The M02 and M02S profiles use a continuous 53 mm roll. Choose the model in **Printer** and search for the device. An M220 may appear as **Q198**. Allow Bluetooth discovery when prompted. On Android this can require Nearby devices or, on older versions, location permission.

### Meva TP-P300

Load an 80 mm continuous thermal roll and select ESC/POS mode. Pair the device in Bluetooth settings, then choose **Meva TP-P300** in Spool. The printable width is 72 mm at 203 dpi. This profile has been tested with simulations only.

For Cat / Kitty over Bluetooth LE or Brother PT-P750W over Wi-Fi, see the [connection and paper requirements](Spool2/README.md#wireless-printers-in-20). **Sent** confirms the transfer. Check the physical output before starting a batch.

## RF and communications

Find **RF attenuator** in [RF & Comms](Spool2/tests/baselines/radio.png). Open **Batch print**, select the value field and enter `3 dB, 6 dB, 10 dB`. Keep numbering on. Check each label in the preview for matching drawer IDs and barcodes from F05 through F07.

[Resistor batches and component labels](Spool2/PROJECTS.md#try-a-resistor-batch) · [Recover drafts and reprint](Spool2/PROJECTS.md#recover-and-reprint)

## Earlier versions

[Android 1.x guide](https://github.com/EmotionChipMissing/Spool/blob/v1.14.1/GUIDE.md) · [Windows 1.x guide](https://github.com/EmotionChipMissing/Spool/blob/v1.14.4-windows/windows/README.md) · [Windows screenshots](https://github.com/EmotionChipMissing/Spool/tree/v1.14.4-windows/screenshots/1.14.0)

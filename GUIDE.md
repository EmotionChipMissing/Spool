# Using Spool 2

[Install or update](README.md#install-and-update) · [Move a Windows library](#upgrade-to-spool-2) · [Projects and backups](PROJECTS.md#move-a-project-or-restore-a-library) · [فارسی](README.fa.md)

## Design your first label

1. Open **Printer** and choose your model. Match the shape, width across the roll, length along the feed and finish to the paper in the printer.
2. Open **Templates** and search for a design, or start a blank label. Edit the text and artwork. Paper textures only appear in the preview.
3. Save your design. Open **Print** and check the printer, label size, number of copies and monochrome preview. Start with one label.

[Paper settings](verification/screens/new-label.png) · [Editor](verification/screens/windows-editor.png) · [Layers and typography](PROJECTS.md#edit-a-label) · [Calibration](PROJECTS.md#calibrate-for-your-paper)

## Explore Spool

- Try a resistor batch without printing. Open **Workshop → Resistor → Create label** on desktop or **Workshop → Resistors → Preview** on Android. The default 1 kΩ to 10 kΩ range creates 13 editable E12 labels. Use the arrows to check the values and bin numbers.
- Try [the bilingual project](tests/fixtures/workshop.spool) with **Project files → Open project or backup**. On Android, open **Saved** first. Restoring a library adds copies. Import any custom fonts on each device.
- Switch languages in **Printer → Language**. Use the moon or sun for the current theme and **Workshop → Appearance** for the accent and black background.
- On Windows and Linux, press **Ctrl+K**, type `proj` and press Enter to find project commands. Click to select the top visible, unlocked layer. **Alt + click** cycles through overlapping items. Drag inside the selection to move that item or drag the corner dot to resize it. **Alt + drag** bypasses snapping. Arrow keys move a layer one dot, or eight with **Shift**. Click empty space to clear the selection.

The [verification results](PARITY.md) distinguish simulations from hardware tests. The printer controls send real commands. On Windows, choose the correct model and paper before sending a RAW job to a local queue. A queue can accept a job even if the printer is offline.

## Connect a printer

### Phomemo

Use gap labels with an M110, M120, M220 or M221. The M02 and M02S profiles use a continuous 53 mm roll. Choose the model in **Printer** and search for the device. An M220 may appear as **Q198**. Allow Bluetooth discovery when prompted. On Android this can require Nearby devices or, on older versions, location permission.

### Meva TP-P300

Load an 80 mm continuous thermal roll and select ESC/POS mode. Pair the device in Bluetooth settings, then choose **Meva TP-P300** in Spool. The printable width is 72 mm at 203 dpi. This profile has been tested with simulations only.

### Wireless printers

The Cat / Kitty and Brother profiles are experimental. Check one printed label before starting a batch. Neither profile supports USB. The DYMO LabelWriter 320 is unsupported.

#### Cat / Kitty

Open **Printer → Cat / Kitty → Find Kitty printers**. Allow Bluetooth access and select the printer by its advertised name. Keep the app in the foreground. The profile uses Bluetooth LE and checks for a writable AE01 and a notification-capable AE02 on one service. It supports the 384-dot family in [NaitLee's model registry](https://github.com/NaitLee/Cat-Printer/blob/main/printer_lib/models.py). The names are GB01, GB02, GB03, GT01, MX05, MX06, MX08, MX09, MX10, MX11, MXTP, PD01, YT01, SC03h and _ZZ00, including suffixes. A cat-shaped case alone does not identify a protocol.

Use a 57 or 58 mm continuous roll. The head prints 48 mm across. Spool centers the design and shows the margins in the proof. Leave space for the 128-row tear-off feed. The GB03 start sequence and the five MX feed exceptions follow the [driver](https://github.com/NaitLee/Cat-Printer/blob/main/printer.py) and [command definitions](https://github.com/NaitLee/Cat-Printer/blob/main/printer_lib/commander.py). Spool implements the packet format independently in Moi.

#### Brother PT-P750W

Put both devices on the same trusted Wi-Fi network. Select **Printer → Brother PT-P750W**, choose the loaded TZe tape and enter the printer's private IPv4 address. **Check and select printer** probes TCP port 9100 without sending a label. A reachable port cannot identify the device or confirm the cassette. Verify the address before printing. The connection is unencrypted. Spool accepts 10.x.x.x, 172.16–31.x.x and 192.168.x.x addresses. There is no automatic network search.

Design horizontally. The tape width is the short side, and length runs along the feed. Spool offers 6, 9, 12, 18 and 24 mm TZe tapes and lengths of 30–150 mm. Normal 180 dpi raster mode reserves 2 mm at both ends and requests one full cut per copy. Only use standard cuttable TZe. Special tapes, heat-shrink tubes and 3.5 mm media are unsupported. See the [Brother raster reference](https://download.brother.com/welcome/docp100064/cv_pte550wp750wp710bt_eng_raster_102.pdf) §§2.3.5, 4 and 5.6. Older Spool versions may reject projects beyond their size limits.

**Sent** reports a completed transfer to the local transport. Inspect the physical label. After a disconnect or timeout check the paper before retrying.

## RF and communications

Find **RF attenuator** in [RF & Comms](tests/baselines/radio.png). Open **Batch print**, select the value field and enter `3 dB, 6 dB, 10 dB`. Keep numbering on. Check each label in the preview for matching drawer IDs and barcodes from F05 through F07.

[Resistor batches and component labels](PROJECTS.md#try-a-resistor-batch) · [Recover drafts and reprint](PROJECTS.md#recover-and-reprint)

## App updates

Android and Windows check for updates daily at startup. On Android, open **Printer → App updates** for a manual check. On Windows, use **Updates** in the sidebar. On unmetered connections Spool downloads the update and verifies it before installation. Android checks the package ID and signing certificate. Windows checks the publisher’s signed manifest and uses Windows PowerShell to verify and install the package, keeping the previous version for rollback. On Linux, Spool opens the releases page.

## Linux dependencies

The Linux package was built on Ubuntu 24.04. It needs the desktop libraries listed in [Moi's Linux guide](https://github.com/moi-meta/moi/blob/v2.12.0/docs/linux.md), plus libsoup 3, a file portal or Zenity for file selection, BlueZ for Bluetooth and GdkPixbuf for optional large-photo decoding.

## Upgrade to Spool 2

### Windows library migration

Already on Spool 2? Open **Updates** in the sidebar. If you have already upgraded via 1.14.2 or 1.14.3, use the same shortcut and update inside Spool 2. Only installations still using 1.x need the migration package.

If you use Windows 1.x with the built-in updater, save your work and close other copies of Spool. Choose **Updates → Check now**, download **1.14.4** and choose **Install and restart**. Keep the computer on while it copies the library. Your existing shortcut will open Spool 2.0.2. Open **Updates** in Spool 2 to install the latest version. The migration package includes the signed 2.0.2 runtime, so the library transfer can finish offline.

- Your designs, personal templates, images, imported font files and draft are copied locally once. For a new 2.x library the bridge also brings over language, appearance, model, guides and the choice to disable automatic updates.
- Your 1.x library stays in place. If you already used 2.0, its designs and preferences take priority. Your 1.x labels are added as copies, so projects you already imported manually may appear twice. If both versions have an open draft, find the older one as a separate design in **Saved**.
- Print history, paired destinations and calibration remain in 1.x. Check the printer, label size and preview before printing. There is no ongoing sync. To use the original editor, run `Spool.exe --legacy`.
- If migration fails, close any other copy, check free space and reopen `Spool.exe`. Keep both folders. The 2.x app is installed under `Spool 2` beside the original executable. If a 1.14.2 or 1.14.3 launcher already owns that folder, the new launcher uses `Spool 2.0.2` alongside it. When there was a previous 2.x store, the bridge retains it at `%APPDATA%\moi\SpoolNext\data.before-windows-v1`.
- Without an in-app updater, extract the entire [1.14.4 ZIP](https://github.com/EmotionChipMissing/Spool/releases/download/v1.14.4-windows/Spool-Windows-x64-signed.zip) into a new writable folder and run `Spool.exe` as the same Windows user. For a fresh install, use the [latest Windows version](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64.zip) and open `Spool.exe`.

[Back up or restore projects](PROJECTS.md#move-a-project-or-restore-a-library) · [Windows bridge source](https://github.com/EmotionChipMissing/Spool/tree/v1.14.4-windows/windows)

## Earlier versions

[Android 1.x guide](https://github.com/EmotionChipMissing/Spool/blob/v1.14.1/GUIDE.md) · [Windows 1.x guide](https://github.com/EmotionChipMissing/Spool/blob/v1.14.4-windows/windows/README.md) · [Windows screenshots](https://github.com/EmotionChipMissing/Spool/tree/v1.14.4-windows/screenshots/1.14.0)

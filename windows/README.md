# Spool for Windows · 1.14.4

## Upgrade to Spool 2

Already on Spool 2? Open **Updates** in the sidebar. If you have already upgraded via 1.14.2 or 1.14.3, use the same shortcut and update inside Spool 2. Only installations still using 1.x need the migration package.

If you use Windows 1.x with the built-in updater, save your work and close other copies of Spool. Choose **Updates → Check now**, download **1.14.4** and choose **Install and restart**. Keep the computer on while it copies the library. Your existing shortcut will open Spool 2.0.2. The signed 2.0.2 runtime is included, so the transfer can finish offline.

- Your designs, personal templates, images, imported font files and draft are copied locally once. For a new 2.x library the bridge also brings over language, appearance, model, guides and the choice to disable automatic updates.
- Your 1.x library stays in place. If you already used 2.0, its designs and preferences take priority. Your 1.x labels are added as copies, so projects you already imported manually may appear twice. If both versions have an open draft, find the older one as a separate design in **Saved**.
- Print history, paired destinations and calibration remain in 1.x. Check the printer, label size and preview before printing. There is no ongoing sync. To use the original editor, run `Spool.exe --legacy`.
- If migration fails, close any other copy, check free space and reopen `Spool.exe`. Keep both folders. The 2.x app is installed under `Spool 2` beside the original executable. If a 1.14.2 or 1.14.3 launcher already owns that folder, the new launcher uses `Spool 2.0.2` alongside it. When there was a previous 2.x store, the bridge retains it at `%APPDATA%\moi\SpoolNext\data.before-windows-v1`.
- Without an in-app updater, extract the entire [1.14.4 ZIP](https://github.com/EmotionChipMissing/Spool/releases/download/v1.14.4-windows/Spool-Windows-x64-signed.zip) into a new writable folder and run `Spool.exe` as the same Windows user. For a fresh install, use the [latest Windows version](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64.zip) and open `Spool.exe`.

## Using the 1.x editor

[Download the x64 ZIP](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64.zip) · [Read online with screenshots](https://github.com/EmotionChipMissing/Spool/blob/main/windows/README.md) · [Android guide](https://github.com/EmotionChipMissing/Spool/blob/main/GUIDE.md) · [Project format](https://github.com/EmotionChipMissing/Spool/blob/main/PROJECTS.md#file-format-for-developers)

**Try it without a printer.** Choose **Workshop → Resistor** in the sidebar. Leave E12 and the example values in place, then click **Create label**. Use the preview arrows to check the 13 drawer labels. Close the preview to return to the editor without printing.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-home.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-home.png" alt="Spool for Windows Home showing Workshop, Print history, Project files, search and featured templates" width="100%"></a>
</p>

Click a Windows screenshot to open it at full size.

| I want to… | Start here |
| --- | --- |
| Get started | [Install](#install-and-open-spool) · [Printer profiles](#printer-profiles) · [First label](#your-first-label) |
| Label parts | [Resistor series](#drawer-labels) · [Custom list](#use-your-own-list) · [ICs, batteries and QR codes](#components-and-datasheets) |
| Edit a design | [Layers](#layers-and-alignment) · [Spacing](#snap-and-distribute) · [Text and fonts](#text-and-fonts) · [Drawing](#drawing-tools) · [Images](#crop-and-tone) |
| Check output | [Preview and print](#preview-and-print) · [Calibration](#calibrate-your-printer) · [History](#print-history) |
| Manage work | [Drafts and backups](#projects-and-backups) · [Shortcuts](#keyboard-shortcuts) · [Language and appearance](#language) · [Updates](#app-updates) |

## Install and open Spool

Extract the entire ZIP into a folder, then open **Spool.exe**. Keep the **web** folder beside it. The app includes the .NET runtime and uses [Microsoft Edge WebView2 Runtime](https://developer.microsoft.com/microsoft-edge/webview2/). No administrator access, phone or cloud account is required.

The public **Spool-Windows-x64-signed.zip** includes an executable self-signed by **EmotionChipMissing**. Windows may show an untrusted publisher warning. [Verify the entire archive with GitHub](https://github.com/EmotionChipMissing/Spool/blob/main/windows/signing/README.md) before extracting it. You do not need to install a certificate.

## Your first label

1. **Connect.** Pair the printer in Windows Bluetooth settings and close other apps using it. In Spool, select **Printer**, check the model, choose a **Destination** and click **Apply**. Recognized names can change the selected model. For an M220 named Q198, choose **Bluetooth · M220 · Q198…** and use **Check connection** to read the paper mode without feeding a label.
2. **Choose a starting point.** Click **Create label** for blank paper or search the 145 templates. Press and hold a template or saved design for a larger preview, then click **Edit**. Use the sidebar collections to narrow the results.
3. **Set the paper.** **Height** follows the feed and **Length** runs across the roll. A drawer label that feeds 25 mm and measures 50 mm across uses **Height 25 × Length 50 mm**. Select the shape and paper color. You can reopen **Paper** in the editor. Choose **Transparent** to preview a clear label with a glossy edge. Zoom in to inspect the text and barcode. The reflection stays out of prints and PNGs.
4. **Edit.** Use the left panel to add text, images, codes, shapes, symbols and artwork. Click an object or its layer row. The right panel shows its settings. Drag the selection to move it and use the corner handle to resize.
5. **Save.** Press **Ctrl+S** and name the design. Check **Save as template** for a reusable starting point. Spool defaults to saving a copy when you open one of your templates. Press **Ctrl+P** to [preview the result](#preview-and-print).

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-printer.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-printer.png" alt="Printer setup with M220 selected, supported dimensions and destination selector" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-paper.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-paper.png" alt="New label dialog with feed height, across-roll length, shape and Rainbow stars paper" width="48%"></a>
</p>

## Printer profiles

Bluetooth printing was tested on a Phomemo M220 (Q198). Other profiles and Windows RAW queues are experimental. A compatible Bluetooth Classic serial service or RAW queue is required. BLE-only models and virtual PDF devices are unsupported. Avoid sending RAW jobs through an ordinary document printer.

| Model | Stock | Printable width | DPI |
| --- | --- | --- | --- |
| M220, M221 | Gap, 20–75 mm | 72 mm | 203 |
| M110, M120 | Gap, 20–50 mm | 48 mm | 203 |
| M02 | Continuous, 53 mm roll | 48 mm | 203 |
| M02S | Continuous, 53 mm roll | 48 mm design on a 576-dot head | 300 |
| Meva TP-P300 | Continuous, 80 mm roll | 72 mm | 203 |

The app accepts heights from 10 to 150 mm. Continuous rolls use a centered design area and manual tearing. The M02S narrow 15 and 25 mm rolls require a separate alignment method and are outside this release. For M220 first-label recovery, use the [Android procedure](https://github.com/EmotionChipMissing/Spool/blob/main/GUIDE.md#recover-a-blank-first-label). Windows supports [custom font files](#text-and-fonts) through the font picker.

## Drawer labels

Use **Workshop → Resistor** for a standard series. Use **Batch print** for a list of parts you already have.

1. Choose E12, E24, E48, E96 or E192. Enter the minimum and maximum in ohms. For 1 kΩ to 10 kΩ, use `1000` and `10000`.
2. Fill in the actual tolerance, power and package. Start **First bin** with a letter and two digits such as **A01**. Check the count. If the range exceeds 100 labels, use **Batch** to choose a group. Keep the same starting bin when you return for the next group.
3. Click **Create label**. A series with multiple values opens in print preview. For E12 in this range, the first label is **1 kΩ · A01** and the thirteenth is **10 kΩ · A13**.
4. Verify the paper and destination. **Print all** always starts at the beginning of the selected group, even when you are looking at the last preview.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-series.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-series.png" alt="E12 resistor generator with tolerance, power, package, starting bin and a total of 13 labels" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-batch.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-batch.png" alt="Print preview on label 13 of 13 with 10 kΩ, A13 and the editable value list" width="48%"></a>
</p>

### Use your own list

Open **Home → Batch print → Electronics → Resistor** or press **Ctrl+P** in the editor and select **Batch print**. Under **Field to change**, select the resistance value. Paste up to 100 entries, one per line.

```text
1 kΩ
2.2 kΩ
4.7 kΩ
10 kΩ
```

Leave **Number bins** on for A01 through A04. The first bin comes from the label. Choose a visible, unlocked text, barcode or QR layer to vary other kinds of content. Review each preview before sending. Keep a copy of the input list if you need to run it again later.

## Components and datasheets

- **Workshop → Integrated circuit** takes the part number, package, pins, manufacturer and function. For an NE555, enter **NE555**, **DIP**, **8**, **TI** and **Timer**.
- **Workshop → Battery** takes a cell name, chemistry, voltage, capacity and date. Replace the example values with the ratings on your cell. [See the battery form](https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-battery.png).
- Add an optional **Datasheet URL** to either form and click **Create label**. Spool adds an editable QR layer. To make a separate reference label, choose **Workshop → Datasheet QR**. Use **Drawing tools → Datasheet QR** to add a code to an existing design.

Spool encodes the address you paste without looking up the part. The example uses [TI’s NE555 datasheet](https://www.ti.com/lit/ds/symlink/ne555.pdf). Scan the on-screen code to check its destination. Keep a blank margin around the code and check one printed example before making a batch.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-ic-form-en.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-ic-form-en.png" alt="Integrated circuit form for an eight-pin TI NE555 timer with the datasheet address" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-ic-label-en.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-ic-label-en.png" alt="NE555 label in the Windows editor with its datasheet QR layer selected" width="48%"></a>
</p>

## Layers and alignment

Choose a layer on the canvas or in **Layers**. Drag an unlocked row to change the stacking order. **Lock** protects a layer from edits. **Hide** keeps it in the project while excluding it from the preview and print. Select its row and choose **Show** or **Unlock** to edit it again.

Under **Align to**, choose the label or a reference layer that should stay put. Use the six buttons for left, center, right, top, middle and bottom, or **Center both** to center on both axes at once. These controls move the whole box, including after rotation. The three alignment buttons beside **Bold** instead align text inside the box. Use **Position and size** for exact measurements in millimeters.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-layers.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-layers.png" alt="Dark Windows editor with the 10 kΩ layer selected, rulers above the label, and lock, visibility and alignment controls on the right" width="100%"></a>
</p>

### Snap and distribute

[Download the Serial header practice label](https://github.com/EmotionChipMissing/Spool/raw/refs/heads/main/examples/Serial-header.spool) and choose **Project files → Open project or backup**. The center text starts slightly to the left.

1. Open **Guides**, enable **Snap**, **Millimeter grid** and **Rulers**, then click **Apply**. These aids stay off the printed label.
2. Drag **GND** between **RX** and **TX**. The animated line shows the center. The two gap markers read **7 mm** when the spacing matches. Hold **Alt** while dragging to bypass snapping.
3. For automatic spacing, choose **Distribute** below the layer stack. Select at least three visible, unlocked layers and choose **Horizontal** or **Vertical**. If the objects cannot fit, move the outer two farther apart and try again.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-distribute.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-distribute.png" alt="Distribute dialog with RX, GND and TX checked for horizontal spacing" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-snap.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-snap.png" alt="GND centered between RX and TX with live equal-gap indicators, millimeter grid and rulers" width="48%"></a>
</p>

## Text and fonts

Open [Night Garden](https://github.com/EmotionChipMissing/Spool/raw/refs/heads/main/examples/Night-Garden-en.spool) through **Project files** and select **NIGHT GARDEN** in the stack. Click the font name to preview your words in each typeface. Search by name or style. **Import font** accepts a TTF or OTF up to 8 MiB. Imported fonts stay in Spool for this Windows account. Import the same font file on the other device before working on a shared design.

Open **Text layout**. Set **Upper arc** and try **141°** for the title. The scent and weight use a separate **Lower arc**. Adjust the angle to clear the illustration, then click **Apply**. [See the finished label](https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-editor-en.png).

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-fonts.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-fonts.png" alt="Choose a font with Import font and a list of live Night Garden samples" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-layout.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-layout.png" alt="Text layout showing the 141-degree upper arc on a round candle label" width="48%"></a>
</p>

For mixed text such as `مقاومت 10 kΩ`, set **Direction** for the line and **Digits** for the numeral style. Try **Right to left** and **فارسی**. Keep **Original** when part numbers must retain their exact digits. Check that the value and unit are in the right order.

For a narrow bin code like A01, make a tall text box and select **Vertical**. Turn on **White on black** to leave the characters in the paper color against a printed black band.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-mixed.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-mixed.png" alt="Mixed Persian and English text with Right to left direction and Persian digits" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-vertical.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-vertical.png" alt="A01 displayed vertically with White on black enabled in Text layout" width="48%"></a>
</p>

## Drawing tools

Click **Drawing tools** on the left, or press **Ctrl+K** and search for it. To change the stroke width or settings of an existing drawing, select its layer and click **Edit**.

- **Freehand** opens a drawing pad. Drag to draw, use **Undo** for the last stroke and click **Add** to place the drawing on its own layer.
- **Arrow** adds a pointer. Move, resize and rotate it to point at a feature.
- **Dimension** displays the line length in millimeters when the caption is empty. Set the width to 30 mm to reproduce the example. A typed caption stays fixed when you resize the line.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-drawing.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-drawing.png" alt="Drawing tools menu with Arrow, Dimension, Border, Table, Freehand and Datasheet QR" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-dimension.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-dimension.png" alt="A tape guide combining an arrow, freehand line and 30 mm dimension inside a double border" width="48%"></a>
</p>

### Tables and borders

Create a **Height 30 × Length 50 mm** label. Choose **Drawing tools → Table**, select three rows and three columns, and try a two-dot stroke. Use one line per row and a vertical bar between cells. Include the heading in the row count.

```text
Part|Value|Qty
A01|1 kΩ|20
A02|10 kΩ|30
```

Click **Apply**, then open **Drawing tools → Border**. Choose **Dashed**, **Dots**, **Double** or **Ornate**, choose a rectangular or round outline and adjust the stroke. Lock the border so it stays in place as you work.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-table.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-table.png" alt="Table editor with three columns, three rows and two-dot lines" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-border.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-border.png" alt="Preview of the parts table with a dashed rectangular border" width="48%"></a>
</p>

## Crop and tone

Select **Image** to load a PNG, JPEG or WebP up to 25 MB, or open the **Nidec UltraFlo** template. Select the picture and click **Crop & tone**.

1. Choose **Logo** for solid marks or lettering, **Photo** for tonal shading or **Ordered** for evenly patterned dots. Compare with **Original**. Adjust brightness, contrast and sharpness before changing printer darkness.
2. Select a **Rectangle**, **Rounded**, **Oval** or **Diamond** mask. Crop values are percentages of the original picture. To trim 5% from each edge, enter 5 for **Left** and **Top**, then 90 for **Width** and **Height**.
3. Click **Apply**, then press **Ctrl+P** to inspect fine lines and small numbers at the print size. In the example, a 40 mm design is centered on 50 mm square stock.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-crop.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-crop.png" alt="Logo finish, rounded mask and a centered 90 percent crop of a fan label" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-proof.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-proof.png" alt="Print preview with the smaller design centered on 50 mm square paper and Enlarge to fit off" width="48%"></a>
</p>

## Preview and print

Press **Ctrl+P**. Expand **Loaded paper** to match the actual stock without resizing the saved design. Leave **Enlarge to fit** off to keep a smaller label at its original size. Check **Darkness**, **Dither** and **Rotate 180°**. **Export PNG** saves the visible monochrome proof. Paper colors stay out of the printed dots and PNG.

Check **Destination** and start with one copy. Use **Single label** for up to 20 identical copies. Spool checks a batch before sending the first label. **Stop after this label** allows the current transfer to finish.

| Message | What it confirms |
| --- | --- |
| M220 replied | The Bluetooth printer answered after the transfer. |
| Transferred over Bluetooth | Spool sent the data over the Bluetooth connection. |
| Queued in Windows | The Windows spooler accepted the job. Check that the selected queue is online. |

If nothing comes out, check the device display, paper and selected destination before retrying. For a paired M220, make sure you selected its Bluetooth entry instead of an offline USB queue.

### Calibrate your printer

1. Set the paper finish in **Paper**. In **Print → Loaded paper**, verify the size and shape. Click **Calibrate printer** and check the printer model and stock at the top.
2. Select the destination. **Print one target** sends a real job and uses one label. Measure the cross against the center of the sticker.
3. Enter the correction in millimeters. Positive X moves right, positive Y moves down. If the cross lands 1 mm to the right and 0.5 mm above center, enter **X = −1** and **Y = 0.5**. Each axis allows up to 5 mm of correction in either direction.
4. Adjust darkness, click **Apply** and review the preview. Spool remembers corrections in this Windows profile by printer model, size, shape and paper finish. Two printers of the same model share those settings.

### Print history

Click **Print history** in the sidebar. Select **Reprint** beside a job to reopen its preview. Check the current printer, stock, values and count before confirming. History holds up to 24 recent transfers on this device. **Clear history** removes the entries.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-calibration.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-calibration.png" alt="Calibration dialog with the selected model, paper dimensions, target button and corrections" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-history.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-history.png" alt="Print history showing a simulated 13-label resistor batch and the Reprint button" width="48%"></a>
</p>

The history example used a simulated transfer. The calibration screen shows the settings before sending a target.

## Projects and backups

**Recover an interrupted draft.** Reopen Spool after an unexpected interruption. When **Draft recovered** appears, review the unfinished label and use **Ctrl+S** to keep it. Choosing **Discard** intentionally clears the draft.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-recovered.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-recovered.png" alt="Recovered 18650 battery label with the Draft recovered message at the bottom of the editor" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-commands.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-commands.png" alt="Ctrl+K on Home with Project files found by typing proj" width="48%"></a>
</p>

| What you need | What to do |
| --- | --- |
| One editable label | In the editor, click **Export .spool** and choose a file location. |
| All saved labels and templates | Save your changes, return Home and choose **Project files → Back up library**. You need at least one saved design. |
| A project from Android or another PC | Copy the file to this PC and choose **Project files → Open project or backup**. A single project opens for editing. Press **Ctrl+S** to keep it. |
| A library from another device | Open the backup the same way, check the count and choose **Restore library**. Spool adds copies and leaves existing designs intact. Restoring twice adds duplicates. |

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-projects.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-projects.png" alt="Project files with Open project or backup and Back up library" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-restore.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-restore.png" alt="Restore library confirmation showing two saved designs to add as copies" width="48%"></a>
</p>

Projects carry images and editable layers. Import custom fonts separately using the same font files. A backup excludes drafts, history, calibration and printer preferences. Files are limited to 64 MiB with up to 500 designs in a library, subject to available space. Saved designs, images and preferences live under `%LOCALAPPDATA%\Spool\Desktop`. Keep a private backup elsewhere before clearing these data or changing computers.

## Keyboard shortcuts

| Shortcut | Action |
| --- | --- |
| Ctrl+K | Search commands and press Enter to run the first match. Home offers Workshop, history and projects. The editor offers drawing, guides, distribution and export. |
| Ctrl+F | Focus the search box on Home, Templates or Saved. |
| Ctrl+S · Ctrl+P | Save a design or open print preview. |
| Ctrl+D | Duplicate the selected layer. |
| Ctrl+Z · Ctrl+Y | Undo or redo a change. |
| Arrow keys · Shift+Arrow | Move by 0.125 mm or 1 mm. Click out of the text field first. |
| Alt+drag | Move without snapping. |
| Esc | Deselect a layer, then leave the editor. |

## Language

Choose **فارسی** in the sidebar to switch to a right-to-left interface. Design text stays as entered. Use the moon or sun for a circular theme change. The **Appearance** button beside it offers Iris, Ocean, Rose and Forest accents and **AMOLED black** for dark mode. Click **Apply** to keep your choices. Search results move into place as you type. Windows reduced motion turns off the theme and search animations.

<p align="center">
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-appearance.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-appearance.png" alt="Appearance dialog with accent selection and AMOLED black in dark mode" width="48%"></a>
  <a href="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-persian.png"><img src="https://raw.githubusercontent.com/EmotionChipMissing/Spool/main/screenshots/1.14.0/windows-persian.png" alt="Persian Windows Home with the navigation sidebar on the right" width="48%"></a>
</p>

برای تغییر زبان، در ستون کناری «فارسی» را انتخاب کنید. از بخش چاپگر، مدل و مقصد چاپ را مشخص کنید. ارتفاع در جهت حرکت کاغذ و طول در راستای عرض رول است. پیش از چاپ گروهی، ابتدا یک نمونه چاپ کنید.

## App updates

If you use 1.12.2, close Spool, extract this version to a new folder you can write to, and open **Spool.exe**. Your library stays in your Windows profile.

- Open **Updates → Check now** to check manually. Spool checks GitHub daily by default and downloads on connections Windows identifies as unmetered. Both options have switches.
- Choose **Later** to keep working or **Install and restart** to apply a verified update. Keep other copies of Spool closed. Automatic prompts wait until you’re on Home, away from printing and editing.
- **What’s new** appears after an update. Reopen it from **Updates**. If your folder is read-only, extract a [fresh ZIP](https://github.com/EmotionChipMissing/Spool/releases) into a writable folder.

Checks and downloads send ordinary network information such as your IP address to GitHub and its download servers. Labels, photos, batch lists and printer details stay local. The app verifies the publisher’s signed update record, version, ZIP size and SHA-256 before installation. Windows trust settings are unchanged.

برای بررسی دستی نسخهٔ جدید، در نوار کناری **به‌روزرسانی ← بررسی اکنون** را انتخاب کنید. اگر اینترنت بدون محدودیت باشد، نسخهٔ جدید به‌صورت خودکار دانلود می‌شود. برای نصب روی **نصب و راه‌اندازی دوباره** بزنید یا با انتخاب **بعداً** به کارتان ادامه دهید.

## License and credits

Spool’s original source code is available under the [MIT License](https://github.com/EmotionChipMissing/Spool/blob/main/LICENSE). The ZIP includes a copy of the license. Third-party components, fonts and product imagery retain their own terms.

The profile implementations follow the [Phomemo raster protocol and drivers](https://github.com/vivier/phomemo-tools), the [M02S implementation](https://github.com/theacodes/phomemo_m02s) and [Spool for Android](https://github.com/EmotionChipMissing/Spool). Stock previews use [Phomemo product imagery](https://phomemo.com/products/square-colorful-50-x-50mm-sticker-label-for-m110-m120-m200-m220-m221). Fonts and licenses are in `web/content/fonts`. The included GSAP, JsBarcode, QR Code Generator, Lucide, WebView2 and .NET notices are in `web/vendor`.

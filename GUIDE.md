# Spool for Android · 1.14.1

[Download the signed APK](https://github.com/EmotionChipMissing/Spool/releases/latest/download/SpoolMoi.apk) · [Supported printers](README.md#printer-support) · [Windows guide](windows/README.md) · [Project format](PROJECTS.md#file-format-for-developers)

**Try it without a printer.** Open **Workshop → Resistor**, leave the example values in place and tap **Preview**. Choose the 13-label group and use the arrows to check the first and last drawers. You can close the preview without sending anything.

<p align="center">
  <a href="screenshots/1.14.0/pixel-home.png"><img src="screenshots/1.14.0/pixel-home.png" alt="Spool Home on the Pixel 3 XL with Create, Workshop and Print history" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-workshop.png"><img src="screenshots/1.14.0/pixel-workshop.png" alt="Workshop with four label generators, project files, calibration and appearance" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-new.png"><img src="screenshots/1.14.0/pixel-new.png" alt="Blank label with paper colors, shape and measurement presets" width="31%"></a>
</p>

Tap a screenshot to see it full size. The Android examples were captured on a Pixel 3 XL.

| I want to… | Start here |
| --- | --- |
| Set up a roll | [Connect](#connect-your-printer) · [Dimensions](#read-the-dimensions) · [Calibrate](#calibrate-your-printer) |
| Label parts | [Resistor series](#generate-a-resistor-series) · [ICs, batteries and QR codes](#components-and-datasheets) · [My own list](#batch-print-resistor-drawers) |
| Edit a design | [Layers](#design-and-save) · [Spacing](#snap-and-distribute) · [Text](#text-layout) · [Drawing](#drawing-tools) · [Images](#crop-and-tone) |
| Keep or reuse work | [Recover a draft](#recover-a-draft) · [Projects and backups](#projects-and-backups) · [Reprint and widget](#print-history-and-home-screen-widget) |
| Personalize Spool | [Appearance](#switch-themes) · [Persian](#use-spool-in-persian) · [Updates](#updates-and-privacy) |

## Connect your printer

Turn on Bluetooth and disconnect other printing apps. To change brands or profiles, first disconnect the current printer in Spool.

### Phomemo

1. For the M110, M120, M220 or M221, load gap labels and use Gap mode. For an M02 or M02S, use a 53 mm continuous roll. The narrow M02S rolls and other variants such as M02 Pro are unsupported.
2. Open **Printer → Phomemo**, select your model and tap **Find printer**. Grant Nearby devices access when Android asks. Older Android versions may ask for location permission for Bluetooth discovery.
3. Choose your printer. An M220 may appear as Q198. Confirm that the model and roll match your printer.
4. Under **Loaded paper**, choose the shape, size and stock. Spool checks the size against your printer profile. Check the physical roll specifications as well.

### Meva TP-P300

This experimental profile uses the [Meva TP-P300 specifications](https://maad.center/product/چاپگر-فیش-میوا-meva-مدل-tp-p300/) and the quick guide in the manufacturer’s [TP-P300 download](https://maad.center/services/#Driver). The app has been tested with simulated print jobs. A physical printer test is still needed.

1. Load a continuous 80 mm thermal roll with an outside diameter up to 40 mm. Use ESC/POS mode.
2. Pair **MEVA TP-P300** in Android’s Bluetooth settings. In Spool, tap **Printer → Meva TP-P300 → Find printer**. Grant Bluetooth access when asked.
3. Choose your device and confirm the model. Spool recognizes the TP-P300 name and sets the printable width to 72 mm at 203 dpi. For a renamed printer, select the preset manually before pairing and check the device name.
4. Choose **Design area** and print a short sample. Use the printer’s Feed button if needed, then tear the paper by hand. Check the sample before sending a batch.

This profile uses Bluetooth Classic SPP and ESC/POS raster printing (GS v 0). Spool centers smaller designs on the continuous roll. Round designs are circular artwork. Gap alignment, cutting and printer configuration are unavailable in this profile.

<p dir="rtl" lang="fa">در اندروید با MEVA TP-P300 جفت شوید. در بخش <b>چاپگر ← میوا TP-P300</b> روی «جستجوی چاپگر» بزنید و دستگاه را انتخاب کنید. عرض چاپ به‌صورت خودکار تنظیم می‌شود. از رول پیوستهٔ ۸۰ میلی‌متری استفاده کنید و پیش از چاپ گروهی یک نمونه چاپ کنید.</p>

### Read the dimensions

**Height ↕** follows the paper feed. **Length ↔** runs across the roll. A resistor label that feeds 25 mm and measures 50 mm across reads **Height 25 × Length 50 mm**. The first field changes the height. Round labels use one diameter.

<p dir="rtl" lang="fa"><b>ارتفاع ↕</b> در جهت حرکت کاغذ و <b>طول ↔</b> در راستای عرض رول است. برای مثال، برچسب مقاومت <b>۲۵ میلی‌متر ارتفاع و ۵۰ میلی‌متر طول</b> دارد. برای برچسب گرد فقط قطر را وارد کنید.</p>

Spool accepts heights of 10–150 mm. The [roll width](README.md#printer-support) sets the allowed length for your printer.

In **Printer → Loaded paper**, tap the roll, select a preset or enter both dimensions, then tap **Use this roll**. Choose the paper finish that matches the roll. Choose **Transparent** for a clear center and a glossy edge that follows the label shape. The dots behind the label help you position artwork. Only the dark parts of the design print.

<p align="center">
  <a href="screenshots/1.14.0/pixel-printer.png"><img src="screenshots/1.14.0/pixel-printer.png" alt="M220 profile with model buttons, paper limits and Find printer" width="38%"></a>
  <a href="screenshots/1.14.0/pixel-loaded-roll.png"><img src="screenshots/1.14.0/pixel-loaded-roll.png" alt="Loaded roll set to 50 mm square Rainbow stars with Use this roll" width="38%"></a>
</p>

## Design and save

1. Tap **Create** for a blank label, or browse **Templates**. Press and hold a template or saved design for a larger preview. Tap **Edit** to open it. Search by name, value or part number.
2. Tap the paper and size above the canvas to change the design. Tap a tool below the canvas to insert text, an image, a QR code, a barcode, a symbol or a shape. In **Symbols**, switch to **Art** for decorative artwork.
3. Tap a layer to select it. Drag to move it, pull the corner to resize it and double-tap text to edit. **Adjust** can move an object in 0.125 mm steps. Tap a blank area to bring back the insertion tools.
4. Tap **Save**, name the design and choose **Label** or **Template**. Opening a saved template creates a copy. To manage the original, tap the three dots under **Saved**.

<p align="center">
  <a href="screenshots/1.14.0/pixel-peek.png"><img src="screenshots/1.14.0/pixel-peek.png" alt="Long-press preview of the Nidec UltraFlo template with Edit" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-save.png"><img src="screenshots/1.14.0/pixel-save.png" alt="Save design sheet with Label and Template choices for NE555" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-saved.png"><img src="screenshots/1.14.0/pixel-saved.png" alt="Saved tab with the NE555 example and its three-dot menu" width="31%"></a>
</p>

### Lock, hide and reorder layers

Open **Tools → Layers** when the object you need is behind another one. Hold and drag an unlocked row to change the stacking order. Tap a row to see its tools.

- **Lock** keeps the layer in place and visible. A diamond marks a locked layer.
- **Hide** leaves the layer in the project and omits it from the preview and print. Select it from **Tools → Layers** to **Show** it again.
- Choose **Unlock** or **Show** if the editing controls you expect are missing.

<p align="center">
  <a href="screenshots/1.14.0/pixel-layers.png"><img src="screenshots/1.14.0/pixel-layers.png" alt="Night Garden layer stack with diamonds beside the two stars and the border" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-tools.png"><img src="screenshots/1.14.0/pixel-tools.png" alt="Text layer tools with Text layout, Custom fonts, Lock and Hide" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-align.png"><img src="screenshots/1.14.0/pixel-align.png" alt="Align to Label with Center and Middle selected for GND" width="31%"></a>
</p>

## Align layers

Select the layer you want to move and tap **Align**. The first row places its box at the left, center or right. The second row places it at the top, middle or bottom. **Center both** moves it along both axes in one undo step. Text alignment in **Edit** still controls the words inside the box.

To line up two objects, tap **Align to**, select the layer that should stay put and choose an edge. For example, select a caption, choose the barcode as your reference and tap **Center** to put them on the same vertical line. Choose **Label** to return to the edges of the paper. On a round label, Spool calculates the available space at the corners of the layer. If the box cannot fit, try centering it or reducing its size.

Tap **Done** to return to the rest of the tools. You can undo and redo moves while the alignment controls are open.

### Snap and distribute

[Download the Serial header practice label](https://github.com/EmotionChipMissing/Spool/raw/refs/heads/main/examples/Serial-header.spool) and open it through **Saved → Project files → Open project or backup**. The middle text starts slightly off center.

1. Open **Tools → Guides**. Enable **Snap**, **Millimeter grid** and **Rulers**, then tap **Apply**. These guides stay off the printed label.
2. Drag **GND** toward the center. The alignment line appears as the boxes line up. Release when both gap indicators read **7.00**. Turn off **Snap** if you need to move freely.
3. For automatic spacing, open **Tools → Distribute**. Leave RX, GND and TX checked and tap **Horizontal**. Use **Vertical** for a column. Select at least three visible, unlocked objects. Move the outer two farther apart if the boxes overlap.

<p align="center">
  <a href="screenshots/1.14.0/pixel-guides.png"><img src="screenshots/1.14.0/pixel-guides.png" alt="Snap, Millimeter grid and Rulers enabled for the Serial header label" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-snap.png"><img src="screenshots/1.14.0/pixel-snap.png" alt="GND being dragged along the center guide with equal 7 mm gaps on both sides" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-distribute.png"><img src="screenshots/1.14.0/pixel-distribute.png" alt="RX, GND and TX selected in Distribute with Horizontal and Vertical buttons" width="31%"></a>
</p>

## Choose a font

Type a few words, then tap **Font**. To change an existing text layer, select it and tap **Edit → Font**. Each row previews your words in that typeface. If the text box is empty, the picker shows “Black Rose 07”.

Browse [10 Persian print samples](screenshots/persian-fonts.png) and [34 other font samples](screenshots/font-guide.png). Tap the down arrow for the complete list of styles. You can also search by name or try a keyword like mono, pixel or comic.

To use a Persian font, choose **Farsi** or start typing in Persian. The list narrows to compatible fonts. Try Vazirmatn for a small parts drawer or IranNastaliq for a decorative label. The **IRANSans** shortcut lets you supply your own copy of that font.

Tap a sample to return to your text. Choose **Add to label** or **Apply changes** to keep it. For small labels, check the print preview to see how fine strokes and numbers fit.

To import a typeface, tap **+ Font** in the picker or select an unlocked text layer and open **Tools → Custom fonts**. Tap **Import font** and pick a TTF or OTF file up to 8 MiB. Spool keeps the font on this phone. Import the same file on each device that opens the project.

### Text layout

Open the [Night Garden project](https://github.com/EmotionChipMissing/Spool/raw/refs/heads/main/examples/Night-Garden-en.spool). Choose **Tools → Layers → NIGHT GARDEN → Text layout**. Set **Upper arc** and try **141°**. The second text layer uses **Lower arc** for the scent and weight. Adjust each angle until the letters clear the artwork, then tap **Apply**.

- Use **Vertical** for a narrow drawer code. **White on black** leaves the letters in the paper color inside a dark band.
- For mixed text such as `مقاومت 10 kΩ`, try **Direction → Right to left**. **Digits** separately controls whether numbers stay as typed or use English or Persian numerals. Check the positions of units and part numbers in the preview.

<p align="center">
  <a href="screenshots/1.14.0/pixel-layout.png"><img src="screenshots/1.14.0/pixel-layout.png" alt="Upper arc at 141 degrees with Direction, Digits and White on black controls" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-fonts.png"><img src="screenshots/1.14.0/pixel-fonts.png" alt="Custom fonts sheet with Import font and a preview of the selected words" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-garden-en.png"><img src="screenshots/1.14.0/pixel-garden-en.png" alt="Night Garden with a curved heading and lower caption around a moth" width="31%"></a>
</p>

## Drawing tools

Tap **Tools → Drawing tools** and choose a tool. To change one later, select its layer and use **Tools → Edit**.

| Tool | How to use it |
| --- | --- |
| Freehand | Draw with a finger. **Undo** removes the last stroke. Choose a stroke width in dots and tap **Add**. |
| Arrow | Set the stroke, tap **Apply**, then position the arrow and use **Turn** to change its direction. |
| Dimension | Leave the caption blank to show the line length in mm. Enter a caption to keep a fixed annotation when resizing. |
| Border | Pick **Dashed**, **Dots**, **Double** or **Ornate**, choose a rectangular or round outline and adjust the stroke. |
| Table | Set the row and column counts. Use one line per row and a vertical bar between cells. Include the heading in the row count. |
| Datasheet QR | Paste a complete web address to add a QR layer to the current label. |

For a parts count, create a **Height 30 × Length 50 mm** label. Add a table with three rows, three columns and a two-dot stroke. Use the sample below, tap **Apply**, then add a dashed rectangular border.

```text
Part|Value|Qty
A01|1 kΩ|20
A02|10 kΩ|30
```

<p align="center">
  <a href="screenshots/1.14.0/pixel-drawing.png"><img src="screenshots/1.14.0/pixel-drawing.png" alt="Drawing tools sheet on a blank 30 by 50 mm label" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-table.png"><img src="screenshots/1.14.0/pixel-table.png" alt="Three-row table with pipe-separated values and a two-dot stroke" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-dashed.png"><img src="screenshots/1.14.0/pixel-dashed.png" alt="Table framed with a dashed rectangular border in the live preview" width="31%"></a>
</p>

## Crop and tone

Select an image and tap **Tools → Crop & tone**. The small preview stays visible as you scroll.

1. Choose **Logo** for solid marks or lettering, **Photo** for shading, or **Ordered** for a regular dot pattern. Choose **Original** to compare. Fine-tune brightness, contrast and sharpness before changing printer darkness.
2. Scroll down to **Mask** and choose **Rectangle**, **Rounded**, **Oval** or **Diamond**. Crop values are percentages of the original picture. To trim 5% from each edge, set **Left** and **Top** to 5 and **Width** and **Height** to 90.
3. Tap **Apply**, then **Print**. Check fine lines and small numbers at the actual print size. In this example a 40 mm design stays centered on 50 mm square stock.

<p align="center">
  <a href="screenshots/1.14.0/pixel-tone.png"><img src="screenshots/1.14.0/pixel-tone.png" alt="Logo finish with contrast at 15 and sharpness at 8" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-cropped.png"><img src="screenshots/1.14.0/pixel-cropped.png" alt="Rounded mask and a centered 90 percent crop of the Nidec image" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-photo-proof.png"><img src="screenshots/1.14.0/pixel-photo-proof.png" alt="Print preview of the 40 mm design centered on Rainbow stars paper with enlargement off" width="31%"></a>
</p>

## Generate a resistor series

1. Open **Home → Workshop → Resistor**. Pick E12, E24, E48, E96 or E192. Enter the minimum and maximum in ohms. For 1 kΩ to 10 kΩ, enter `1000` and `10000`.
2. Fill in the tolerance, power and package to match your parts. Start the bin code with a letter and two digits, such as **A01**.
3. Tap **Preview** and select the range. E12 gives 13 labels including both endpoints. Larger series split into groups of up to 100. Return to the generator with the same starting bin and choose the next group when ready.
4. Check the paper and the last preview. In this example **A13** should read **10 kΩ**. **Print all** starts at the first label of the selected group.

<p align="center">
  <a href="screenshots/1.14.0/pixel-workshop-en.png"><img src="screenshots/1.14.0/pixel-workshop-en.png" alt="E12 resistor generator showing the 1000 to 10000 ohm range and starting bin A01" width="38%"></a>
  <a href="screenshots/1.14.0/pixel-batch-en.png"><img src="screenshots/1.14.0/pixel-batch-en.png" alt="Thirteenth resistor in the generated series with A13 and 10 kΩ" width="38%"></a>
</p>

## Components and datasheets

Choose a generator under **Home → Workshop**. Tap **Create label** to edit the result before saving or printing.

- **Integrated circuit** takes a part number, manufacturer, package, pin count and function. Try **NE555**, **TI**, **DIP**, **8** and **Timer**.
- **Battery** takes a cell name, chemistry, voltage, capacity and date. Replace the sample ratings with the markings on your cell.
- **Datasheet QR** makes a separate reference label. For a QR on the IC or battery label itself, fill in its optional **Datasheet URL** instead. Spool encodes the address you enter. It does not search for a part or upload the document.

The example uses [TI’s NE555 datasheet](https://www.ti.com/lit/ds/symlink/ne555.pdf). Scan the on-screen code to check the destination. If you shrink it, keep a blank margin around it and check one printed sample before a batch.

<p align="center">
  <a href="screenshots/1.14.0/pixel-ic.png"><img src="screenshots/1.14.0/pixel-ic.png" alt="Integrated circuit form for a TI NE555 timer with a datasheet URL" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-ic-label.png"><img src="screenshots/1.14.0/pixel-ic-label.png" alt="Generated NE555 label with a separate scannable datasheet QR code" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-battery.png"><img src="screenshots/1.14.0/pixel-battery.png" alt="Battery form with cell type, chemistry, voltage, capacity and date" width="31%"></a>
</p>

## Batch print resistor drawers

1. Choose **Templates → Electronics → Resistor** and adjust the fixed details such as tolerance and wattage.
2. Choose **Print → Batch print**. Select the resistance field.
3. Enter one value per line, including units, or paste a list such as `1 kΩ, 2.2 kΩ, 4.7 kΩ, 10 kΩ`.
4. Leave **Number bins from A01** enabled for A01, A02 and so on. Edit the initial bin code on the label before starting if you want a different starting point.
5. Check each label with the preview arrows. **Print all** sends the entire list in order, even when previewing another entry. A batch is temporary. Editing the design clears the list.

Use this route for **up to 100 values of your choice**. **Field to change** can also target a text, QR or barcode layer. For identical labels, remove the batch and choose **Copies** in preview instead.

## RF and communications

Open **Templates → RF** or choose **RF & Comms** on Home. [See the 30 label previews](screenshots/rf-comms.png). The three pages group antennas and cables, RF bench parts, and radio and data links. Search for `RG58`, `LPF`, `RJ45` or `433 MHz`. Change the example values to match your equipment.

To label attenuator drawers, choose **RF attenuator** on page two. Choose **Print → Batch print**, enter `3 dB, 6 dB, 10 dB` and check the previews. With numbering enabled, the printed IDs and matching barcodes advance together from F05 to F07. To replace a graphic, select it and tap **Edit**. You can also add any of the 24 new symbols from **Symbols → RF parts** or **Radio links**.

<p dir="rtl" lang="fa">از بخش <b>قالب‌ها ← رادیو</b> یکی از ۳۰ طرح را انتخاب کنید. صفحهٔ اول برای آنتن و کابل، صفحهٔ دوم برای قطعات رادیویی و صفحهٔ سوم برای تجهیزات ارتباطی است. برای تغییر نماد روی آن بزنید و «ویرایش» را انتخاب کنید.</p>

## Preview and print

Tap **Print** in the editor to review the label. Confirm the printer, loaded paper, shape and dimensions. A smaller design stays centered at its physical size unless you choose **Enlarge to fit**. Adjust **Darkness**, **Dither photos** or **Rotate 180°** and review small-text warnings. The download icon exports a PNG. Choose [Export .spool](#projects-and-backups) if you need to edit layers again.

Start with one copy. You can send up to 20 identical copies. **Sent** confirms that Spool transmitted the job. If nothing comes out, check the printer display and paper before trying again. Cancel stops the remaining labels after the current transmission.

### Calibrate your printer

1. Select the correct printer model, size, shape and paper finish. Open **Home → Workshop → Calibrate printer** and check the dimensions at the top.
2. **Create test label** opens the target in the editor. You can inspect it without using paper. To measure a correction, open **Print** and send **one** copy to the printer.
3. Compare the printed cross with the center of the sticker. If it lands 1 mm to the right and 0.5 mm above center, enter **X = −1** and **Y = 0.5**. Positive X moves right and positive Y moves down. Each axis allows up to 5 mm of correction in either direction.
4. Return to **Calibrate printer** from Workshop or the print preview, enter the corrections, adjust darkness and tap **Apply**. The settings stay on this phone for the selected printer model and paper combination. Two printers of the same model share them.

<p align="center">
  <a href="screenshots/1.14.0/pixel-calibrate.png"><img src="screenshots/1.14.0/pixel-calibrate.png" alt="M220 calibration for 50 mm square stock with X, Y and Darkness fields" width="38%"></a>
  <a href="screenshots/1.14.0/pixel-target.png"><img src="screenshots/1.14.0/pixel-target.png" alt="Unprinted calibration design with a center cross, dashed border and thin test bars" width="38%"></a>
</p>

## Recover a blank first label

On a connected M220 in Gap mode, open **Printer → Recover first label**. Wait for the app to confirm Continuous mode before opening the lid. Reposition the blank label by hand, close the lid and restore Gap mode in Spool. Measure any paper already past the print head and adjust **Already fed**. This feature does not reverse the motor. Restore Gap before printing, reconnecting to the same printer if necessary.

## Recover a draft

If Spool closes unexpectedly, reopen it. **Draft recovered** brings back the last unfinished design, including text that was being entered. Inspect the changes and tap **Save**. **Discard changes** intentionally clears the draft. Save before starting another job.

## Projects and backups

| What you need | What to do |
| --- | --- |
| One editable label | In the editor, tap **Tools → Export .spool** and choose a file location. |
| A backup of all saved labels and templates | Save your changes, then tap **Saved → Project files → Back up library**. The backup button appears when you have saved designs. |
| A project from Windows or another phone | Transfer the file, then choose **Saved → Project files → Open project or backup**. A single label opens in the editor. Tap **Save** to keep it. |
| A library from another device | Open the backup the same way, check the design count and tap **Restore library**. Spool adds copies and keeps existing designs. Restoring twice adds duplicates. |

**Workshop → Project files** opens the same controls. Try [Night Garden in English](https://github.com/EmotionChipMissing/Spool/raw/refs/heads/main/examples/Night-Garden-en.spool) or [باغ شب in Persian](https://github.com/EmotionChipMissing/Spool/raw/refs/heads/main/examples/Night-Garden-fa.spool).

<p align="center">
  <a href="screenshots/1.14.0/pixel-recovered.png"><img src="screenshots/1.14.0/pixel-recovered.png" alt="Draft recovered message after reopening a battery label on the Pixel" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-export.png"><img src="screenshots/1.14.0/pixel-export.png" alt="Export .spool in the Tools menu for an individual project" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-backup.png"><img src="screenshots/1.14.0/pixel-backup.png" alt="Project files with Open project or backup and Back up library under Saved" width="31%"></a>
</p>

Project files carry images and editable layers. Import custom fonts separately using the same font files. Backups exclude drafts, print history, printer settings and calibration. The file limit is 64 MiB with up to 500 designs in a library, subject to available space. Keep a private copy outside app storage before clearing storage, uninstalling or changing phones.

## Print history and home screen widget

Open **Home → Print history** to see up to 24 recent transfers on this phone. Choose **Reprint** beside a job, review the stock, printer, values and count, then confirm printing. If the printer model changed or the previous job used a partial label, Spool takes you to the editor to review the setup first.

To add a shortcut, press and hold an empty spot on the Android home screen, choose **Widgets**, then add **Spool**. Tapping the widget opens the most recent job for review. It never sends a label by itself. After a transfer, use **Print history → Choose widget label** to pin an entry. When it drops out of history the widget falls back to the latest job. **Clear history** also clears the pin.

## Switch themes

On **Home**, tap the moon beside the printer button for dark mode or the sun for light mode. You can also switch in **Templates** and **Saved**. Open **Workshop → Appearance** to select Iris, Ocean, Rose or Forest, or turn on **AMOLED black** for dark mode. Tap **Apply**. Spool remembers your choices.

<p align="center">
  <a href="screenshots/1.14.0/pixel-home-dark.png"><img src="screenshots/1.14.0/pixel-home-dark.png" alt="Dark Home with a sun icon next to the M220 printer button" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-appearance.png"><img src="screenshots/1.14.0/pixel-appearance.png" alt="Appearance controls for accent color and AMOLED black" width="31%"></a>
  <a href="screenshots/1.14.0/pixel-home-fa.png"><img src="screenshots/1.14.0/pixel-home-fa.png" alt="Right-to-left Persian Home in dark mode" width="31%"></a>
</p>

## Use Spool in Persian

Tap **Printer → Language · فارسی**. Spool remembers your preference. To return to English, open **چاپگر** and tap the language button. Text you put on a label stays as you wrote it.

<p dir="rtl" lang="fa">برای فارسی کردن برنامه، در بخش <b>Printer</b> روی دکمهٔ زبان بزنید. برای انتخاب قلم فارسی، <b>متن ← قلم ← فارسی</b> را باز کنید. می‌توانید اندازه‌ها را با رقم‌های فارسی یا انگلیسی وارد کنید.</p>

[See the Persian guide overview](README.fa.md) · [Try the bilingual practice label](tests/fixtures/workshop.spool)

## Updates and privacy

### What’s New

After you install an update, Spool shows the changes the next time you open the app. Tap **Got it** to dismiss the notes. You can reopen them under **Printer → What’s New** at any time, even offline. On a fresh install, the notes are available there without a pop-up.

[See the 1.14.0 release notes on the Pixel](screenshots/1.14.0/pixel-news.png)

### Check for updates

Editing, saving and printing work offline. With **Automatic updates** enabled, opening or resuming Spool checks the latest stable release on GitHub about once a day. An unmetered connection allows automatic download. On a metered connection choose **Download and install** to use data. Choose **Later** to defer installation. To check manually or turn automatic checks off, scroll to **Printer → App updates**.

Spool checks the release digest, package name, version and signing certificate. Tap **Install update** to proceed. If Android asks, allow installs from Spool, return to the app and confirm any system prompt. Reopen Spool after the update. If installation is blocked you can download the signed APK above and install it over the existing app.

Update requests go to GitHub and its release download servers, which receive normal network information such as your IP address. Spool does not upload your designs, photos, batch lists, printer identifiers or Bluetooth addresses for updates. No GitHub login is needed.

**Package**  `studio.spool.moi`

**Signing certificate SHA-256**  `a341b7a322daa306998825361ac8b672f0141a2070cb72a8418941b300cfbf7c`

## Credits

The original Spool code is available under the [MIT License](LICENSE). Third-party software, fonts, product art and trademarks retain separate terms. The [Windows vendor directory](windows/web/vendor/) includes the notices for the desktop runtime, animation, icon and barcode libraries.

The stock previews use portions of [Phomemo’s label imagery](https://phomemo.com/products/square-colorful-50-x-50mm-sticker-label-for-m110-m120-m200-m220-m221). Product names and marks belong to their owners. Spool uses Moi, Moi Icons, ZXing and typefaces from [Google Fonts](https://github.com/google/fonts), [Saber Rastikerdar](https://github.com/rastikerdar) and the [IranNastaliq project](https://github.com/farsi-fonts/fonts-irannastaliq). The APK includes third-party notices and font licenses.

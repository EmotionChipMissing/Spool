# Spool for Android

[Download the latest signed APK](https://github.com/EmotionChipMissing/Spool/releases/latest/download/SpoolMoi.apk) · [Supported printers](README.md#printer-support) · [Windows guide](windows/README.md)

See the [workshop guide](PROJECTS.md) for electronics labels, drawing tools, reprinting, calibration, library backups and moving editable projects between Android and Windows.

## Switch themes

On **Home**, tap the moon beside the printer button to turn on dark mode. Tap the sun to return to light mode. You can also switch themes in **Templates** and **Saved**. Spool remembers your choice when you close the app.

<p align="center"><img src="screenshots/home.png" alt="Light mode with a moon beside the printer on Home" width="38%"> <img src="screenshots/home-dark.png" alt="Dark mode with a sun beside the printer on Home" width="37%"></p>

## Use Spool in Persian

Tap **Printer → Language · فارسی**. Spool remembers your preference. To return to English, open **چاپگر** and tap the language button. Text you put on a label stays as you wrote it.

<p dir="rtl" lang="fa">برای فارسی کردن برنامه، در بخش <b>Printer</b> روی دکمهٔ زبان بزنید. برای انتخاب قلم فارسی، <b>متن ← قلم ← فارسی</b> را باز کنید. می‌توانید اندازه‌ها را با رقم‌های فارسی یا انگلیسی وارد کنید.</p>

<p align="center"><img src="screenshots/persian-home.png" alt="Spool Home in Persian" width="35%"> <img src="screenshots/persian-font-picker.png" alt="Persian type previews with mixed letters and numbers" width="35%"></p>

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

<p align="center"><img src="screenshots/meva.png" alt="Meva TP-P300 preset and roll size in English" width="36%"> <img src="screenshots/persian-meva.png" alt="Meva TP-P300 preset in Persian" width="38%"></p>

### Read the dimensions

**Height ↕** follows the paper feed. **Length ↔** runs across the roll. A resistor label that feeds 25 mm and measures 50 mm across reads **Height 25 × Length 50 mm**. The first field changes the height. Round labels use one diameter.

<p dir="rtl" lang="fa"><b>ارتفاع ↕</b> در جهت حرکت کاغذ و <b>طول ↔</b> در راستای عرض رول است. برای مثال، برچسب مقاومت <b>۲۵ میلی‌متر ارتفاع و ۵۰ میلی‌متر طول</b> دارد. برای برچسب گرد فقط قطر را وارد کنید.</p>

Spool accepts heights of 10–150 mm. The [roll width](README.md#printer-support) sets the allowed length for your printer.

<p align="center"><img src="screenshots/size.png" alt="English size fields for height and length" width="36%"> <img src="screenshots/persian-size.png" alt="The same height and length controls in Persian" width="37%"></p>

## Design and save

Choose **Create** for a blank label or open a design under **Templates**. Tap the paper and size above the canvas to change the design dimensions. Choose **Text → Font** to [preview fonts](#choose-a-font). Use **Symbols** to search the schematic library or **Symbols → Art** for decorative artwork.

Tap a layer to select it. Drag to move it, pull the corner to resize it and double-tap text to edit. Use **Layers** for overlapping items. **Adjust** can move a layer by one print dot, or 0.125 mm.

Choose **Save** and select a label or template. Opening a saved template creates a copy. Use the three dots under **Saved** to manage the original. Designs are stored locally. Uninstalling or clearing app storage can remove them.

<p align="center"><img src="screenshots/artwork.png" alt="Replace artwork on a label" width="31%"> <img src="screenshots/preview.png" alt="Preview the second label in an electronics batch" width="31%"></p>

## Align layers

Select the layer you want to move and tap **Align**. The first row places its box at the left, center or right. The second row places it at the top, middle or bottom. **Center both** moves it along both axes in one undo step. Text alignment in **Edit** still controls the words inside the box.

To line up two objects, tap **Align to**, select the layer that should stay put and choose an edge. For example, select a caption, choose the barcode as your reference and tap **Center** to put them on the same vertical line. Choose **Label** to return to the edges of the paper. On a round label, Spool calculates the available space at the corners of the layer. If the box cannot fit, try centering it or reducing its size.

Tap **Done** to return to the rest of the tools. You can undo and redo moves while the alignment controls are open.

## RF and communications

Open **Templates → RF** or choose **RF & Comms** on Home. [See the 30 label previews](screenshots/rf-comms.png). The three pages group antennas and cables, RF bench parts, and radio and data links. Search for `RG58`, `LPF`, `RJ45` or `433 MHz`. Change the example values to match your equipment.

To label attenuator drawers, choose **RF attenuator** on page two. Choose **Print → Batch print**, enter `3 dB, 6 dB, 10 dB` and check the previews. With numbering enabled, the printed IDs and matching barcodes advance together from F05 to F07. To replace a graphic, select it and tap **Edit**. You can also add any of the 24 new symbols from **Symbols → RF parts** or **Radio links**.

<p dir="rtl" lang="fa">از بخش <b>قالب‌ها ← رادیو</b> یکی از ۳۰ طرح را انتخاب کنید. صفحهٔ اول برای آنتن و کابل، صفحهٔ دوم برای قطعات رادیویی و صفحهٔ سوم برای تجهیزات ارتباطی است. برای تغییر نماد روی آن بزنید و «ویرایش» را انتخاب کنید.</p>

<p align="center"><img src="screenshots/radio.png" alt="Antenna and cable templates" width="31%"> <img src="screenshots/persian-radio.png" alt="RF filters in Persian" width="31%"> <img src="screenshots/radio-parts.png" alt="RF parts in the symbol picker" width="31%"></p>

## Choose a font

Type a few words, then tap **Font**. To change an existing text layer, select it and tap **Edit → Font**. Each row previews your words in that typeface. If the text box is empty, the picker shows “Black Rose 07”.

Browse [10 Persian print samples](screenshots/persian-fonts.png) and [34 other font samples](screenshots/font-guide.png). Tap the down arrow for the complete list of styles. You can also search by name or try a keyword like mono, pixel or comic.

To use a Persian font, choose **Farsi** or start typing in Persian. The list narrows to compatible fonts. Try Vazirmatn for a small parts drawer or IranNastaliq for a decorative label. **+ IRANSans** lets you import your own IRANSans TTF or OTF up to 8 MiB. The imported font stays on your phone.

Tap a sample to return to your text. Choose **Add to label** or **Apply changes** to keep it. For small labels, check the print preview to see how fine strokes and numbers fit.

<p align="center"><img src="screenshots/fonts.png" alt="All fonts with the same sample lettering" width="38%"> <img src="screenshots/goofy.png" alt="Goofy fonts previewing Hot Sauce 07 in dark mode" width="38%"></p>

## Preview and print

Tap **Print** to preview. Check that the selected roll matches the paper in the printer. A smaller design stays centered at its physical size unless you choose **Enlarge to fit**. Adjust darkness, photo dithering or rotation and review any small-text warnings. The download icon exports the visible design as a PNG. Paper colors are approximate previews.

Start with one copy. **Sent** confirms that the job was transmitted. If a label doesn’t emerge, check the printer display and paper before trying again. Cancel stops the remaining labels after the current transmission.

## Batch print resistor drawers

1. Choose **Templates → Electronics → Resistor** and adjust the fixed details such as tolerance and wattage.
2. Choose **Print → Batch print**. Select the resistance field.
3. Enter one value per line, including units, or paste a list such as `1 kΩ, 2.2 kΩ, 4.7 kΩ, 10 kΩ`.
4. Leave **Number bins from A01** enabled for A01, A02 and so on. Edit the initial bin code on the label before starting if you want a different starting point.
5. Check each label with the preview arrows. **Print all** sends the entire list in order, even when previewing another entry. A batch is temporary. Editing the design clears the list.

## Recover a blank first label

On a connected M220 in Gap mode, open **Printer → Recover first label**. Wait for the app to confirm Continuous mode before opening the lid. Reposition the blank label by hand, close the lid and restore Gap mode in Spool. Measure any paper already past the print head and adjust **Already fed**. This feature does not reverse the motor. Restore Gap before printing, reconnecting to the same printer if necessary.

## Updates and privacy

### What’s New

After you install an update, Spool shows the changes the next time you open the app. Tap **Got it** to dismiss the notes. You can reopen them under **Printer → What’s New** at any time, even offline. On a fresh install, the notes are available there without a pop-up.

<p align="center"><img src="screenshots/whats-new.png" alt="Spool 1.12.2 release notes in the app" width="38%"></p>

### Check for updates

Editing, saving and printing work offline. With **Automatic updates** enabled, opening or resuming Spool checks the latest stable release on GitHub about once a day. An unmetered connection allows automatic download. On a metered connection choose **Download and install** to use data. Choose **Later** to defer installation. To check manually or turn automatic checks off, scroll to **Printer → App updates**.

Spool checks the release digest, package name, version and signing certificate. Tap **Install update** to proceed. If Android asks, allow installs from Spool, return to the app and confirm any system prompt. Reopen Spool after the update. If installation is blocked you can download the signed APK above and install it over the existing app.

Update requests go to GitHub and its release download servers, which receive normal network information such as your IP address. Spool does not upload your designs, photos, batch lists, printer identifiers or Bluetooth addresses for updates. No GitHub login is needed.

**Package**  `studio.spool.moi`

**Signing certificate SHA-256**  `a341b7a322daa306998825361ac8b672f0141a2070cb72a8418941b300cfbf7c`

## Credits

The original Spool code is available under the [MIT License](LICENSE). Third-party software, fonts, product art and trademarks retain separate terms. The [Windows vendor directory](windows/web/vendor/) includes the notices for the desktop runtime, animation, icon and barcode libraries.

The stock previews use portions of [Phomemo’s label imagery](https://phomemo.com/products/square-colorful-50-x-50mm-sticker-label-for-m110-m120-m200-m220-m221). Product names and marks belong to their owners. Spool uses Moi, Moi Icons, ZXing and typefaces from [Google Fonts](https://github.com/google/fonts), [Saber Rastikerdar](https://github.com/rastikerdar) and the [IranNastaliq project](https://github.com/farsi-fonts/fonts-irannastaliq). The APK includes third-party notices and font licenses.

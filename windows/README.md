# Spool for Windows · 1.14.0

Open **Workshop** for resistor batches, ICs, batteries and datasheet QR codes. Use **Ctrl+K** for quick actions and **Print history** to review and reprint a label. Select **Guides** to toggle snapping, the millimeter grid and rulers. Select **Print → Calibrate printer** to set corrections for the active model and paper.

Use **Export .spool** in the editor for one editable label. Open **Project files** from Home to back up your saved library or to open a project or backup from Android. Restore adds copies. Install the same custom fonts on each device.

Extract the entire ZIP into a folder, then open **Spool.exe**. Keep the **web** folder beside it. The app includes the .NET runtime and uses [Microsoft Edge WebView2 Runtime](https://developer.microsoft.com/microsoft-edge/webview2/). No administrator access, phone or cloud account is required.

The public **Spool-Windows-x64-signed.zip** includes an executable self-signed by **EmotionChipMissing**. Windows may show an untrusted publisher warning. [Verify the entire archive with GitHub](https://github.com/EmotionChipMissing/Spool/blob/main/windows/signing/README.md) before extracting it. You do not need to install a certificate.

## App updates

If you use 1.12.2, close Spool, extract this version to a new folder you can write to, and open **Spool.exe**. Your library stays in your Windows profile.

- Open **Updates → Check now** to check manually. Spool checks GitHub daily by default and downloads on connections Windows identifies as unmetered. Both options have switches.
- Choose **Later** to keep working or **Install and restart** to apply a verified update. Keep other copies of Spool closed. Automatic prompts wait until you’re on Home, away from printing and editing.
- **What’s new** appears after an update. Reopen it from **Updates**. If your folder is read-only, extract a [fresh ZIP](https://github.com/EmotionChipMissing/Spool/releases) into a writable folder.

Checks and downloads send ordinary network information such as your IP address to GitHub and its download servers. Labels, photos, batch lists and printer details stay local. The app verifies the publisher’s signed update record, version, ZIP size and SHA-256 before installation. Windows trust settings are unchanged.

برای بررسی دستی نسخهٔ جدید، در نوار کناری **به‌روزرسانی ← بررسی اکنون** را انتخاب کنید. اگر اینترنت بدون محدودیت باشد، نسخهٔ جدید به‌صورت خودکار دانلود می‌شود. برای نصب روی **نصب و راه‌اندازی دوباره** بزنید یا با انتخاب **بعداً** به کارتان ادامه دهید.

## Your first label

1. Open **Printer**. Pick a model. Choose a paired Bluetooth Classic printer or a Windows queue that accepts the printer’s native RAW commands. A recognized printer name selects its model. Check the selection before printing. For Bluetooth, pair the printer in Windows Settings first and close other apps using it.
2. Choose **Create label** or open one of the 145 templates. Use **Paper** to set height in the feed direction, length across the roll, shape and color. The paper artwork stays out of printed dots and PNGs.
3. Click a layer to edit it. Drag the selection to move it and use the corner handle to resize. Choose **Align to** to line up a layer with the label or another layer. The six buttons align left, center, right, top, middle or bottom. **Center both** moves it in both directions. Alignment uses the layer box, including after rotation. Arrow keys move by ⅛ mm. Hold Shift to move by 1 mm. Use **Ctrl+D** to duplicate and **Ctrl+Z** or **Ctrl+Y** to undo or redo.
4. Use **Ctrl+S** to save. Save a reusable template by checking **Save as template**. Spool defaults to saving a copy when you open one of your templates. Saved labels, preferences and images live in the current Windows account under `%LOCALAPPDATA%\Spool\Desktop`. The library is separate from the Android app. Clearing these data removes saved designs.
5. Press **Ctrl+P** to preview. **Loaded paper** lets you fit a design to another size without changing the saved design. For example, put a 50 mm wide resistor label on a square sticker by entering 50 for both dimensions. **Export PNG** saves the visible monochrome proof. Start with one copy. For a paired M220, choose **Bluetooth · M220 · Q198…** and use **Check connection** in printer setup. This reads the paper mode without feeding or printing. **M220 replied** means the device answered after a transfer. **Queued in Windows** means the Windows print spooler accepted the job. Always check the paper before retrying.

## Drawer labels

Open **Batch print → Electronics → Resistor**. Select the resistance field. Enter one value per line, such as 1k and 10k. Leave **Number bins** on for A01 and A02. Use the arrows to check the individual previews. **Print all** starts with the first value. Each batch supports 100 values, or print up to 20 identical copies. Spool checks the full list before sending the first label. Stopping a batch allows the current label to finish.

## Printer profiles

Bluetooth printing was tested on a Phomemo M220 (Q198). Other profiles and Windows RAW queues are experimental. A compatible Bluetooth Classic serial service or RAW queue is required. BLE-only models and virtual PDF devices are unsupported. Avoid sending RAW jobs through an ordinary document printer.

| Model | Stock | Printable width | DPI |
| --- | --- | --- | --- |
| M220, M221 | Gap, 20–75 mm | 72 mm | 203 |
| M110, M120 | Gap, 20–50 mm | 48 mm | 203 |
| M02 | Continuous, 53 mm roll | 48 mm | 203 |
| M02S | Continuous, 53 mm roll | 48 mm design on a 576-dot head | 300 |
| Meva TP-P300 | Continuous, 80 mm roll | 72 mm | 203 |

The app accepts heights from 10 to 150 mm. Continuous rolls use a centered design area and manual tearing. The M02S narrow 15 and 25 mm rolls require a separate alignment method and are outside this release. Android’s M220 first-label recovery and custom IRANSans import are available on Android only.

## Language

Choose **فارسی** in the sidebar for a right-to-left interface. Design text stays as entered. Use the moon or sun for a circular theme change. Matching templates, saved designs, fonts and symbols move into place as you type. Windows reduced motion turns off both effects.

برای تغییر زبان، در ستون کناری «فارسی» را انتخاب کنید. از بخش چاپگر، مدل و مقصد چاپ را مشخص کنید. ارتفاع در جهت حرکت کاغذ و طول در راستای عرض رول است. پیش از چاپ گروهی، ابتدا یک نمونه چاپ کنید.

## License and credits

Spool’s original source code is available under the [MIT License](https://github.com/EmotionChipMissing/Spool/blob/v1.12.2/LICENSE). The ZIP includes a copy of the license. Third-party components, fonts and product imagery retain their own terms.

The profile implementations follow the [Phomemo raster protocol and drivers](https://github.com/vivier/phomemo-tools), the [M02S implementation](https://github.com/theacodes/phomemo_m02s) and [Spool for Android](https://github.com/EmotionChipMissing/Spool). Stock previews use [Phomemo product imagery](https://phomemo.com/products/square-colorful-50-x-50mm-sticker-label-for-m110-m120-m200-m220-m221). Fonts and licenses are in `web/content/fonts`. The included GSAP, JsBarcode, QR Code Generator, Lucide, WebView2 and .NET notices are in `web/vendor`.

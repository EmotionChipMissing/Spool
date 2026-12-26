# Spool 1.14 · Workshop and project files

## Try a resistor batch

From **Home → Workshop → Resistor**, choose **E12**. Enter **1000** and **10000** in ohms and start the bins at **A01**. The batch contains 13 values from 1 kΩ to 10 kΩ, including both ends. Review the labels and select the paper in Print before sending. Larger series split into groups of up to 100. Use the batch selector for the next group.

Choose **Integrated circuit** or **Battery** for a single component label. Paste the actual datasheet address to include a QR code. **Datasheet QR** makes a separate reference label. Spool encodes your link without uploading it or looking up the part.

## Edit a label

On Android, open **Tools** in the editor. On Windows, use the layer controls or press **Ctrl+K** to find **Drawing tools**, **Guides** or **Distribute**.

- Turn snapping, rulers and the millimeter grid on or off under **Guides**. Watch the guides as you drag. To set equal gaps across a group, spread the two outer objects apart, then distribute three or more visible, unlocked layers horizontally or vertically.
- Lock an object to keep it in place. Hide it to leave it out of the preview and print. Drag layer rows to reorder them.
- Select a text layer and open **Text layout**. Set direction and numerals separately for mixed English and Persian. For a round label, choose **Upper arc** or **Lower arc**, then adjust the angle. **Vertical** and **White on black** work on rectangular labels too.
- Import a TTF or OTF up to 8 MB from the font controls. On Android you can also open **Tools → Custom fonts** with text selected.
- Choose **Freehand**, an arrow, a dimension line, a border or a table from the drawing tools. Leave a dimension caption empty for a measurement in mm. In a table, put each row on its own line and separate columns with `|`. For example, enter `A01|1 kΩ|20`.
- Select an image and use **Crop & tone**. Crop and choose a rectangular, rounded, oval or diamond mask. Start with **Logo** for line art or **Photo** for shaded images. Compare **Ordered** for a regular dot pattern. Adjust brightness, contrast and sharpness before changing printer darkness.

## Recover and reprint

After an interruption, relaunch Spool to recover the last unfinished draft. Save the design before intentionally discarding a draft. **Print history** keeps up to 24 recent transfers on this device. Choose **Reprint** and confirm the preview. A completed transfer cannot tell you if the paper jammed. Clear the history to remove the entries.

On Android, add Spool from the launcher's widgets list. It opens the latest label for review. In **Print history → Choose widget label**, you can choose a particular entry while it remains in history.

## Move a project or restore a library

1. From the editor, choose **Export .spool** for one editable label. For a backup, first save your designs, then open **Project files → Back up library**. On Android, find Project files in **Saved** or **Workshop**. On Windows you can find it with **Ctrl+K** from Home.
2. Transfer the file to the other device. Import the same custom font files there if the design needs them. Project files include the images and editable layers. They reference custom fonts by fingerprint, without copying the font files.
3. Choose **Open project or backup**. A single project opens for editing. **Restore library** adds copies and leaves existing designs intact. Check the preview and the selected stock before printing.

Keep backups private if your labels contain personal information. A library backup contains saved designs and templates. Drafts, print history, printer settings and calibration stay on the original device. Files are limited to 64 MB and 500 designs, subject to available library space.

## Calibrate for your paper

Use the correct printer profile, dimensions, shape and paper finish. On Android, open **Workshop → Calibrate printer → Create test label**, review the label, and print one copy. On Windows use **Print → Calibrate printer → Print one target**. This step consumes one label.

Measure the printed cross against the center of the sticker. Enter the correction in millimeters, up to 5 mm per axis. Positive X moves right and positive Y moves down. If the cross is 1 mm to the right of center, enter **−1** for X. Adjust darkness and apply. Spool remembers corrections for that model and stock on this device. Printers of the same model share those settings.

## File format for developers

A version 1 file is a UTF-8 JSON array `["Spool",1,"project",[design]]` or `["Spool",1,"library",[design,...]]`. The round bilingual [example](tests/fixtures/workshop.spool) is editable on either platform.

A design stores the name, width and length in mm, round flag, ordered layers, collection, color index, local ID, template flag and optional paper preset. Exports clear the local ID. Coordinates use eight logical units per millimeter, independent of the output resolution.

Each layer starts with kind, content, x, y, width, height, face, bold, invert, alignment, caption, quarter turns and crop. Tracking and the options array are optional. Options in order are lock, hidden, layout, direction, digits, stroke, rows, columns, mask, crop left, top, width, height, font key, thermal finish, brightness, contrast, sharpness and arc angle. The four crop percentages refer to the source image. Embedded pictures use PNG data URLs. See `Projects.java` and `windows/web/vault.js` for validation.

# Moving a Windows library to Spool 2

## Upgrade to Spool 2

Already on Spool 2? Open **Updates** in the sidebar. If you have already upgraded via 1.14.2 or 1.14.3, use the same shortcut and update inside Spool 2. Only installations still using 1.x need the migration package.

If you use Windows 1.x with the built-in updater, save your work and close other copies of Spool. Choose **Updates → Check now**, download **1.14.4** and choose **Install and restart**. Keep the computer on while it copies the library. Your existing shortcut will open Spool 2.0.2. Open **Updates** in Spool 2 to install the latest version. The signed 2.0.2 runtime is included, so the transfer can finish offline.

- Your designs, personal templates, images, imported font files and draft are copied locally once. For a new 2.x library the bridge also brings over language, appearance, model, guides and the choice to disable automatic updates.
- Your 1.x library stays in place. If you already used 2.0, its designs and preferences take priority. Your 1.x labels are added as copies, so projects you already imported manually may appear twice. If both versions have an open draft, find the older one as a separate design in **Saved**.
- Print history, paired destinations and calibration remain in 1.x. Check the printer, label size and preview before printing. There is no ongoing sync. To use the original editor, run `Spool.exe --legacy`.
- If migration fails, close any other copy, check free space and reopen `Spool.exe`. Keep both folders. The 2.x app is installed under `Spool 2` beside the original executable. If a 1.14.2 or 1.14.3 launcher already owns that folder, the new launcher uses `Spool 2.0.2` alongside it. When there was a previous 2.x store, the bridge retains it at `%APPDATA%\moi\SpoolNext\data.before-windows-v1`.
- Without an in-app updater, extract the entire [1.14.4 ZIP](https://github.com/EmotionChipMissing/Spool/releases/download/v1.14.4-windows/Spool-Windows-x64-signed.zip) into a new writable folder and run `Spool.exe` as the same Windows user. For a fresh install, use the [latest Windows version](https://github.com/EmotionChipMissing/Spool/releases/latest/download/Spool-Windows-x64.zip) and open `Spool.exe`.

## Further help

[Spool 2 user guide](../GUIDE.md) · [Project backups](../Spool2/PROJECTS.md#move-a-project-or-restore-a-library) · [Windows bridge source](https://github.com/EmotionChipMissing/Spool/tree/v1.14.4-windows/windows) · [1.x Windows guide](https://github.com/EmotionChipMissing/Spool/blob/v1.14.4-windows/windows/README.md) · [Archived screenshots](https://github.com/EmotionChipMissing/Spool/tree/v1.14.4-windows/screenshots/1.14.0)

# Build Spool for Android

This source snapshot matches the public **Spool 1.12.2** app (`studio.spool.moi`, version code 22). The [user guide](GUIDE.md) covers pairing, paper sizes and printing. The public build includes 44 fonts, 145 templates and 144 reusable symbols.

### Building the Windows app

See [Windows build and verification](windows/BUILDING.md). The desktop app uses the catalog at the repository root. Start from the entire source tree so its fonts, assets and templates are available.

## Build the Android APK on Windows x64

Use [Moi 2.4.0](https://github.com/moi-meta/moi/releases/tag/v2.4.0), PowerShell 7 and Visual Studio 2022 with **Desktop development with C++** and the Windows SDK. Extract the Moi source release outside the Spool project. Run the following in the directory containing Spool’s `moi.json`. Set `MOI_SOURCE` to the directory containing `moi.cmd` and `MOI_SDK` to a separate directory for the SDK tools and caches.

```powershell
$env:MOI_SOURCE = Join-Path $HOME 'moi-2.4.0'
$env:MOI_SDK = Join-Path $HOME 'spool-sdk'
$moi = Join-Path $env:MOI_SOURCE 'moi.cmd'

& $moi setup --target arm64-v8a
& $moi doctor --target arm64-v8a
& $moi deps . --target arm64-v8a
& $moi build . --target arm64-v8a
```

The first build needs internet access to download tools and dependencies. The CLI reports the path to the development APK. All fonts, stock textures, template thumbnails and symbol paths are already included. See [Moi’s build instructions](https://github.com/moi-meta/moi/blob/v2.4.0/docs/projects.md#building-from-source) for other host setups.

**Keep your saved labels.** A development APK signed with your own key cannot update the official installation. Use a separate test device or change the application ID for a side-by-side installation. Uninstalling Spool removes its private library. The built-in updater points at EmotionChipMissing/Spool and verifies signing identity.

## Verify the build

Use the same PowerShell session. The model tests and Android renderer tests use simulated jobs and do not send data to a printer.

```powershell
& $moi fmt . --check
& $moi lint . --check
& $moi check . --target arm64-v8a
& $moi test . --target arm64-v8a
& $moi test . --screenshots
./tool/android-tests.ps1
```

The screenshot suite uses the Windows host renderer. The Android suite uses Robolectric with Android 14, Gradle 8.11.1 and the Android tools in `MOI_SDK`. It checks actual print raster data, text legibility, code scanning, batch order and the update flow. No physical printer is needed.

## Project map

| Path | Contents |
| --- | --- |
| [main.moi](main.moi) and [app/](app/) | App entry point, model, UI, English and Persian text, templates and batch editing |
| [device/](device/) | Moi service and Android Java sources for Bluetooth, printer profiles, rendering, storage and updates |
| [vendor/](vendor/) | The exact device source package pinned by SHA-256 in `moi.json` |
| [moi-lock/](moi-lock/) | Debug and release dependency locks for Android ARM64 |
| [assets/](assets/) | Offline print and preview assets, fonts and third-party notices |
| [tests/](tests/) and [verification/](verification/) | Model tests, screenshot baselines, print fixtures and Android tests |
| [tool/](tool/) | PowerShell build helpers, Python catalog generators and Java artwork tools |

### Change the catalog

Edit [tool/catalog.py](tool/catalog.py), [tool/radio.py](tool/radio.py), [tool/gothic.py](tool/gothic.py) or [tool/originals.json](tool/originals.json). Run `./tool/catalog.ps1` with Python 3 on PATH. It regenerates the data, runs the Android renderer tests and copies proof images to the gallery. Review screenshot changes before accepting new baselines. Preserve existing font and template IDs when adding items.

### Change the Android module

After editing [device/](device/), bump the module version in [device/moi-package.json](device/moi-package.json) and run `./tool/module.ps1`. Review the updated ZIP and dependency pin. Rebuild the module after changing the generated Android font list as well.

### Sign a local release

Use your own keystore. Provide `MOI_KEYSTORE`, `MOI_KEY_ALIAS`, `MOI_STORE_PASSWORD` and, if needed, `MOI_KEY_PASSWORD` through your environment. Run `./tool/release.ps1 -Verify` to produce `dist/SpoolMoi.apk`. Keep credentials outside the repository. See [Moi distribution](https://github.com/moi-meta/moi/blob/v2.4.0/docs/distribution.md) for signing options.

## Assets and notices

Font licenses accompany the [font files](assets/fonts/). [ZXing](assets/ZXing-NOTICE.txt) is distributed under [Apache 2.0](assets/ZXing-LICENSE.txt). The [credits](GUIDE.md#credits) identify the stock imagery and other sources. The packaged PNGs are sufficient to build the app. Regenerating textures from original artwork is optional. The [MIT License](LICENSE) covers Spool’s original code, including the [device module](device/LICENSE).

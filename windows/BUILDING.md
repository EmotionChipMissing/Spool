# Build and verify Spool for Windows

Use Windows x64, PowerShell 7, .NET SDK 10.0.405, Python 3 and the WebView2 Runtime. Run the commands below from the windows directory of a full Spool checkout. The parent directory supplies 145 templates, the app icon and 44 fonts.

The 1.14.2 bridge embeds the signed 2.0.0 Windows runtime and a headless Moi converter. On the first build, `bridge/build.ps1` downloads the published archive from GitHub and checks its pinned SHA-256. For offline builds place it at `dist/runtime.zip` first. The signed host runs the conversion with a different boot file in an isolated job folder. The original 2.0.0 archive stays unchanged. Two-pass signing uses the pinned `bridge/transfer.boot` because Moi private source map IDs can vary. To build the converter from source, set `MOI_SOURCE` to Moi 2.12.0, install its Windows target and run `./build.ps1 -Locked -Verify -RecompileTransfer`. This compiles `bridge/main.moi` with the shared modules in `../Spool2/app`. To refresh the pin, test the result, copy `dist/transfer.boot` into `bridge` and update its SHA-256 in `bridge/build.ps1`. Never publish private compiler maps.

Run `./verification/BridgeTests.ps1` after building to exercise isolated WebView2 migration and recovery. Run `./verification/UpgradeBridge.ps1 -Release <directory>` with the signed ZIP and its signed 1.x manifest to test the 1.14.1 installer, or `-Live` to fetch the public update. Both stop before opening the user's 2.x store. The tests use disposable folders under the current temporary directory.

Run `./build.ps1 -Verify`. The script stages the catalog, builds a self-contained win-x64 executable with the .NET runtime, runs checks in an isolated WebView2 profile and packages the EXE, offline site and help in `dist/Spool-Windows-x64.zip`. Run the resulting `Spool.exe --self-test` to repeat the checks. The host blocks hardware writes in this mode. Look in `%TEMP%/Spool-Windows-checks` for screenshots, test results and print proofs. Only the public certificate is embedded. The private key stays on the signing PC.

Run `dotnet run --project verification/UpdateTests.csproj -c Release` to check version selection, update integrity, extraction and rollback without making network requests. Release builds use .NET SDK 10.0.405 with `./build.ps1 -Locked`. See [Windows signing](signing/README.md) for the signed update record.

With a JDK and the ZXing core 3.5.3 JAR available from the Android test dependencies, run `./verification/scan.ps1 -ZXingJar "path/to/core-3.5.3.jar"`. It compares 42 generated Code 128 and QR proofs with the original catalog data using an independent decoder.

The browser code uses local files only. `web/render.js` draws Spool documents, sizes the paper, thresholds pixels and packs monochrome rows. `Printing.cs` validates the model and frames every row before sending the first label. `Program.cs` owns the Windows bridge, WebView2, printer discovery, PNG export and job cancellation. Update the profile fixtures and tests together whenever the wire format changes.

Vendored scripts use GSAP 3.15.1, JsBarcode 3.12.3, qrcode-generator 2.0.4 and a subset of lucide-static 1.96.0. Keep their notices with the application. Review the runtime notices whenever changing SDKs.

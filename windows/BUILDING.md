# Build and verify Spool for Windows

Use Windows x64, PowerShell 7, .NET SDK 10, Python 3 and the WebView2 Runtime. Run the commands below from the windows directory of a full Spool checkout. The parent directory supplies 145 templates, the app icon and 44 fonts.

Run `./build.ps1 -Verify`. The script stages the catalog, builds a self-contained win-x64 executable with the .NET runtime, runs checks in an isolated WebView2 profile and packages the EXE, offline site and help in `dist/Spool-Windows-x64.zip`. Run the resulting `Spool.exe --self-test` to repeat the checks. The host blocks hardware writes in this mode. Look in `%TEMP%/Spool-Windows-checks` for screenshots, test results and print proofs. Only the public certificate is embedded. The private key stays on the signing PC.

Run `dotnet run --project verification/UpdateTests.csproj -c Release` to check version selection, update integrity, extraction and rollback without making network requests. Release builds use .NET SDK 10.0.405 with `./build.ps1 -Locked`. See [Windows signing](signing/README.md) for the signed update record.

With a JDK and the ZXing core 3.5.3 JAR available from the Android test dependencies, run `./verification/scan.ps1 -ZXingJar "path/to/core-3.5.3.jar"`. It compares 42 generated Code 128 and QR proofs with the original catalog data using an independent decoder.

The browser code uses local files only. `web/render.js` draws Spool documents, sizes the paper, thresholds pixels and packs monochrome rows. `Printing.cs` validates the model and frames every row before sending the first label. `Program.cs` owns the Windows bridge, WebView2, printer discovery, PNG export and job cancellation. Update the profile fixtures and tests together whenever the wire format changes.

Vendored scripts use GSAP 3.15.1, JsBarcode 3.12.3, qrcode-generator 2.0.4 and a subset of lucide-static 1.96.0. Keep their notices with the application. Review the runtime notices whenever changing SDKs.

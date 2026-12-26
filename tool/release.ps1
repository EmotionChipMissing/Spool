param([switch]$Verify)
$ErrorActionPreference = 'Stop'
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    if (!$env:MOI_SOURCE) { throw 'Set MOI_SOURCE to the Moi 2.4.0 source directory.' }
    $cli = Join-Path $env:MOI_SOURCE 'moi.cmd'
    $version = (Get-Content 'moi.json' -Raw | ConvertFrom-Json).version
    $notes = Get-Content 'app/news.moi' -Raw
    if (!$notes.Contains('(def notes-version "' + $version + '")')) {
        throw "Update the in-app release notes in app/news.moi for Spool $version."
    }
    if ($Verify) {
        & "$PSScriptRoot/android-tests.ps1"
        & $cli deps . --target arm64-v8a
        if ($LASTEXITCODE) {throw 'Package verification failed.'}
        & $cli fmt . --check
        if ($LASTEXITCODE) {throw 'Format check failed.'}
        & $cli lint . --check
        if ($LASTEXITCODE) {throw 'Lint failed.'}
        & $cli check . --target arm64-v8a
        if ($LASTEXITCODE) {throw 'Android compile check failed.'}
        & $cli test . --target arm64-v8a
        if ($LASTEXITCODE) {throw 'Tests failed.'}
        & $cli test . --screenshots
        if ($LASTEXITCODE) {throw 'Screenshot comparison failed.'}
    }
    if (!$env:MOI_KEYSTORE -or !$env:MOI_KEY_ALIAS -or !$env:MOI_STORE_PASSWORD) {
        throw 'Set the Moi signing environment variables described in BUILDING.md or use the debug build command.'
    }
    & $cli build . --target arm64-v8a --release
    if ($LASTEXITCODE) {throw 'Android build failed.'}
    $config = Get-Content 'moi.json' -Raw | ConvertFrom-Json
    $dir = Join-Path $env:MOI_SOURCE "build/release/$($config.id)"
    $apk = Get-ChildItem $dir -File -Filter "*-$($config.version)-arm64-v8a*.apk" |
        Where-Object { $_.Name -notmatch 'unsigned' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (!$apk) { throw 'Signed APK unavailable.' }
    & $cli release check --project . --target arm64-v8a --source $apk.FullName
    if ($LASTEXITCODE) {throw 'Release verification failed.'}
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $package = [IO.Compression.ZipFile]::OpenRead($apk.FullName)
    try {
        $required = @('nidec.png','roll.png','fonts/Apache-2.0.txt','fonts/DMSans.ttf','fonts/DMSerif.ttf','fonts/DMMono.ttf','ZXing-LICENSE.txt','parts.json')
        $required += @('stock/1.png','stock/2.png','stock/4.png','stock/5.png','stock/rect.png','stock/round.png')
        $faces = Get-Content 'tool/fonts.json' -Raw | ConvertFrom-Json
        foreach ($face in $faces) {
            $required += "fonts/$($face.file)","fonts/$($face.license)"
            $digest = Get-FileHash -LiteralPath "assets/fonts/$($face.file)" -Algorithm SHA256
            if ($digest.Hash -ne $face.sha256) {throw "Unexpected font data for $($face.name)"}
        }
        foreach ($kind in 'tiles','symbols','artwork') {
            $fixture = if ($kind -eq 'tiles') {'templates'} else {$kind}
            $items = Get-Content "tests/fixtures/$fixture.json" -Raw | ConvertFrom-Json
            $required += 0..($items.Count-1) | ForEach-Object {"$kind/$_.png"}
        }
        foreach ($asset in $required) {
            if (!$package.GetEntry("assets/content/$asset")) {throw "Missing Android asset $asset"}
        }
    } finally { $package.Dispose() }
    New-Item -ItemType Directory -Force -Path 'dist' | Out-Null
    Copy-Item -LiteralPath $apk.FullName -Destination 'dist/SpoolMoi.apk'
    Get-FileHash 'dist/SpoolMoi.apk' -Algorithm SHA256
} finally {
    Pop-Location
}

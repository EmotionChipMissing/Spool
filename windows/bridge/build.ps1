param([switch]$Recompile)
$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $Runtime='dist/runtime.zip'
    $expected='91b0ac4007f28b62eeb3e1e5938e4385306ad44fcd753fe2a5c067e6a327bae4'
    if (!(Test-Path -LiteralPath $Runtime)) {
        New-Item -ItemType Directory -Force dist | Out-Null
        Invoke-WebRequest 'https://github.com/EmotionChipMissing/Spool/releases/download/v2.0.0/Spool-Windows-x64-signed.zip' -OutFile dist/runtime.zip
        $Runtime='dist/runtime.zip'
    }
    if ((Get-FileHash -LiteralPath $Runtime).Hash -ne $expected) { throw 'Expected the signed Spool 2.0.0 Windows archive' }
    if (!$Recompile) {
        # The two signing builds must embed byte-identical input. Moi's private
        # source-map IDs can vary from one source build to the next.
        $pin='03307a0a954c03379662048a4885441a36254007d838b67d4ae8dbc98561c8e1'
        if ((Get-FileHash bridge/transfer.boot).Hash -ne $pin) {throw 'Unexpected transfer program'}
        Copy-Item bridge/transfer.boot dist/transfer.boot -Force
        return
    }
    if (!$env:MOI_SOURCE) {throw 'Set MOI_SOURCE to the Moi 2.12.0 checkout'}
    $Moi=Join-Path $env:MOI_SOURCE 'moi.cmd'
    $src=New-Item -ItemType Directory -Force -Path ('dist/transfer-'+[guid]::NewGuid().ToString('N'))
    Copy-Item bridge/main.moi,bridge/moi.json $src
    Copy-Item ../Spool2/app $src -Recurse
    & $Moi build $src.FullName --target windows --offline --release
    if ($LASTEXITCODE) {throw 'Could not build the transfer utility'}
    $archive="$env:MOI_SOURCE/build/release/studio.spool.transfer/transfer-1.14.2-windows-x64.zip"
    Expand-Archive -LiteralPath $archive -DestinationPath "$src/output"
    Copy-Item "$src/output/app.boot" dist/transfer.boot -Force
} finally {Pop-Location}

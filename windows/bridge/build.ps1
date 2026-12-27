param([switch]$Recompile)
$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $Runtime='dist/runtime.zip'
    $expected='4f03b8aab826f74d31e76b43a797748af4da1570faebf4f862498d728fc2db10'
    if (!(Test-Path -LiteralPath $Runtime)) {
        New-Item -ItemType Directory -Force dist | Out-Null
        Invoke-WebRequest 'https://github.com/EmotionChipMissing/Spool/releases/download/v2.0.1/Spool-Windows-x64-signed.zip' -OutFile dist/runtime.zip
        $Runtime='dist/runtime.zip'
    }
    if ((Get-FileHash -LiteralPath $Runtime).Hash -ne $expected) { throw 'Expected the signed Spool 2.0.1 Windows archive' }
    if (!$Recompile) {
        # The two signing builds must embed byte-identical input. Moi's private
        # source-map IDs can vary from one source build to the next.
        $pin='cda183bef13f9e48bdb3266966cdbab1412b8f72b927460e6bd13f5a349d0dce'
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
    $archive="$env:MOI_SOURCE/build/release/studio.spool.transfer/transfer-1.14.3-windows-x64.zip"
    Expand-Archive -LiteralPath $archive -DestinationPath "$src/output"
    Copy-Item "$src/output/app.boot" dist/transfer.boot -Force
} finally {Pop-Location}

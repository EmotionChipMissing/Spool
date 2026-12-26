$ErrorActionPreference = 'Stop'
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    if (!$env:MOI_SOURCE) { throw 'Set MOI_SOURCE to the Moi 2.4.0 source directory.' }
    $cli = Join-Path $env:MOI_SOURCE 'moi.cmd'
    & $cli package device --format library
    if ($LASTEXITCODE) {throw 'Device package build failed.'}
    $device = Get-Content device/moi-package.json -Raw | ConvertFrom-Json
    $name = "spool-device-$($device.version).zip"
    Copy-Item (Join-Path $env:MOI_SOURCE "build/libraries/$name") "vendor/$name" -Force
    & $cli update "vendor/$name" --project . --target arm64-v8a
    if ($LASTEXITCODE) {throw 'Package pin update failed.'}
} finally {Pop-Location}

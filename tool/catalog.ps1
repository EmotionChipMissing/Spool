$ErrorActionPreference = 'Stop'
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    python -B tool/catalog.py
    if ($LASTEXITCODE) {throw 'Could not compile catalog'}
    & ./tool/android-tests.ps1
    foreach ($kind in 'tiles','symbols','artwork') {
        $fixture = if ($kind -eq 'tiles') {'templates'} else {$kind}
        $names = Get-Content "tests/fixtures/$fixture.json" -Raw | ConvertFrom-Json
        $numbers = 0..($names.Count-1)
        if ($kind -eq 'tiles') {
            $radio = foreach ($n in $numbers) {
                if ($names[$n][5] -eq 'RF & Comms') { "$n|$($names[$n][0])|$($names[$n][3])" }
            }
            Set-Content -LiteralPath 'verification/build/catalog/radio.txt' -Value $radio -Encoding ascii
        }
        New-Item -ItemType Directory -Force "assets/$kind" | Out-Null
        foreach ($n in $numbers) {
            Copy-Item -LiteralPath "verification/build/catalog/$kind/$n.png" -Destination "assets/$kind/$n.png"
        }
    }
    & "$env:MOI_SDK/jdk17.0.21_1/bin/java.exe" '-Djava.awt.headless=true' tool/RadioSheet.java
    if ($LASTEXITCODE) {throw 'Could not render the RF catalog sheet'}
} finally {Pop-Location}

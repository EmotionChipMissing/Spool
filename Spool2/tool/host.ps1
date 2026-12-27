$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $keys=[IO.File]::ReadAllText("$PWD/host/native/linux/bridge.c").Split('static void *attachKeys',[StringSplitOptions]::None)[0]
    $cert=[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD/tool/EmotionChipMissing.cer"))
    $script=[IO.File]::ReadAllText("$PWD/tool/handoff.ps1").Replace('@@CERT@@',$cert)
    $cpp=[IO.File]::ReadAllText("$PWD/tool/services.cpp.in").Replace('@@KEYS@@',$keys).Replace('@@SCRIPT@@',$script).Replace('@@LAUNCHER@@',[IO.File]::ReadAllText("$PWD/tool/launcher.cpp.in"))
    [IO.File]::WriteAllText("$PWD/host/native/windows/services.cpp",$cpp)
    & "$env:MOI_SOURCE/moi.cmd" publish host --output vendor
    if($LASTEXITCODE){throw 'Host packaging failed'}
    $version=(Get-Content host/moi-package.json -Raw|ConvertFrom-Json).version
    $file="vendor/spool-host-$version.zip"
    $pkg=[IO.File]::ReadAllText("$PWD/moi.json")|ConvertFrom-Json
    $pkg.dependencies | Add-Member -Force NoteProperty 'spool-host' ([ordered]@{source=$file;version=$version;sha256=(Get-FileHash $file).Hash.ToLowerInvariant()})
    [IO.File]::WriteAllText("$PWD/moi.json",($pkg|ConvertTo-Json -Depth 20)+"`n")
} finally {Pop-Location}


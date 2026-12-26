# Moi 2.4 accepts a package's Android resources but has no receiver entry.
# Add only the app-specific variant overlay during a build. Leave the SDK's main manifest intact.
param([switch]$Release)
$ErrorActionPreference='Stop'
$variant=if($Release){'release'}else{'debug'}
$source=Join-Path $PSScriptRoot 'widget/AndroidManifest.xml'
$dir=Join-Path $env:MOI_SOURCE "platforms/android/app/src/$variant"
$path=Join-Path $dir 'AndroidManifest.xml'
if(Test-Path -LiteralPath $path){throw "Existing Android variant manifest at $path. Use an unmodified Moi 2.4 SDK."}
$created=!(Test-Path -LiteralPath $dir)
if($created){New-Item -ItemType Directory -Path $dir|Out-Null}
[System.IO.File]::Copy($source,$path,$false)
try{
    $project=Split-Path $PSScriptRoot -Parent
    if($Release){& "$env:MOI_SOURCE/moi.cmd" build $project --target arm64-v8a --release}
    else{& "$env:MOI_SOURCE/moi.cmd" build $project --target arm64-v8a}
    if($LASTEXITCODE){throw 'Android build failed.'}
}finally{
    if((Get-FileHash $path).Hash -eq (Get-FileHash $source).Hash){
        Remove-Item -LiteralPath $path
        if($created -and !(Get-ChildItem -LiteralPath $dir -Force)){Remove-Item -LiteralPath $dir}
    }
}

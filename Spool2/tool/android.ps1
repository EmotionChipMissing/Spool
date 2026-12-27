# The overlay includes receiver declarations and app-local SDL input settings.
# Apply it to both build types without changing the SDK's main manifest.
param([switch]$Release)
$ErrorActionPreference='Stop'
$variant=if($Release){'release'}else{'debug'}
$source=Join-Path $PSScriptRoot 'widget/AndroidManifest.xml'
$dir=Join-Path $env:MOI_SOURCE "platforms/android/app/src/$variant"
$path=Join-Path $dir 'AndroidManifest.xml'
if(Test-Path -LiteralPath $path){throw "Existing Android variant manifest at $path. Use an unmodified Moi 2.12 SDK."}
$created=!(Test-Path -LiteralPath $dir)
if($created){New-Item -ItemType Directory -Path $dir|Out-Null}
$generated=@()
$res=Join-Path $dir 'res'
$createdRes=!(Test-Path -LiteralPath $res)
[System.IO.File]::Copy($source,$path,$false)
try{
    $project=Split-Path $PSScriptRoot -Parent
    # Keep Moi's default icon for unusual densities. Package the exact
    # launcher sizes under its resource name for the standard Android buckets.
    foreach($entry in (@{ldpi=36;mdpi=48;hdpi=72;xhdpi=96;xxhdpi=144;xxxhdpi=192}).GetEnumerator()){
        $folder=Join-Path $res "mipmap-$($entry.Key)"
        $file=Join-Path $folder 'moi_project.png'
        $original=Join-Path $project "assets/launcher/$($entry.Value).png"
        $fresh=!(Test-Path -LiteralPath $folder)
        if($fresh){New-Item $folder -ItemType Directory | Out-Null}
        [System.IO.File]::Copy($original,$file,$false)
        $generated+=@{file=$file;original=$original;folder=$folder;fresh=$fresh}
    }
    if($Release){& "$env:MOI_SOURCE/moi.cmd" build $project --target arm64-v8a --flavor stable --release}
    else{& "$env:MOI_SOURCE/moi.cmd" build $project --target arm64-v8a}
    if($LASTEXITCODE){throw 'Android build failed.'}
}finally{
    foreach($entry in $generated){
        if((Get-FileHash $entry.file).Hash -eq (Get-FileHash $entry.original).Hash){
            Remove-Item -LiteralPath $entry.file
            if($entry.fresh -and !(Get-ChildItem -LiteralPath $entry.folder -Force)){Remove-Item -LiteralPath $entry.folder}
        }
    }
    if($createdRes -and (Test-Path -LiteralPath $res) -and !(Get-ChildItem -LiteralPath $res -Force)){Remove-Item -LiteralPath $res}
    if((Get-FileHash $path).Hash -eq (Get-FileHash $source).Hash){
        Remove-Item -LiteralPath $path
        if($created -and !(Get-ChildItem -LiteralPath $dir -Force)){Remove-Item -LiteralPath $dir}
    }
}

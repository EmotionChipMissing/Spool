param([switch]$Verify,[string]$OutputRoot='dist',[switch]$Locked,[switch]$RecompileTransfer)
$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
    ./bridge/build.ps1 -Recompile:$RecompileTransfer
    python prepare.py
    if($LASTEXITCODE){throw 'Catalog staging failed'}
    Add-Type -AssemblyName System.Drawing
    $src=[Drawing.Bitmap]::new((Resolve-Path ../icon.png).Path)
    $img=[Drawing.Bitmap]::new($src,256,256)
    $data=[IO.MemoryStream]::new()
    $img.Save($data,[Drawing.Imaging.ImageFormat]::Png)
    $out=[IO.BinaryWriter]::new([IO.File]::Create("$PSScriptRoot/app.ico"))
    $out.Write([byte[]](0,0,1,0,1,0,0,0,0,0,1,0,32,0))
    $out.Write([int]$data.Length); $out.Write([int]22); $out.Write($data.ToArray())
    $out.Dispose(); $img.Dispose(); $src.Dispose(); $data.Dispose()
    $stage=[IO.Path]::GetFullPath((Join-Path $OutputRoot 'Spool'),$PSScriptRoot)
    $publishArgs=@()
    if ($Locked) { $publishArgs+='-p:RestoreLockedMode=true' }
    dotnet publish -c Release -o $stage -r win-x64 --self-contained @publishArgs
    if ($LASTEXITCODE) {throw 'Publish failed'}
    # WebView2 reads the site from disk. Check every staged file even on incremental builds.
    foreach($item in Get-ChildItem web -File -Recurse){
        $relative=[IO.Path]::GetRelativePath($PSScriptRoot,$item.FullName)
        $file=Join-Path $stage $relative
        if (!(Test-Path -LiteralPath $file) -or (Get-FileHash $item.FullName).Hash -ne (Get-FileHash $file).Hash) {
            throw "Desktop publish missing or altered $relative"
        }
    }
    if (!(Test-Path -LiteralPath (Join-Path $stage 'LICENSE'))) {throw 'Spool license missing'}
    if ($Verify) {
        $p=Start-Process -FilePath "$stage/Spool.exe" -ArgumentList '--self-test' -WindowStyle Hidden -PassThru
        if (!$p.WaitForExit(90000)) { $p.Kill(); throw 'Desktop checks timed out' }
        Get-Content "$env:TEMP/Spool-Windows-checks/result.txt"
        if ($p.ExitCode) {throw 'Desktop checks failed'}
    }
    $archive=Join-Path $OutputRoot 'Spool-Windows-x64.zip'
    Compress-Archive -Path $stage -DestinationPath $archive -Force
    Get-FileHash $archive
} finally { Pop-Location }

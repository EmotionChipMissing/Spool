param([string]$Release,[switch]$Live,[string]$Stage="$PSScriptRoot/../dist/Spool")
# Exercise the unchanged 1.14.1 updater and its detached apply worker. The
# replacement app receives --bridge-test so it cannot open a real user store.
$ErrorActionPreference='Stop'
if(!$Live -and !$Release){throw 'Use -Release <signed package directory> or -Live'}
$root=(New-Item -ItemType Directory -Path (Join-Path $env:TEMP ('SpoolUpgradeTest-'+[guid]::NewGuid().ToString('N')))).FullName
$app=Join-Path $root 'old'
$checks=Join-Path $root 'Spool-Windows-checks'
$cache=New-Item -ItemType Directory "$root/cache"
New-Item -ItemType File -Path "$root/test.marker","$root/bridge.marker"|Out-Null
function Start-Isolated([string]$exe,[string]$arguments) {
    $psi=[Diagnostics.ProcessStartInfo]::new($exe,$arguments)
    $psi.WorkingDirectory=Split-Path $exe -Parent
    $psi.Environment['TEMP']=$root
    $psi.Environment['TMP']=$root
    $psi.UseShellExecute=$false
    $psi.WindowStyle='Hidden'
    $psi.CreateNoWindow=$true
    $p=[Diagnostics.Process]::Start($psi)
    if(!$p.WaitForExit(780000)){$p.Kill($true);throw 'Upgrade timed out'}
    if($p.ExitCode){throw "Upgrade process failed $($p.ExitCode)"}
}
Copy-Item -LiteralPath $Stage -Destination "$root/seed" -Recurse
Copy-Item "$PSScriptRoot/seed-bridge.js" "$root/seed/web/test.js" -Force
Start-Isolated "$root/seed/Spool.exe" '--self-test'
dotnet publish "$PSScriptRoot/UpdateTests.csproj" -c Release -o $app -r win-x64 --self-contained -p:Version=1.14.1 -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true
if($LASTEXITCODE){throw 'Legacy updater test host build failed'}
if($Live){
    Start-Isolated "$app/Spool.exe" '--live'
}else{
    Copy-Item "$Release/Spool-Windows-x64.update.json" "$cache/ready.json"
    $hash=(Get-Content "$cache/ready.json" -Raw|ConvertFrom-Json).Sha256
    if($hash -cnotmatch '^[0-9a-f]{64}$'){throw 'Invalid manifest'}
    Copy-Item "$Release/Spool-Windows-x64-signed.zip" "$cache/$hash.zip"
    Start-Isolated "$app/Spool.exe" '--cached'
}
$end=(Get-Date).AddSeconds(90)
while(!(Test-Path "$root/worker.result") -and (Get-Date) -lt $end){Start-Sleep -Milliseconds 250}
if((Get-Content "$root/worker.result") -ne '0'){throw 'Replacement failed'}
$child=Get-Process -Id (Get-Content "$root/restarted") -ErrorAction SilentlyContinue
if($child -and !$child.WaitForExit(60000)){throw 'Bridge timed out'}
if((Get-Content "$checks/result.txt") -cne 'Ready 2'){throw 'Transfer failed'}
if((Get-Item "$app/Spool.exe").VersionInfo.ProductVersion.Split('+')[0] -ne '1.14.4'){throw 'Wrong bridge'}
Expand-Archive "$PSScriptRoot/../dist/runtime.zip" "$root/approved"
foreach($file in Get-ChildItem "$root/approved" -File -Recurse){
    $path=[IO.Path]::GetRelativePath("$root/approved",$file.FullName)
    if((Get-FileHash "$checks/Spool 2/$path").Hash -ne (Get-FileHash $file.FullName).Hash){throw "Wrong 2.0 payload at $path"}
}
Write-Output "PASS 1.14.1 updater -> 1.14.4 -> both records, verified 2.0.2 runtime in $root"

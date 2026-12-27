param([string]$Package="$PSScriptRoot/../dist/Spool")
# All writes use a disposable test folder and a random transfer job.
$ErrorActionPreference='Stop'
$root=(New-Item -ItemType Directory -Path (Join-Path $env:TEMP ('SpoolBridge-'+[guid]::NewGuid().ToString('N')))).FullName
$app=Join-Path $root 'Spool'
Copy-Item -LiteralPath $Package -Destination $app -Recurse
$checks="$root/Spool-Windows-checks"
$store="$checks/data"
function Assert-Bridge($condition,$name){
    if(!$condition){throw "FAILED $name"}
    Write-Output "PASS $name"
}
function Invoke-Bridge([string]$mode,[bool]$success=$true) {
    $psi=[Diagnostics.ProcessStartInfo]::new("$app/Spool.exe",$mode)
    $psi.WorkingDirectory=$app
    $psi.Environment['TEMP']=$root
    $psi.Environment['TMP']=$root
    $psi.UseShellExecute=$false
    $psi.WindowStyle='Hidden'
    $p=[Diagnostics.Process]::Start($psi)
    if(!$p.WaitForExit(60000)){$p.Kill($true);throw "Timeout in $mode"}
    $report=Get-Content -Raw -LiteralPath "$checks/result.txt"
    if(($p.ExitCode -eq 0) -ne $success){throw "$mode exit $($p.ExitCode) $report"}
    Write-Output ($report -split "\r?\n")[0]
}
function Set-Fixture {
    Copy-Item "$PSScriptRoot/seed-bridge.js" "$app/web/test.js" -Force
    Invoke-Bridge --self-test
    Copy-Item "$Package/web/test.js" "$app/web/test.js" -Force
}
Invoke-Bridge --bridge-test
Assert-Bridge ((Get-Content -Raw "$store/windows-v1.done") -ceq '0') 'Empty profile opens 2.0'
# An earlier launcher can be present if the owner updates again via --legacy.
$prior="$checks/Spool 2/.spool-bridge"
$oldMarker="91b0ac4007f28b62eeb3e1e5938e4385306ad44fcd753fe2a5c067e6a327bae4"
[IO.File]::WriteAllText($prior,$oldMarker)
Invoke-Bridge --bridge-test
Assert-Bridge ((Get-Content $prior) -ceq $oldMarker -and (Get-Content "$checks/Spool 2.0.2/.spool-bridge") -ceq "5a8b5de610a8e5104a0447d475a4d1b7cfc6cbf9df180d5e400daab5b037bb26") 'Side-by-side install leaves the earlier launcher intact'
$prior201="4f03b8aab826f74d31e76b43a797748af4da1570faebf4f862498d728fc2db10"
[IO.File]::WriteAllText($prior,$prior201)
Invoke-Bridge --bridge-test
Assert-Bridge ((Get-Content $prior) -ceq $prior201 -and (Test-Path "$checks/Spool 2.0.2/Spool.exe")) 'The 1.14.3 library launcher and the new Spool.exe coexist'
Move-Item -LiteralPath $store -Destination "$checks/empty"
Set-Fixture
Invoke-Bridge --bridge-test
$lib=ConvertFrom-Json -InputObject (Get-Content "$store/designs.json" -Raw) -NoEnumerate
$draft=ConvertFrom-Json -InputObject (Get-Content "$store/draft.json" -Raw) -NoEnumerate
$labels=$lib[3]
Assert-Bridge ($labels.Count -eq 2 -and $labels[0][0] -ceq 'Parts bin' -and $labels[1][8] -and $labels[1][0] -ceq 'الگو' -and $labels[1][3]) 'English label, Persian round template and saved order'
Assert-Bridge ($lib[1] -and $lib[4] -ceq 'M110' -and $lib[5] -and $lib[6] -eq 2 -and $lib[7]) 'Persian, model and theme'
Assert-Bridge ((Get-Content "$store/tools.json" -Raw) -match 'false,false,true' -and (Get-Content "$store/updates.json" -Raw) -match '^\[false,') 'Grid, ruler and update preferences'
$art=$labels[0][4]
$font=$art[0][14][13]
$png=$art[1][1]
Assert-Bridge (($art[0][1] -ceq 'ترانزیستور 1 kΩ') -and (Get-FileHash "$store/$font.font").Hash -eq (Get-FileHash "$app/web/content/fonts/DMSans.ttf").Hash) 'Mixed text and exact custom font bytes'
Assert-Bridge (($png -match '^[0-9-]+\.png$') -and (Get-Item "$store/$png").Length -gt 262144) 'Large image across multiple messages'
Assert-Bridge ($draft[0][0] -ceq 'Draft' -and $draft[0][7] -ceq $labels[0][7]) 'Recovered draft retains saved document link'
$hash=(Get-FileHash "$store/designs.json").Hash
Invoke-Bridge --bridge-test
Assert-Bridge ((Get-FileHash "$store/designs.json").Hash -eq $hash) 'Second launch skips migration'
Set-Fixture
Move-Item -LiteralPath $store -Destination "$checks/fresh"
New-Item -ItemType Directory -Path $store|Out-Null
'[3,false,[50,50,false],[["Existing",50,50,false,[],"Mine",0,"old",false]],"M220",false]' | Set-Content "$store/designs.json" -Encoding utf8NoBOM
'[["My open draft",50,50,false,[],"Mine",0,"",false],-1,[],false,"",false,true]' | Set-Content "$store/draft.json" -Encoding utf8NoBOM
$old=(Get-FileHash "$store/designs.json").Hash
$before=(Get-FileHash "$store/draft.json").Hash
'keep'|Set-Content "$store/existing.txt"
Move-Item -LiteralPath $store -Destination "$store.before-windows-v1"
Invoke-Bridge --bridge-test
$merge=ConvertFrom-Json -InputObject (Get-Content "$store/designs.json" -Raw) -NoEnumerate
Assert-Bridge ($merge[3].Count -eq 4 -and $merge[3][0][0] -ceq 'Existing' -and $merge[3][3][0] -ceq 'Draft' -and !$merge[5] -and (Get-Content "$store/existing.txt") -eq 'keep') 'Recover interrupted swap and merge into 2.x without losing settings'
Assert-Bridge ((Get-FileHash "$store/draft.json").Hash -eq $before -and (Get-FileHash "$store.before-windows-v1/designs.json").Hash -eq $old) 'Existing draft and pre-upgrade backup preserved'
Move-Item -LiteralPath $store -Destination "$checks/merged"
Move-Item -LiteralPath "$store.before-windows-v1" -Destination $store
'broken'|Set-Content "$store/designs.json"
Invoke-Bridge --bridge-test $false
Assert-Bridge ((Get-Content "$store/designs.json") -ceq 'broken' -and !(Test-Path "$store/windows-v1.done")) 'Corrupt target blocks migration without replacement'
Set-Fixture
Move-Item -LiteralPath $store -Destination "$checks/broken"
$root=(New-Item -ItemType Directory -Path "$root/catalog").FullName
$checks="$root/Spool-Windows-checks"
$store="$checks/data"
@'
async function selfTest(){
  for(const [i,d] of catalog.templates.entries()){
    await storage('put',{id:'demo'+i,doc:d,template:true,time:1000-i});
  }
  await host('done',{ok:true,report:'Catalog seeded'});
}
'@|Set-Content "$app/web/test.js" -Encoding utf8NoBOM
Invoke-Bridge --self-test
Copy-Item "$Package/web/test.js" "$app/web/test.js" -Force
Invoke-Bridge --bridge-test
$full=ConvertFrom-Json -InputObject (Get-Content "$store/designs.json" -Raw) -NoEnumerate
Assert-Bridge ($full[3].Count -eq 145 -and $full[3][0][0] -ceq 'Parts bin') 'All 145 templates migrate together'
Write-Output "Isolated checks completed in $root"

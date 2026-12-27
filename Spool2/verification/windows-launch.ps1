# Run in a Visual Studio Developer PowerShell. No user folders are opened.
$ErrorActionPreference='Stop'
$root=(New-Item -ItemType Directory -Path (Join-Path $env:TEMP ("Spool Rename "+[guid]::NewGuid().ToString('N')))).FullName
Push-Location $root
try {
    $cpp=Get-Content -Raw -LiteralPath "$PSScriptRoot/../tool/launcher.cpp.in"
    if(($cpp.Split('SHGetFolderPathW').Count -ne 2) -or $cpp.Contains('SHGetKnownFolderPath')){throw 'Check folder isolation'}
    Copy-Item "$PSScriptRoot/windows-launch.cpp" main.cpp
    Set-Content isolated-launcher.h $cpp.Replace('SHGetFolderPathW','testFolder') -Encoding utf8NoBOM
    & cl.exe /nologo /EHsc /std:c++17 /utf-8 main.cpp /Fe:next.exe ole32.lib shell32.lib windowsapp.lib
    if($LASTEXITCODE){throw 'compile'}
    $old=Join-Path $root 'next.exe'
    $new=Join-Path $root 'Spool.exe'
    $other=Join-Path $root 'Elsewhere\next.exe'
    $null=New-Item Desktop,Programs,Programs\Labels,Elsewhere -ItemType Directory
    Copy-Item $old $other
    $shell=New-Object -ComObject WScript.Shell
    $a=Join-Path $root 'Desktop\next.lnk'
    $b=Join-Path $root 'Programs\Labels\My Labels.lnk'
    $c=Join-Path $root 'Desktop\Unrelated.lnk'
    foreach($path in $a,$b,$c){
        $l=$shell.CreateShortcut($path)
        $l.TargetPath=if($path -eq $c){$other}else{$old}
        $l.Description='Labels'
        $l.WorkingDirectory=$root
        $l.Arguments='"test project.spool"'
        $l.IconLocation=if($path -eq $b){"$env:WINDIR\system32\shell32.dll,2"}else{"$old,0"}
        $l.Save()
    }
    $icon=$shell.CreateShortcut($b).IconLocation
    $foreign=(Get-FileHash $c).Hash
    function Invoke-SpoolFixture([string]$expect){
        Set-Content result 'pending'
        $p=Start-Process -FilePath $old -WindowStyle Hidden -WorkingDirectory $root -ArgumentList '"test project.spool"' -PassThru
        if(!$p.WaitForExit(20000) -or $p.ExitCode -ne 0 -or (Get-Content result) -ne $expect){throw "Launch failed, expected $expect"}
    }
    Set-Content Spool.exe 'foreign'
    Invoke-SpoolFixture fallback
    if((Get-Content Spool.exe) -ne 'foreign' -or !(Test-Path $a)){throw 'Overwrote sibling'}
    Move-Item -LiteralPath Spool.exe -Destination unrelated-file
    'PASS existing Spool.exe is never replaced'
    Set-Content broken 'test'
    Invoke-SpoolFixture fallback
    if((Test-Path $new) -or !(Test-Path $a)){throw 'Failed restart did not roll back'}
    Move-Item -LiteralPath broken -Destination recovered
    'PASS failed canonical launch rolls back'
    Invoke-SpoolFixture canonical
    $renamed=Join-Path $root 'Desktop\Spool.lnk'
    if((Test-Path $a) -or !(Test-Path $renamed) -or (Get-FileHash $c).Hash -ne $foreign){throw 'Incorrect rename or unrelated link'}
    foreach($path in $renamed,$b){
        $ln=$shell.CreateShortcut($path)
        if($ln.TargetPath -ne $new -or $ln.Arguments -cne '"test project.spool"' -or
           $ln.Description -ne 'Labels' -or $ln.WorkingDirectory -ne $root){throw "Invalid shortcut $path"}
    }
    if(!$shell.CreateShortcut($renamed).IconLocation.StartsWith($new) -or
        $shell.CreateShortcut($b).IconLocation -ne $icon){throw 'Incorrect shortcut icons'}
    'PASS Desktop and nested Programs shortcuts, arguments, custom icons and unrelated next.exe link'
    if(!((Get-Item -Force $old).Attributes -band [IO.FileAttributes]::Hidden) -or
       (Get-FileHash $old).Hash -ne (Get-FileHash $new).Hash){throw 'Missing signed compatibility path'}
    Invoke-SpoolFixture canonical
    'PASS repeated legacy launch and command line forwarding'
} finally {Pop-Location}

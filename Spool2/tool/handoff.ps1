# Embedded into the Windows service with the public verification certificate.
# No user-supplied code, URLs, paths of targets or command text.
$ErrorActionPreference='Stop'
try {
    $values=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('@@DATA@@'))|ConvertFrom-Json
    $path=[IO.Path]::GetFullPath($values[0])
    if([IO.Path]::GetFileName($path) -cne 'upgrade.zip'){throw 'archive'}
    $meta=Get-Content -Raw -LiteralPath ([IO.Path]::ChangeExtension($path,'json')) |ConvertFrom-Json
    if($meta.Version -cne $values[1] -or $meta.Sha256 -cne $values[2] -or
        $meta.Version -notmatch '^\d+\.\d+\.\d+$' -or [version]$meta.Version -le [version]$values[3] -or
        $meta.Sha256 -cnotmatch '^[0-9a-f]{64}$' -or $meta.Size -lt 1 -or $meta.Size -gt 67108864){throw 'manifest'}
    $cert=[Security.Cryptography.X509Certificates.X509Certificate2]::new([Convert]::FromBase64String('@@CERT@@'))
    $key=[Security.Cryptography.X509Certificates.RSACertificateExtensions]::GetRSAPublicKey($cert)
    $payload=[Text.Encoding]::ASCII.GetBytes((@('Spool/Windows/x64/1',$meta.Version,$meta.Size,$meta.Sha256,'') -join [char]10))
    if(!$key.VerifyData($payload,[Convert]::FromBase64String($meta.Signature),[Security.Cryptography.HashAlgorithmName]::SHA256,[Security.Cryptography.RSASignaturePadding]::Pkcs1)){throw 'signature'}
    $inputFile=[IO.File]::OpenRead($path)
    $digest=[Security.Cryptography.SHA256]::Create()
    try { $actual=[BitConverter]::ToString($digest.ComputeHash($inputFile)).Replace('-','') } finally { $digest.Dispose() }
    if($inputFile.Length -ne $meta.Size -or $actual -ne $meta.Sha256){throw 'checksum'}
    if('@@ACTION@@' -ne 'install'){exit 0}
    $app=Get-Process -Id @@PARENT@@
    if($app.ProcessName -notin 'Spool','next'){throw 'unexpected application'}
    $entry=if($app.ProcessName -eq 'Spool'){'Spool.exe'}else{'next.exe'}
    $root=[IO.Path]::GetDirectoryName($app.Path)
    $staging=New-Item -ItemType Directory -Path (Join-Path $root ('.upgrade-'+[Guid]::NewGuid().ToString('N')))
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [IO.Compression.ZipFile]::ExtractToDirectory($path,$staging.FullName)
    $inputFile.Dispose()
    # Keep the launcher's existing path for shortcuts and the 1.x migration helper.
    # Each signed archive must contain exactly one permitted application executable.
    $binary=@(Get-ChildItem -LiteralPath $staging.FullName -Filter '*.exe' -File -Force)
    if($binary.Count -ne 1 -or $binary[0].Name -notin 'Spool.exe','next.exe'){throw 'unexpected executable'}
    if($binary[0].Name -ne $entry){Rename-Item -LiteralPath $binary[0].FullName -NewName $entry}
    foreach($part in 'app.boot','petite.boot','SDL3.dll','content',$entry){
        if(!(Test-Path -LiteralPath (Join-Path $staging.FullName $part))){throw 'missing runtime'}
    }
    $parts=Get-ChildItem -LiteralPath $staging.FullName -Force
    foreach($part in $parts){
        if($part.Name -notmatch '^(content|Spool\.exe|next\.exe|[\w.-]+\.dll|app\.boot|petite\.boot|NOTICES\.txt)$'){throw 'unknown runtime file'}
    }
    $backup=New-Item -ItemType Directory -Path (Join-Path $root ('.previous-'+[Guid]::NewGuid().ToString('N')))
    $event=[Threading.EventWaitHandle]::OpenExisting('@@EVENT@@')
    $null=$event.Set()
    if(!$app.WaitForExit(90000)){throw 'still active'}
    $old=@()
    $new=@()
    try {
        foreach($part in $parts){
            $dest=Join-Path $root $part.Name
            if([IO.Path]::GetDirectoryName($dest) -ne $root){throw 'invalid target'}
            if(Test-Path -LiteralPath $dest){
                $item=Get-Item -LiteralPath $dest -Force
                if($item.Attributes -band [IO.FileAttributes]::ReparsePoint){throw 'link'}
                Move-Item -LiteralPath $item.FullName -Destination $backup.FullName
                $old+=$part.Name
            }
            Move-Item -LiteralPath $part.FullName -Destination $root
            $new+=$part.Name
        }
        Start-Process -FilePath (Join-Path $root $entry) -WorkingDirectory $root -WindowStyle Hidden
    } catch {
        foreach($file in $new){Move-Item -LiteralPath (Join-Path $root $file) -Destination $staging.FullName}
        foreach($file in $old){Move-Item -LiteralPath (Join-Path $backup.FullName $file) -Destination $root}
        throw
    }
} catch {exit (10+$_.InvocationInfo.ScriptLineNumber)}
exit 0

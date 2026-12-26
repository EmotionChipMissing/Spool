# Run on the signing PC after verifying the ZIP's GitHub attestation.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Archive,
    [Parameter(Mandatory)][string]$SourceCommit
)
$ErrorActionPreference='Stop'
$zip=Get-Item -LiteralPath $Archive
if($zip.Name -cne 'Spool-Windows-x64-signed.zip' -or $zip.Length -gt 128MB){throw 'Expected the signed Windows x64 ZIP'}
if ($SourceCommit -cnotmatch '^[a-f0-9]{40}$'){throw 'Expected the full build commit'}
$hash=(Get-FileHash -LiteralPath $zip.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
gh attestation verify $zip.FullName --repo EmotionChipMissing/Spool --source-digest $SourceCommit --signer-workflow EmotionChipMissing/Spool/.github/workflows/windows-sign.yml --deny-self-hosted-runners
if ($LASTEXITCODE){throw 'Could not verify GitHub provenance'}
$cer=Join-Path $PSScriptRoot 'EmotionChipMissing.cer'
if((Get-FileHash $cer).Hash -ne '711A20F250FBAE74BE827E7FC4F86DB6FEB8BE430D8FFAABB008E558F9CFF0A1'){throw 'Check publisher'}
$public=[Security.Cryptography.X509Certificates.X509Certificate2]::new($cer)
$temp=New-TemporaryFile
$temp=Rename-Item -LiteralPath $temp.FullName -NewName ($temp.Name+'.exe') -PassThru
try{
    $file=[IO.Compression.ZipFile]::OpenRead($zip.FullName)
    try{
        $entry=$file.GetEntry('Spool/Spool.exe')
        if (!$entry -or !$file.GetEntry('Spool/web/updates.js')){throw 'Missing Windows updater'}
        [IO.Compression.ZipFileExtensions]::ExtractToFile($entry,$temp.FullName,$true)
    }finally{$file.Dispose()}
    $info=[Diagnostics.FileVersionInfo]::GetVersionInfo($temp.FullName)
    $v=$info.ProductVersion.Split('+')[0]
    if ($v -notmatch '^\d+\.\d+\.\d+$' -or $info.ProductVersion -cne "$v+$SourceCommit" -or $info.CompanyName -cne 'EmotionChipMissing'){throw 'Wrong executable metadata'}
    if ((Get-AuthenticodeSignature -LiteralPath $temp.FullName).SignerCertificate.Thumbprint -ne $public.Thumbprint){throw 'Wrong publisher'}
}finally{Remove-Item -LiteralPath $temp.FullName}
if ((Get-FileHash -LiteralPath $zip.FullName).Hash -ne $hash){throw 'ZIP changed'}
$key=Get-Item "Cert:\CurrentUser\My\$($public.Thumbprint)"
$rsa=[Security.Cryptography.X509Certificates.RSACertificateExtensions]::GetRSAPrivateKey($key)
try{
    $data=[Text.Encoding]::ASCII.GetBytes("Spool/Windows/x64/1`n$v`n$($zip.Length)`n$hash`n")
    $signature=$rsa.SignData($data,[Security.Cryptography.HashAlgorithmName]::SHA256,[Security.Cryptography.RSASignaturePadding]::Pkcs1)
}finally{$rsa.Dispose()}
$path=Join-Path $zip.Directory.FullName 'Spool-Windows-x64.update.json'
[ordered]@{Version=$v;Size=$zip.Length;Sha256=$hash;Signature=[Convert]::ToBase64String($signature)} |
    ConvertTo-Json -Compress | Set-Content -LiteralPath $path -Encoding utf8NoBOM
Get-FileHash -LiteralPath $path

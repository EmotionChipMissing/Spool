# Windows SDK SignTool signs a digest locally. Only the public response travels back to CI.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateSet('Request','Sign','Attach')][string]$Mode,
    [Parameter(Mandatory)][string]$Exe,
    [Parameter(Mandatory)][string]$Work,
    [string]$Response
)
$ErrorActionPreference='Stop'
$tool=Get-ChildItem (Join-Path ${env:ProgramFiles(x86)} 'Windows Kits/10/bin/10.*/x64/signtool.exe') |
    Sort-Object { [version]$_.Directory.Parent.Name } -Descending | Select-Object -First 1
if (!$tool) { throw 'Install Windows SDK signing tools.' }
$public=Join-Path $PSScriptRoot 'EmotionChipMissing.cer'
$pin='711A20F250FBAE74BE827E7FC4F86DB6FEB8BE430D8FFAABB008E558F9CFF0A1'
if ((Get-FileHash $public).Hash -ne $pin) {throw 'Unexpected public certificate'}
$cert=[Security.Cryptography.X509Certificates.X509Certificate2]::new($public)
$inputFile=Get-Item -LiteralPath $Exe
if ($inputFile.Name -cne 'Spool.exe' -or $inputFile.VersionInfo.CompanyName -cne 'EmotionChipMissing' -or
    $inputFile.VersionInfo.ProductName -cne 'Spool') {throw 'Unexpected product or publisher'}
$folder=(New-Item -ItemType Directory -Force -Path $Work).FullName
$candidate=Join-Path $folder 'Spool.exe'
if ($candidate -eq $inputFile.FullName) {throw 'Choose a separate signing directory'}
# SignTool /dg modifies the PE file even before signing. Keep the build intact.
Copy-Item -LiteralPath $inputFile.FullName -Destination $candidate -Force
& $tool.FullName sign /fd SHA256 /f $public /d Spool /dg $folder $candidate
if ($LASTEXITCODE) {throw 'Digest generation failed'}
$digest="$candidate.dig"
$signature="$digest.signed"
if ($Mode -eq 'Request') {return}
if ($Mode -eq 'Sign') {
    # Never sign a supplied digest. Regenerate it from the verified executable above.
    if (!(Test-Path "Cert:\CurrentUser\My\$($cert.Thumbprint)")) {throw 'Local signing key unavailable'}
    # /sha1 selects the certificate by thumbprint. The file digest uses SHA-256.
    & $tool.FullName sign /fd SHA256 /sha1 $cert.Thumbprint /ds $digest
    if ($LASTEXITCODE) {throw 'Local signing failed'}
    $Response=[IO.File]::ReadAllText($signature).Trim()
}
if ($Response -cnotmatch '^[A-Za-z0-9+/]{683}=$') {throw 'Expected one RSA-4096 signature'}
$rsa=[Security.Cryptography.X509Certificates.RSACertificateExtensions]::GetRSAPublicKey($cert)
try {
    $ok=$rsa.VerifyHash([Convert]::FromBase64String([IO.File]::ReadAllText($digest)),
        [Convert]::FromBase64String($Response),[Security.Cryptography.HashAlgorithmName]::SHA256,
        [Security.Cryptography.RSASignaturePadding]::Pkcs1)
    if (!$ok) {throw 'Signature does not match this build'}
} finally {$rsa.Dispose()}
[IO.File]::WriteAllText($signature,$Response,[Text.Encoding]::ASCII)
& $tool.FullName sign /di $folder $candidate
if ($LASTEXITCODE) {throw 'Could not embed Authenticode signature'}
$embedded=Get-AuthenticodeSignature -LiteralPath $candidate
if ($embedded.SignerCertificate.Thumbprint -ne $cert.Thumbprint -or
    $embedded.Status -in 'NotSigned','HashMismatch') {throw 'Unexpected embedded signature'}
Write-Host "Spool.exe SHA-256 $((Get-FileHash -LiteralPath $candidate).Hash)"

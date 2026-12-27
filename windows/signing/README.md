# Verify Spool for Windows

The Windows release marked **self-signed** uses the publisher name **EmotionChipMissing**. Windows may display an unknown publisher or a SmartScreen warning. The self-signed certificate identifies a key, without independent verification of a legal identity. Leave your Windows trust settings unchanged.

## Before opening the ZIP

These instructions apply to the Windows 1.x migration launcher only. Download `Spool-Windows-x64-signed.zip` from the [1.14.4 Windows release](https://github.com/EmotionChipMissing/Spool/releases/tag/v1.14.4-windows). Verify the whole archive, including the offline editor in the web folder, with the [GitHub CLI](https://cli.github.com/).

```powershell
gh attestation verify Spool-Windows-x64-signed.zip --repo EmotionChipMissing/Spool --signer-workflow EmotionChipMissing/Spool/.github/workflows/windows-sign.yml --deny-self-hosted-runners
```

Look for a successful verification and the source commit linked from the release. You can require that exact commit with `--source-digest`. The [workflow](../../.github/workflows/windows-sign.yml) also attests the extracted executable, the public certificate and the Windows checksum file. Stop if verification fails.

For an additional check, download `SHA256SUMS-Windows.txt`, compare the ZIP hash to its entry and extract to a fresh folder. Compare the embedded signer's SHA-256 fingerprint with the one below.

```powershell
Get-FileHash Spool-Windows-x64-signed.zip -Algorithm SHA256
$sig = Get-AuthenticodeSignature .\Spool\Spool.exe
$sig.SignerCertificate.Subject
$sig.SignerCertificate.GetCertHashString('SHA256')
```

- Subject is `CN=EmotionChipMissing`.
- [Public certificate](EmotionChipMissing.cer) SHA-256 is `711A20F250FBAE74BE827E7FC4F86DB6FEB8BE430D8FFAABB008E558F9CFF0A1`.
- The signature covers Spool.exe. The GitHub attestation covers the complete ZIP. Comparing a fingerprint by itself does not verify a file's contents.

## Release process

1. The maintainer dispatches **Windows signing** on main with the signature field empty. GitHub builds the Windows candidate with a pinned SDK and a locked NuGet dependency graph.
2. On the signing PC, check the candidate run's commit, source changes and ZIP hash against the build log. Extract the candidate and run `Spool.exe --self-test`. Use the same commit of the signing script. The key must already exist in the current user's Windows personal certificate store.
3. Run `./windows/signing/Authenticode.ps1 -Mode Sign -Exe ./Spool/Spool.exe -Work ./local-sign` in PowerShell 7 with Windows SDK signing tools. The script signs a digest generated from the local executable. Compare `local-sign/Spool.exe.dig` to the candidate request. Keep the private key local.
4. Dispatch again on the same commit, passing only the public text in `local-sign/Spool.exe.dig.signed`. The workflow rebuilds, checks the response against that executable and embeds the signature with Microsoft SignTool. An independent verifier checks the result against the pinned certificate before GitHub issues build attestations.
5. Check the final executable against the locally signed copy and test the packaged build. On the signing PC run `./windows/signing/New-UpdateManifest.ps1 -Archive ./Spool-Windows-x64-signed.zip -SourceCommit <full-commit-id>`. This validates the attested archive and signs its version, size and SHA-256 with the same local key. The public JSON contains no private key.
6. Publish `Spool-Windows-x64.update.json` beside the ZIP, certificate, attestation bundle and checksums. Use a stable `vX.Y.Z-windows` tag for a Windows-only release and leave the GitHub latest release pointing at the Android APK. The Windows app also accepts a shared stable `vX.Y.Z` release with both update assets. The workflow has no permission to edit releases.

The updater pins the public key in each installed build. If the key changes without a transition signed by the old key, users will have to download the replacement manually.

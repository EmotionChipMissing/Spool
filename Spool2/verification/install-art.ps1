# Install the output of verification/gallery.moi from the isolated Moi host.
param([string]$Source = "$env:APPDATA/moi/SpoolGalleryAA/data")
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$assets = Join-Path $root 'assets'
$sizes = @(16,20,24,28,32,36,40,44,48,56,60,64,72,80,96,120,128,144,160,192,256)
$icons = Join-Path $assets 'launcher'
New-Item $icons -ItemType Directory -Force | Out-Null
$stream = [IO.MemoryStream]::new()
$ico = [IO.BinaryWriter]::new($stream)
try {
    $ico.Write([uint16]0)
    $ico.Write([uint16]1)
    $ico.Write([uint16]$sizes.Count)
    $offset = 6 + 16 * $sizes.Count
    foreach($n in $sizes) {
        $path = Join-Path $Source "icon-$n.png"
        Copy-Item -LiteralPath $path -Destination "$icons/$n.png" -Force
        $length = (Get-Item -LiteralPath $path).Length
        $ico.Write([byte]($n % 256))
        $ico.Write([byte]($n % 256))
        $ico.Write([uint16]0)
        $ico.Write([uint16]1)
        $ico.Write([uint16]32)
        $ico.Write([uint32]$length)
        $ico.Write([uint32]$offset)
        $offset += $length
    }
    foreach($n in $sizes) {
        $ico.Write([IO.File]::ReadAllBytes("$icons/$n.png"))
    }
    [IO.File]::WriteAllBytes("$root/icon.ico",$stream.ToArray())
} finally {
    $ico.Dispose()
    $stream.Dispose()
}
Copy-Item -LiteralPath "$Source/icon-512.png" -Destination "$root/icon.png" -Force
Copy-Item -LiteralPath "$Source/icon-512.png" -Destination "$assets/Spool.png" -Force
New-Item "$assets/medium-tiles" -ItemType Directory -Force | Out-Null
foreach ($size in 192,288) {
    Copy-Item -LiteralPath "$Source/roll-$size.png" -Destination "$assets/roll-$size.png" -Force
}
foreach ($i in 0..144) {
    Copy-Item -LiteralPath "$Source/medium-$i.png" -Destination "$assets/medium-tiles/$i.png" -Force
    Copy-Item -LiteralPath "$Source/$i.png" -Destination "$assets/tiles/$i.png" -Force
    Copy-Item -LiteralPath "$Source/small-$i.png" -Destination "$assets/desktop-tiles/$i.png" -Force
}

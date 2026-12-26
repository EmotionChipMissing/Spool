# Compile a display-size PNG texture from the original Spool artwork.
# 576 x 576 keeps it in Moi's automatic PNG texture cache alongside text and tiles.
param([Parameter(Mandatory=$true)][string]$Source)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$sourceImage = [Drawing.Image]::FromFile((Resolve-Path $Source))
$texture = [Drawing.Bitmap]::new(576,576,[Drawing.Imaging.PixelFormat]::Format32bppArgb)
$graphics = [Drawing.Graphics]::FromImage($texture)
try {
    $graphics.CompositingMode = [Drawing.Drawing2D.CompositingMode]::SourceCopy
    $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $graphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $graphics.DrawImage($sourceImage,0,0,576,576)
    $texture.Save((Join-Path $PSScriptRoot '../assets/roll.png'),[Drawing.Imaging.ImageFormat]::Png)
} finally {
    $graphics.Dispose()
    $texture.Dispose()
    $sourceImage.Dispose()
}

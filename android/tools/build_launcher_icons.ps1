$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$repoRoot = Split-Path $PSScriptRoot -Parent
$sourcePath = Join-Path $repoRoot 'artwork/launcher/source.jpg'
$sourceImage = [System.Drawing.Image]::FromFile($sourcePath)

# Keep the entire supplied image and add black space for circular launcher masks.
# The subject's ear tips, tail and feet fit inside the visible circle.
$visibleCrop = [System.Drawing.RectangleF]::new(-100, -110, 1600, 1600)
# Adaptive icons use a 108dp layer with the central 72dp visible viewport.
# Extend the source crop by 18dp per side so the visible framing matches legacy icons.
$adaptiveCrop = [System.Drawing.RectangleF]::new(-500, -510, 2400, 2400)

function Export-Icon([int]$size, [System.Drawing.RectangleF]$crop, [string]$path) {
    $bitmap = [System.Drawing.Bitmap]::new($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    try {
        $graphics.Clear([System.Drawing.Color]::Black)
        $graphics.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
        $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
        $graphics.DrawImage($sourceImage, [System.Drawing.RectangleF]::new(0, 0, $size, $size), $crop, [System.Drawing.GraphicsUnit]::Pixel)
        $bitmap.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    } finally {
        $graphics.Dispose()
        $bitmap.Dispose()
    }
}

try {
    $scales = @{mdpi=1; hdpi=1.5; xhdpi=2; xxhdpi=3; xxxhdpi=4}
    foreach ($variant in @('main', 'nightly')) {
        foreach ($density in $scales.Keys) {
            $resDir = Join-Path $repoRoot "app/src/$variant/res/mipmap-$density"
            New-Item -ItemType Directory -Force $resDir | Out-Null
            Export-Icon ([int](48 * $scales[$density])) $visibleCrop (Join-Path $resDir 'ic_launcher.png')
            Export-Icon ([int](108 * $scales[$density])) $adaptiveCrop (Join-Path $resDir 'ic_launcher_foreground.png')
        }
    }
    Export-Icon 512 $visibleCrop (Join-Path $repoRoot 'app/src/main/ic_launcher-web.png')
    Export-Icon 512 $visibleCrop (Join-Path $repoRoot 'artwork/launcher/icon-preview.png')
    @{
        original_file = 'source.jpg'
        original_sha256 = (Get-FileHash $sourcePath -Algorithm SHA256).Hash.ToLowerInvariant()
        visible_source_crop = @(-100,-110,1600,1600)
        adaptive_source_crop = @(-500,-510,2400,2400)
        adaptive_layer_dp = 108
        adaptive_visible_dp = 72
        opaque = $true
        padding_color = '#000000'
        source_fully_preserved = $true
        circular_mask_safe = $true
        source_redrawn = $false
    } | ConvertTo-Json -Depth 3 | Set-Content -Encoding utf8 (Join-Path $repoRoot 'artwork/launcher/metadata.json')
} finally {
    $sourceImage.Dispose()
}
Write-Output 'Updated photo launcher icons for five densities in main and nightly variants.'

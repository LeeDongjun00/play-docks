$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$repoRoot = Split-Path $PSScriptRoot -Parent
$inputImage = [System.Drawing.Image]::FromFile((Join-Path $repoRoot 'app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png'))
$preview = [System.Drawing.Bitmap]::new(896, 344)
$graphics = [System.Drawing.Graphics]::FromImage($preview)
$font = [System.Drawing.Font]::new('Segoe UI', 14)
$brush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(220, 229, 238))
try {
    $graphics.Clear([System.Drawing.Color]::FromArgb(20, 27, 38))
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    for ($i=0; $i -lt 3; $i++) {
        $x = 32 + 288 * $i
        $shape = [System.Drawing.Drawing2D.GraphicsPath]::new()
        if ($i -eq 0) {
            $shape.AddRectangle([System.Drawing.Rectangle]::new($x,24,256,256))
        } elseif ($i -eq 1) {
            $shape.AddEllipse($x,24,256,256)
        } else {
            $shape.AddArc($x,24,112,112,180,90)
            $shape.AddArc(($x+144),24,112,112,270,90)
            $shape.AddArc(($x+144),168,112,112,0,90)
            $shape.AddArc($x,168,112,112,90,90)
            $shape.CloseFigure()
        }
        $state = $graphics.Save()
        $graphics.SetClip($shape)
        $graphics.DrawImage($inputImage,[System.Drawing.RectangleF]::new($x,24,256,256),[System.Drawing.RectangleF]::new(72,72,288,288),[System.Drawing.GraphicsUnit]::Pixel)
        $graphics.Restore($state)
        $graphics.DrawString(@('Square','Circle','Rounded square')[$i],$font,$brush,($x+24),297)
        $shape.Dispose()
    }
    $preview.Save((Join-Path $repoRoot 'artwork/launcher/mask-preview.png'),[System.Drawing.Imaging.ImageFormat]::Png)
} finally {
    $graphics.Dispose(); $preview.Dispose(); $font.Dispose(); $brush.Dispose(); $inputImage.Dispose()
}

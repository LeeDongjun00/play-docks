$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$repoRoot = Split-Path $PSScriptRoot -Parent
$sourcePath = Join-Path $repoRoot 'app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png'
$sourceImage = [System.Drawing.Image]::FromFile($sourcePath)
$path = [System.Drawing.Drawing2D.GraphicsPath]::new()
$font = [System.Drawing.FontFamily]::new('Segoe UI')
$textFormat = [System.Drawing.StringFormat]::GenericTypographic
$strings = [xml](Get-Content (Join-Path $repoRoot 'app/src/main/res/values/strings.xml') -Raw)
$appDisplayName = ($strings.resources.string | Where-Object { $_.name -eq 'app_name' }).InnerText
if ([string]::IsNullOrWhiteSpace($appDisplayName)) { throw 'Missing app_name resource.' }
$path.AddString($appDisplayName, $font, [int][System.Drawing.FontStyle]::Bold, 30, [System.Drawing.PointF]::new(0,0), $textFormat)
$bounds = $path.GetBounds()
$scale = [Math]::Min(180 / $bounds.Width, 28 / $bounds.Height)
$offsetX = (200 - $bounds.Width * $scale) / 2
$offsetY = (80 - $bounds.Height * $scale) / 2
$culture = [System.Globalization.CultureInfo]::InvariantCulture
function Number([double]$value) { return $value.ToString('0.###', $culture) }
function Point([System.Drawing.PointF]$value) {
    return (Number (($value.X - $bounds.X)*$scale+$offsetX)) + ',' + (Number (($value.Y - $bounds.Y)*$scale+$offsetY))
}
$points = $path.PathPoints
$types = $path.PathTypes
$data = [System.Text.StringBuilder]::new()
for ($i=0; $i -lt $points.Length; $i++) {
    $kind = $types[$i] -band 7
    if ($kind -eq 0) {
        [void]$data.Append('M' + (Point $points[$i]))
    } elseif ($kind -eq 1) {
        [void]$data.Append('L' + (Point $points[$i]))
    } elseif ($kind -eq 3) {
        [void]$data.Append('C' + (Point $points[$i]) + ' ' + (Point $points[$i+1]) + ' ' + (Point $points[$i+2]))
        $i += 2
    } else {
        throw "Unsupported outline path point type: $kind"
    }
    if (($types[$i] -band 128) -ne 0) { [void]$data.Append('Z') }
}
$vector = @"
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="200dp" android:height="80dp"
    android:viewportWidth="200" android:viewportHeight="80">
    <path android:fillColor="#F4F5F6" android:fillType="evenOdd"
        android:pathData="$data" />
</vector>
"@
[IO.File]::WriteAllText((Join-Path $repoRoot 'app/src/main/res/drawable/nintendods_wordmark.xml'), $vector+"`n", [Text.UTF8Encoding]::new($false))

# Preview uses the same adaptive photo layer and the exact vector outline above.
# System splash positions can vary with OS and window insets; this is not a device screenshot.
$preview = [System.Drawing.Bitmap]::new(1280,802)
$graphics = [System.Drawing.Graphics]::FromImage($preview)
$brush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(244,245,246))
try {
    $graphics.Clear([System.Drawing.Color]::Black)
    $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $dp = 1280 / (3040 / 2.5)
    $iconSize = [single](288*$dp)
    $graphics.DrawImage($sourceImage, [System.Drawing.RectangleF]::new((1280-$iconSize)/2,(802-$iconSize)/2,$iconSize,$iconSize))
    $matrix = [System.Drawing.Drawing2D.Matrix]::new()
    $matrix.Translate(-$bounds.X,-$bounds.Y)
    $matrix.Scale([single]($scale*$dp),[single]($scale*$dp),[System.Drawing.Drawing2D.MatrixOrder]::Append)
    $matrix.Translate([single]((1280-200*$dp)/2+$offsetX*$dp),[single](802-48*$dp-80*$dp+$offsetY*$dp),[System.Drawing.Drawing2D.MatrixOrder]::Append)
    $path.Transform($matrix)
    $graphics.FillPath($brush,$path)
    New-Item -ItemType Directory -Force (Join-Path $repoRoot 'artwork/splash') | Out-Null
    $preview.Save((Join-Path $repoRoot 'artwork/splash/splash-preview.png'),[System.Drawing.Imaging.ImageFormat]::Png)
    $matrix.Dispose()
} finally {
    $sourceImage.Dispose(); $path.Dispose(); $font.Dispose(); $textFormat.Dispose()
    $graphics.Dispose(); $brush.Dispose(); $preview.Dispose()
}
Write-Output 'Updated native splash wordmark and matching landscape preview.'

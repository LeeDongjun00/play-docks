param([Parameter(Mandatory = $true)][string]$ApkPath)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path $PSScriptRoot -Parent
$workspaceRoot = Split-Path $repoRoot -Parent
$deliveryRoot = [System.IO.Path]::GetFullPath((Join-Path $workspaceRoot 'dist'))
$resolvedApk = (Resolve-Path -LiteralPath $ApkPath).Path
if ([System.IO.Path]::GetDirectoryName($resolvedApk) -ne $deliveryRoot -or [System.IO.Path]::GetExtension($resolvedApk) -ne '.apk') {
    throw 'The shortcut must reference the latest APK in the delivery folder.'
}
$iconPath = Join-Path $repoRoot 'artwork\launcher\NintendoDs.ico'
# Wrap the existing launcher PNG bytes in a Windows multi-resolution ICO container.
# No crop, recoloring, or image generation is performed.
$images = foreach ($density in @('mdpi', 'hdpi', 'xhdpi', 'xxhdpi', 'xxxhdpi')) {
    $pngPath = Join-Path $repoRoot "app\src\main\res\mipmap-$density\ic_launcher.png"
    $pngBytes = [System.IO.File]::ReadAllBytes($pngPath)
    $sizeBytes = $pngBytes[16..19]
    if ([BitConverter]::IsLittleEndian) { [Array]::Reverse($sizeBytes) }
    $size = [BitConverter]::ToInt32($sizeBytes, 0)
    if ($size -lt 1 -or $size -gt 256) { throw 'Invalid Windows icon size.' }
    [pscustomobject]@{ Size = $size; Bytes = $pngBytes }
}
$stream = [System.IO.File]::Create($iconPath)
$writer = [System.IO.BinaryWriter]::new($stream)
try {
    $writer.Write([uint16]0); $writer.Write([uint16]1); $writer.Write([uint16]$images.Count)
    $offset = 6 + 16 * $images.Count
    foreach ($image in $images) {
        $dimension = if ($image.Size -eq 256) { 0 } else { $image.Size }
        $writer.Write([byte]$dimension); $writer.Write([byte]$dimension)
        $writer.Write([byte]0); $writer.Write([byte]0)
        $writer.Write([uint16]1); $writer.Write([uint16]32)
        $writer.Write([uint32]$image.Bytes.Length); $writer.Write([uint32]$offset)
        $offset += $image.Bytes.Length
    }
    foreach ($image in $images) { $writer.Write([byte[]]$image.Bytes) }
} finally { $writer.Dispose(); $stream.Dispose() }
$shortcutPath = Join-Path $deliveryRoot 'NintendoDs 설치.lnk'
$shell = New-Object -ComObject WScript.Shell
$shortcut = $shell.CreateShortcut($shortcutPath)
$shortcut.TargetPath = $resolvedApk
$shortcut.WorkingDirectory = $deliveryRoot
$shortcut.IconLocation = "$iconPath,0"
$shortcut.Description = 'NintendoDs Y700 최신 APK 설치 파일'
$shortcut.Save()
$check = $shell.CreateShortcut($shortcutPath)
if ($check.TargetPath -ne $resolvedApk -or $check.IconLocation -ne "$iconPath,0") { throw 'Shortcut verification failed.' }
[pscustomobject]@{ Shortcut = $shortcutPath; Target = $check.TargetPath; Icon = $check.IconLocation }

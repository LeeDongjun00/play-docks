[CmdletBinding()]
param([string]$Serial, [string]$Adb)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
if (!$Adb) { $Adb = "$repo/.toolchain/android-sdk/platform-tools/adb.exe" }
if (!(Test-Path $Adb)) { throw 'ADB is missing. Pass -Adb with its full path.' }
$targetArgs = @()
if ($Serial) { $targetArgs = @('-s', $Serial) }
& $Adb @targetArgs get-state
if ($LASTEXITCODE -ne 0) { throw 'Connect and authorize one device, or pass -Serial.' }
$output = Join-Path $repo ('diagnostics/' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
New-Item -ItemType Directory -Force $output | Out-Null
$properties = @('ro.product.manufacturer', 'ro.product.model', 'ro.product.device',
    'ro.soc.manufacturer', 'ro.soc.model', 'ro.product.cpu.abilist',
    'ro.build.version.release', 'ro.build.version.sdk', 'ro.build.fingerprint')
$deviceInfo = foreach ($property in $properties) {
    $value = & $Adb @targetArgs shell getprop $property
    if ($LASTEXITCODE -ne 0) { throw "Failed to read $property" }
    "$property=$value"
}
$deviceInfo | Set-Content "$output/device.txt" -Encoding utf8
foreach ($service in @('display', 'thermalservice')) {
    & $Adb @targetArgs shell dumpsys $service 2>&1 | Set-Content "$output/$service.txt" -Encoding utf8
}
& $Adb @targetArgs shell dumpsys gfxinfo dev.psp.y700 | Set-Content "$output/gfxinfo.txt" -Encoding utf8
& $Adb @targetArgs shell dumpsys package dev.psp.y700 | Set-Content "$output/package.txt" -Encoding utf8
$appPid = ((& $Adb @targetArgs shell pidof -s dev.psp.y700) -join '').Trim()
if ($appPid -match '^\d+$') {
    & $Adb @targetArgs logcat -d -t 3000 "--pid=$appPid" | Set-Content "$output/app-logcat.txt" -Encoding utf8
} else {
    'App is not running. Launch it and collect again for app logs.' | Set-Content "$output/app-logcat.txt"
}
Write-Output "Saved locally: $output"

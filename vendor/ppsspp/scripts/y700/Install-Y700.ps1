[CmdletBinding()]
param([string]$Serial, [string]$Adb)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
if (!$Adb) { $Adb = "$repo/.toolchain/android-sdk/platform-tools/adb.exe" }
if (!(Test-Path $Adb)) { throw 'ADB is missing. Pass -Adb with its full path.' }
$apk = "$repo/dist/PSP-Y700-preview1-arm64.apk"
if (!(Test-Path $apk)) { throw 'Build the APK first with Build-Y700.ps1.' }
$targetArgs = @()
if ($Serial) { $targetArgs = @('-s', $Serial) }
& $Adb @targetArgs get-state
if ($LASTEXITCODE -ne 0) { throw 'Connect one Android device and authorize USB debugging, or pass -Serial.' }
$abi = & $Adb @targetArgs shell getprop ro.product.cpu.abilist
if ($LASTEXITCODE -ne 0 -or $abi -notmatch 'arm64-v8a') { throw 'An ARM64 Android device is required.' }
& $Adb @targetArgs install -r $apk
if ($LASTEXITCODE -ne 0) { throw 'APK installation failed.' }
& $Adb @targetArgs shell am start -n dev.psp.y700/org.ppsspp.ppsspp.PpssppActivity
if ($LASTEXITCODE -ne 0) { throw 'App launch failed.' }

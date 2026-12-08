[CmdletBinding()]
param([string]$Apk, [string]$AndroidHome = $env:ANDROID_HOME)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
if (!$Apk) { $Apk = "$repo/dist/PSP-Y700-preview1-arm64.apk" }
if (!$AndroidHome) { $AndroidHome = "$repo/.toolchain/android-sdk" }
if (!$env:JAVA_HOME) {
    $env:JAVA_HOME = (Get-ChildItem "$repo/.toolchain/java" -Directory | Select-Object -First 1).FullName
}
$python = "$repo/.toolchain/python/python.exe"
if (!(Test-Path $python)) { $python = 'python' }
& $python "$repo/tests/y700/verify_apk.py" $Apk
if ($LASTEXITCODE -ne 0) { throw 'APK content verification failed.' }
$tools = "$AndroidHome/build-tools/36.0.0"
$badging = & "$tools/aapt2.exe" dump badging $Apk
if ($LASTEXITCODE -ne 0) { throw 'APK manifest inspection failed.' }
if (($badging -join "`n") -notmatch "package: name='dev.psp.y700'") { throw 'Wrong Android package ID.' }
if (($badging -join "`n") -notmatch "application-label:'PSP Y700 Preview'") { throw 'Wrong app label.' }
$badging | Select-String "^package:|^application-label:|^native-code:|^launchable-activity:"
& "$tools/apksigner.bat" verify --verbose $Apk
if ($LASTEXITCODE -ne 0) { throw 'APK signature verification failed.' }
& "$tools/zipalign.exe" -c -P 16 -v 4 $Apk | Select-Object -Last 1
if ($LASTEXITCODE -ne 0) { throw 'APK ZIP alignment verification failed.' }

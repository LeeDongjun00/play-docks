[CmdletBinding()]
param(
    [string]$AndroidSdk = $env:ANDROID_HOME,
    [string]$PspSdk = $AndroidSdk,
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$Python = 'python',
    [string]$Gradle,
    [ValidateRange(1,32)][int]$Jobs = 6,
    [switch]$Offline,
    [switch]$Lint,
    [ValidateSet('All', 'Nds', 'GameBoy', 'Psp', 'Switch')][string]$Core = 'All',
    [switch]$TestsOnly,
    [switch]$SideBySide
)
$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
$Work = Join-Path $Root '.build'
$profile = $Core.ToLowerInvariant()
if ($SideBySide -and $profile -ne 'all') { throw '-SideBySide is for the integrated All profile.' }
$packageProfile = if ($SideBySide) { 'preview' } else { $profile }
if (!$AndroidSdk -or !$JavaHome) {
    throw 'Set AndroidSdk and JavaHome. See the project README.'
}
$AndroidSdk = (Resolve-Path -LiteralPath $AndroidSdk).Path
$env:ANDROID_HOME = $AndroidSdk
$env:JAVA_HOME = (Resolve-Path -LiteralPath $JavaHome).Path
$env:ANDROID_USER_HOME = Join-Path $Work 'android-user'
$env:GRADLE_USER_HOME = Join-Path $Work 'gradle'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
if (!$Gradle) { $Gradle = Join-Path $Root 'android\gradlew.bat' }
$Gradle = (Resolve-Path -LiteralPath $Gradle).Path
if (!$TestsOnly) { $Python = (Get-Command $Python -ErrorAction Stop).Source }

function Run($Program, [string[]]$Arguments) {
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Program failed with exit code $LASTEXITCODE" }
}

function Assert-Hash($Path, $Sha256) {
    if ((Get-FileHash -Algorithm SHA256 -LiteralPath $Path).Hash -ne $Sha256) {
        throw "SHA-256 mismatch: $Path"
    }
}

function Configure-Android($Sdk, $Ndk, $Source, $Binary, [string[]]$Options) {
    $cmake = Join-Path $Sdk 'cmake\3.22.1\bin\cmake.exe'
    Run $cmake (@('-S', $Source, '-B', $Binary, '-G', 'Ninja',
        "-DCMAKE_MAKE_PROGRAM=$Sdk/cmake/3.22.1/bin/ninja.exe",
        "-DCMAKE_TOOLCHAIN_FILE=$Sdk/ndk/$Ndk/build/cmake/android.toolchain.cmake",
        '-DANDROID_ABI=arm64-v8a','-DANDROID_PLATFORM=android-24',
        '-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON','-DCMAKE_BUILD_TYPE=Release') + $Options)
}

$lockId = [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData(
    [Text.Encoding]::UTF8.GetBytes($Root.ToLowerInvariant())))
$buildLock = [Threading.Mutex]::new($false, "Local\PlayDockBuild-$lockId")
$acquired = $false
try {
    try {
        $acquired = $buildLock.WaitOne()
    } catch [Threading.AbandonedMutexException] {
        $acquired = $true
    }
    New-Item -ItemType Directory -Force $Work, $env:ANDROID_USER_HOME | Out-Null
    if ($profile -in @('all', 'gameboy') -and !$TestsOnly) {
        . (Join-Path $PSScriptRoot 'cores/gameboy.ps1')
        Build-GameBoyCore
    }
    if ($profile -in @('all', 'psp') -and !$TestsOnly) {
        if (!$PspSdk) { throw 'Set PspSdk to the SDK containing the PSP NDK.' }
        $PspSdk = (Resolve-Path -LiteralPath $PspSdk).Path
        . (Join-Path $PSScriptRoot 'cores/psp.ps1')
        Build-PspCore
    }
    if ($profile -in @('all', 'switch') -and !$TestsOnly) {
        . (Join-Path $PSScriptRoot 'cores/switch.ps1')
        Stage-SwitchCore
    }

    Push-Location -LiteralPath (Join-Path $Root 'android')
    try {
        $gradleArgs = @(':app:testGitHubProdDebugUnitTest', "-Pplaydock.core=$profile",
            '--console=plain', "--max-workers=$Jobs",
            '-Dorg.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8',
            '-Pkotlin.compiler.execution.strategy=in-process')
        if (!$TestsOnly) { $gradleArgs = @(':app:assembleGitHubProdDebug') + $gradleArgs }
        if ($Offline) { $gradleArgs += '--offline' }
        if ($SideBySide) { $gradleArgs += '-Pplaydock.preview=true' }
        if ($Lint) {
            $gradleArgs += ':app:lintGitHubProdDebug'
            if ($profile -in @('all', 'switch')) { $gradleArgs += ':eden:lintDebug' }
        }
        Run $Gradle $gradleArgs
    } finally {
        Pop-Location
    }

    if ($TestsOnly) { return }

    $appBuild = Join-Path $Root 'android/app/build'
    if ($packageProfile -ne 'all') { $appBuild = Join-Path $appBuild "core-$packageProfile" }
    $apk = Join-Path $appBuild 'outputs/apk/gitHubProd/debug/app-gitHub-prod-debug.apk'
    $buildTools = Join-Path $AndroidSdk 'build-tools\37.0.0'
    Run (Join-Path $buildTools 'apksigner.bat') @('verify', '--verbose', $apk)
    Run (Join-Path $buildTools 'zipalign.exe') @('-c', '-P', '16', '4', $apk)
    Run $Python @((Join-Path $PSScriptRoot 'verify-apk.py'), $apk, '--core', $profile)
    $dist = Join-Path $Root 'dist'
    New-Item -ItemType Directory -Force $dist | Out-Null
    $apkName = if ($packageProfile -eq 'all') { 'play-dock-arm64.apk' } else { "play-dock-$packageProfile-arm64.apk" }
    $destination = Join-Path $dist $apkName
    Copy-Item -LiteralPath $apk -Destination $destination -Force
    $hash = (Get-FileHash -LiteralPath $destination -Algorithm SHA256).Hash.ToLowerInvariant()
    "$hash  $apkName" | Set-Content -LiteralPath "$destination.sha256" -Encoding ascii
    Get-Item -LiteralPath $destination
} finally {
    if ($acquired) { $buildLock.ReleaseMutex() }
    $buildLock.Dispose()
}

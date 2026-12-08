[CmdletBinding()]
param(
    [string]$AndroidSdk = $env:ANDROID_HOME,
    [string]$PspSdk = $AndroidSdk,
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$Python = 'python',
    [string]$Gradle,
    [ValidateRange(1,32)][int]$Jobs = 6,
    [switch]$Offline,
    [switch]$Lint
)
$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
$Work = Join-Path $Root '.build'
if (!$AndroidSdk -or !$PspSdk -or !$JavaHome) {
    throw 'Set AndroidSdk, PspSdk, and JavaHome. See the project README.'
}
$AndroidSdk = (Resolve-Path -LiteralPath $AndroidSdk).Path
$PspSdk = (Resolve-Path -LiteralPath $PspSdk).Path
$env:ANDROID_HOME = $AndroidSdk
$env:JAVA_HOME = (Resolve-Path -LiteralPath $JavaHome).Path
$env:ANDROID_USER_HOME = Join-Path $Work 'android-user'
$env:GRADLE_USER_HOME = Join-Path $Work 'gradle'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
if (!$Gradle) { $Gradle = Join-Path $Root 'android\gradlew.bat' }
$Gradle = (Resolve-Path -LiteralPath $Gradle).Path
$Python = (Get-Command $Python -ErrorAction Stop).Source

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

New-Item -ItemType Directory -Force $Work, $env:ANDROID_USER_HOME | Out-Null
$archive = Join-Path $Root 'vendor\mgba-0.10.5.tar.gz'
Assert-Hash $archive '91D6FBD32ABCBDF030D58D3F562DE25EBBC9D56040D513FF8E5C19BEE9DACF14'
$mgba = Join-Path $Work 'mgba-0.10.5'
Run tar.exe @('-xf', $archive, '-C', $Work)
$cmakeFile = Join-Path $mgba 'CMakeLists.txt'
Add-Content -LiteralPath $cmakeFile -Value "`nset_target_properties(mgba_libretro PROPERTIES PREFIX lib OUTPUT_NAME playdock_mgba)"
$mgbaBuild = Join-Path $Work 'mgba-arm64'
Configure-Android $AndroidSdk '28.0.13004108' $mgba $mgbaBuild @(
    '-DBUILD_LIBRETRO=ON','-DBUILD_QT=OFF','-DBUILD_SDL=OFF','-DBUILD_SHARED=OFF',
    '-DBUILD_STATIC=OFF','-DDISABLE_DEPS=ON','-DBUILD_TEST=OFF'
)
Run (Join-Path $AndroidSdk 'cmake\3.22.1\bin\cmake.exe') @(
    '--build', $mgbaBuild, '--target', 'mgba_libretro', '--parallel', "$Jobs"
)

$pspNdk = '29.0.14206865'
$pspBuild = Join-Path $Work 'ppsspp-arm64'
Configure-Android $PspSdk $pspNdk (Join-Path $Root 'vendor\ppsspp') $pspBuild @(
    '-DANDROID_STL=c++_shared', '-DPPSSPP_Y700_PROFILE=ON', '-DUSE_DISCORD=OFF',
    "-DPYTHON_EXECUTABLE=$Python"
)
Run (Join-Path $PspSdk 'cmake\3.22.1\bin\cmake.exe') @(
    '--build', $pspBuild, '--target', 'ppsspp_jni', '--parallel', "$Jobs"
)
$pspJni = Join-Path $Work 'ppsspp-jni\arm64-v8a'
$edenJni = Join-Path $Work 'eden-jni\lib\arm64-v8a'
New-Item -ItemType Directory -Force $pspJni, $edenJni | Out-Null
Copy-Item -LiteralPath (Join-Path $pspBuild 'libppsspp_jni.so') -Destination $pspJni -Force
Copy-Item -LiteralPath (Join-Path $PspSdk "ndk\$pspNdk\toolchains\llvm\prebuilt\windows-x86_64\sysroot\usr\lib\aarch64-linux-android\libc++_shared.so") -Destination $pspJni -Force
$eden = Get-Content -Raw -LiteralPath (Join-Path $Root 'vendor\eden-arm64\sha256.json') | ConvertFrom-Json
foreach ($entry in $eden.PSObject.Properties) {
    $file = Join-Path $Root ('vendor\eden-arm64\' + $entry.Name)
    Assert-Hash $file $entry.Value
    Copy-Item -LiteralPath $file -Destination $edenJni -Force
}

Push-Location -LiteralPath (Join-Path $Root 'android')
try {
    $gradleArgs = @(':app:assembleGitHubProdDebug', ':app:testGitHubProdDebugUnitTest',
        '--console=plain', "--max-workers=$Jobs",
        '-Dorg.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8',
        '-Pkotlin.compiler.execution.strategy=in-process')
    if ($Offline) { $gradleArgs += '--offline' }
    if ($Lint) { $gradleArgs += @(':app:lintGitHubProdDebug', ':eden:lintDebug') }
    Run $Gradle $gradleArgs
} finally {
    Pop-Location
}

$apk = Join-Path $Root 'android\app\build\outputs\apk\gitHubProd\debug\app-gitHub-prod-debug.apk'
$buildTools = Join-Path $AndroidSdk 'build-tools\37.0.0'
Run (Join-Path $buildTools 'apksigner.bat') @('verify', '--verbose', $apk)
Run (Join-Path $buildTools 'zipalign.exe') @('-c', '-P', '16', '4', $apk)
Run $Python @((Join-Path $PSScriptRoot 'verify-apk.py'), $apk)
$dist = Join-Path $Root 'dist'
New-Item -ItemType Directory -Force $dist | Out-Null
$destination = Join-Path $dist 'play-dock-arm64.apk'
Copy-Item -LiteralPath $apk -Destination $destination -Force
$hash = (Get-FileHash -LiteralPath $destination -Algorithm SHA256).Hash.ToLowerInvariant()
"$hash  play-dock-arm64.apk" | Set-Content -LiteralPath "$destination.sha256" -Encoding ascii
Get-Item -LiteralPath $destination

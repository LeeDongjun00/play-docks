[CmdletBinding()]
param(
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$AndroidHome = $env:ANDROID_HOME,
    [ValidateRange(1, 16)][int]$Workers = 4,
    [switch]$Lint
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
if (!$JavaHome) {
    $JavaHome = (Get-ChildItem "$repo/.toolchain/java" -Directory | Select-Object -First 1).FullName
}
if (!$AndroidHome) { $AndroidHome = "$repo/.toolchain/android-sdk" }
if (!(Test-Path "$JavaHome/bin/java.exe")) { throw 'Set JAVA_HOME to JDK 17 or newer.' }
if (!(Test-Path "$AndroidHome/platforms/android-36/android.jar")) { throw 'Android SDK platform 36 is required. See Y700-README.md.' }
$env:JAVA_HOME = $JavaHome
$env:ANDROID_HOME = $AndroidHome
$env:ANDROID_SDK_ROOT = $AndroidHome
$env:GRADLE_USER_HOME = "$repo/.toolchain/gradle-home"
if (Test-Path "$repo/.toolchain/python/python.exe") {
    $env:PATH = "$repo/.toolchain/python;$env:PATH"
}
Push-Location $repo
try {
    $tasks = @(':android:assembleY700Optimized')
    if ($Lint) { $tasks += ':android:lintY700Optimized' }
    & ./gradlew.bat @tasks --no-daemon "--max-workers=$Workers" --console=plain
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed ($LASTEXITCODE)." }
    $apk = Get-ChildItem "$repo/android/build/outputs/apk/y700/optimized/*.apk" | Select-Object -First 1
    if (!$apk) { throw 'APK output is missing.' }
    New-Item -ItemType Directory -Force "$repo/dist" | Out-Null
    $output = "$repo/dist/PSP-Y700-preview1-arm64.apk"
    Copy-Item -LiteralPath $apk.FullName -Destination $output -Force
    $hash = (Get-FileHash $output -Algorithm SHA256).Hash.ToLowerInvariant()
    "$hash  PSP-Y700-preview1-arm64.apk" | Set-Content "$output.sha256" -Encoding ascii
    Write-Output "APK: $output"
    Write-Output "SHA256: $hash"
} finally { Pop-Location }

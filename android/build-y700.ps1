param([switch]$IncludeEmulator)
$ErrorActionPreference = 'Stop'
$projectDir = $PSScriptRoot
$taskTools = Join-Path (Split-Path -Parent $projectDir) 'build-tools'
if (-not $env:JAVA_HOME) {
    $bundledJdk = Join-Path $taskTools 'jdk-21.0.13+9'
    if (Test-Path -LiteralPath $bundledJdk) { $env:JAVA_HOME = $bundledJdk }
}
if (-not $env:JAVA_HOME) { throw 'Set JAVA_HOME to a JDK 21 installation.' }
if (Test-Path -LiteralPath (Join-Path $taskTools 'gradle-home')) {
    $env:GRADLE_USER_HOME = Join-Path $taskTools 'gradle-home'
    $env:ANDROID_USER_HOME = Join-Path $taskTools 'android-user'
}
$buildArgs = @(':app:testGitHubProdDebugUnitTest', ':app:assembleGitHubProdDebug', '--console=plain', '--max-workers=4', '-Dorg.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8')
if (-not $IncludeEmulator) { $buildArgs += '-Py700.arm64Only=true' }
Push-Location -LiteralPath $projectDir
try {
    & .\gradlew.bat @buildArgs
    if ($LASTEXITCODE -ne 0) { throw "Build failed: $LASTEXITCODE" }
    $outputDir = Join-Path $projectDir 'dist'
    New-Item -ItemType Directory -Path $outputDir -Force | Out-Null
    Copy-Item -LiteralPath (Join-Path $projectDir 'app\build\outputs\apk\gitHubProd\debug\app-gitHub-prod-debug.apk') -Destination (Join-Path $outputDir 'melonDS-Y700-debug.apk') -Force
    Write-Output (Join-Path $outputDir 'melonDS-Y700-debug.apk')
} finally { Pop-Location }

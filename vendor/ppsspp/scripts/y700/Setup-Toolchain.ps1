[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$cache = "$repo/.toolchain/downloads"
New-Item -ItemType Directory -Force $cache | Out-Null
function Get-VerifiedArchive([string]$Url, [string]$File, [string]$Sha256) {
    if (!(Test-Path $File)) { Invoke-WebRequest -Uri $Url -OutFile $File }
    if ((Get-FileHash $File -Algorithm SHA256).Hash -ne $Sha256) {
        throw "Checksum mismatch: $File. Remove this file and retry."
    }
}
Get-VerifiedArchive 'https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13%2B9/OpenJDK21U-jdk_x64_windows_hotspot_21.0.13_9.zip' "$cache/jdk.zip" 'a4dbaa05fca4bd89d84584e58c459bd732efebb1722af80ab13c6516832004f9'
if (!(Test-Path "$repo/.toolchain/java/jdk-21.0.13+9/bin/java.exe")) {
    Expand-Archive "$cache/jdk.zip" "$repo/.toolchain/java" -Force
}
Get-VerifiedArchive 'https://www.python.org/ftp/python/3.12.10/python-3.12.10-embed-amd64.zip' "$cache/python.zip" '4acbed6dd1c744b0376e3b1cf57ce906f9dc9e95e68824584c8099a63025a3c3'
if (!(Test-Path "$repo/.toolchain/python/python.exe")) {
    Expand-Archive "$cache/python.zip" "$repo/.toolchain/python" -Force
}
Get-VerifiedArchive 'https://dl.google.com/android/repository/commandlinetools-win-15859902_latest.zip' "$cache/cmdline.zip" '90ae805d20434428bffcb699c290860f19bb5f66a67e6b330067e3de801fb04a'
$sdk = "$repo/.toolchain/android-sdk"
if (!(Test-Path "$sdk/cmdline-tools/latest/bin/sdkmanager.bat")) {
    Expand-Archive "$cache/cmdline.zip" "$repo/.toolchain/cmdline" -Force
    New-Item -ItemType Directory -Force "$sdk/cmdline-tools" | Out-Null
    Move-Item -LiteralPath "$repo/.toolchain/cmdline/cmdline-tools" -Destination "$sdk/cmdline-tools/latest"
}
$env:JAVA_HOME = "$repo/.toolchain/java/jdk-21.0.13+9"
# SDK Manager shows the licenses for any missing packages and requests acceptance.
& "$sdk/cmdline-tools/latest/bin/sdkmanager.bat" "--sdk_root=$sdk" 'platform-tools' 'platforms;android-36' 'build-tools;36.0.0' 'ndk;29.0.14206865' 'cmake;3.22.1'
if ($LASTEXITCODE -ne 0) { throw 'SDK installation failed.' }
Write-Output "Toolchain ready in $repo/.toolchain"

param(
    [switch]$LauncherOnly,
    [switch]$Offline,
    [ValidatePattern('^[0-9a-fA-F]{40}$')][string]$SigningThumbprint
)
$ErrorActionPreference = 'Stop'
if ($SigningThumbprint) {
    $certificate = Get-ChildItem Cert:\CurrentUser\My,Cert:\LocalMachine\My -CodeSigningCert |
        Where-Object { $_.Thumbprint -eq $SigningThumbprint -and $_.HasPrivateKey -and
            $_.NotBefore -le (Get-Date) -and $_.NotAfter -gt (Get-Date) } |
        Select-Object -First 1
    if (!$certificate) { throw 'Requested code signing certificate is unavailable or expired.' }
}
function Set-PlayDockSignature([string]$Path) {
    if (!$SigningThumbprint) { return }
    $signature = Set-AuthenticodeSignature -FilePath $Path -Certificate $certificate -HashAlgorithm SHA256
    if ($signature.Status -ne 'Valid') { throw "Signing failed: $($signature.StatusMessage)" }
}
$root = Split-Path -Parent $PSScriptRoot
$work = Join-Path $root '.build/pc'
$framework = Join-Path $env:WINDIR 'Microsoft.NET/Framework64/v4.0.30319'
New-Item -ItemType Directory -Force -Path $work,(Join-Path $root 'dist') | Out-Null
$refs = @('System.dll','System.Core.dll','System.Xml.dll','System.Xml.Linq.dll','System.Windows.Forms.dll',
    'System.Xaml.dll','WPF/WindowsBase.dll','WPF/PresentationCore.dll','WPF/PresentationFramework.dll')
$compilerArgs = $refs | ForEach-Object { "/reference:$framework/$_" }
$compilerArgs += @("/resource:$PSScriptRoot/Theme.xaml,Theme.xaml",
    "/resource:$root/android/app/src/main/assets/playdock/console-shelf.png,consoles.png",
    "/out:$work/play-dock.exe")
$sources = (Get-ChildItem -LiteralPath $PSScriptRoot -Filter '*.cs').FullName
& "$framework/csc.exe" /nologo /target:winexe /platform:x64 /optimize+ /codepage:65001 @compilerArgs @sources
if ($LASTEXITCODE) { throw 'Launcher compilation failed' }
Set-PlayDockSignature "$work/play-dock.exe"
if ($LauncherOnly) { return }

function Get-VerifiedPackage([string]$Name, [string]$Url, [string]$Hash) {
    $path = Join-Path $work $Name
    if (!(Test-Path -LiteralPath $path)) {
        if ($Offline) { throw "Missing package: $Name" }
        & curl.exe -fsSL --retry 2 -o "$path.part" $Url
        if ($LASTEXITCODE) { throw "Cannot download $Name" }
        if ((Get-FileHash "$path.part").Hash -ne $Hash) { throw "Unverified download: $Name" }
        Move-Item -LiteralPath "$path.part" -Destination $path
    }
    if ((Get-FileHash $path).Hash -ne $Hash) { throw "Checksum mismatch: $Name" }
}

$hostUrl = 'https://buildbot.libretro.com'
Get-VerifiedPackage 'RetroArch.7z' "$hostUrl/stable/1.22.2/windows/x86_64/RetroArch.7z" 'B2139B1D0F9D4526DC6B5CE23CBB3EFDC766096FA6F2C3DF016818B486AC6372'
Get-VerifiedPackage 'PPSSPP.zip' "$hostUrl/assets/system/PPSSPP.zip" '8094FC09A04997726AE95E4C7B64DC5EB3A0A7C882EC79F9D2293B2050F1A3AD'
Get-VerifiedPackage 'Eden.zip' 'https://stable.eden-emu.dev/v0.2.1/Eden-Windows-v0.2.1-amd64-msvc-standard.zip' 'FF498E5DA9630216926AC3CBE9FB493B14930665C728A40A8F5B59507FDD7EBF'
Get-VerifiedPackage 'inno.exe' 'https://github.com/jrsoftware/issrc/releases/download/is-7_1_1/innosetup-7.1.1-x64.exe' '8A5A6711C3766A6E5FB74F280BA0E3551E719CE94538D901FDBD1F8F9920B3F0'
$cores = @{
    'mgba' = 'D20AACBFDACDE0D9F4974291B43B3819AA19E15E54ECE361ABB5364F61A93CE3'
    'melondsds' = '579C59E73D39A34963BEBE8B9291F2FBC087EE61E0469447CE61DBB9C9D04AFC'
    'ppsspp' = 'A46C96E174D1364E041EE9B7D895CA9EDB4BBBE1C14DA0228E1ACD2C1048A3ED'
}
function Expand-Package([string]$Archive, [string]$Destination) {
    New-Item -ItemType Directory -Force -Path "$stage/$Destination" | Out-Null
    & tar.exe -xf "$work/$Archive" -C "$stage/$Destination"
    if ($LASTEXITCODE) { throw "Cannot extract $Archive" }
}
foreach ($core in $cores.Keys) {
    $file = $core + '_libretro.dll.zip'
    Get-VerifiedPackage $file "$hostUrl/nightly/windows/x86_64/latest/$file" $cores[$core]
}
if (!(Test-Path "$work/Inno/ISCC.exe")) {
    $tool = Start-Process "$work/inno.exe" -WindowStyle Hidden -Wait -PassThru -ArgumentList @(
        '/PORTABLE=1','/VERYSILENT','/SUPPRESSMSGBOXES','/NORESTART',('/DIR="' + $work + '\Inno"'))
    if ($tool.ExitCode) { throw 'Inno Setup initialization failed' }
}
$stageName = 'package-' + [guid]::NewGuid().ToString('N')
$stage = (New-Item -ItemType Directory -Path (Join-Path $work $stageName)).FullName
try {
    Copy-Item -LiteralPath "$work/play-dock.exe" -Destination $stage
    foreach ($core in $cores.Keys) { Expand-Package ($core + '_libretro.dll.zip') 'cores' }
    Expand-Package 'RetroArch.7z' 'ra'
    Expand-Package 'PPSSPP.zip' 'system'
    Expand-Package 'Eden.zip' 'eden'
    & "$work/Inno/ISCC.exe" /Q "/DWork=$stage" "$PSScriptRoot/setup.iss"
    if ($LASTEXITCODE) { throw 'Installer build failed' }
} finally {
    $expected = Join-Path (Resolve-Path -LiteralPath $work).Path $stageName
    if ((Resolve-Path -LiteralPath $stage).Path -eq $expected -and
        !((Get-Item -LiteralPath $stage).Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        Remove-Item -LiteralPath $stage -Recurse -Force
    }
}
$installer = Get-Item "$root/dist/play-dock-windows-x64-setup.exe"
Set-PlayDockSignature $installer.FullName
$hash = (Get-FileHash $installer.FullName).Hash.ToLowerInvariant()
Set-Content -LiteralPath "$($installer.FullName).sha256" -Value "$hash  $($installer.Name)" -Encoding ascii
$installer.FullName

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$workspace = Split-Path -Parent $repo
$delivery = Join-Path $workspace 'dist'
$apk = Join-Path $repo 'app\build\outputs\apk\gitHubProd\debug\app-gitHub-prod-debug.apk'
$log = Join-Path $workspace 'build-tools\build-cheat-component-full.log'
if (-not (Select-String -LiteralPath $log -SimpleMatch 'BUILD SUCCESSFUL' -Quiet)) { throw 'Build checks have not passed.' }
$metadata = Get-Content -Raw -LiteralPath (Join-Path (Split-Path -Parent $apk) 'output-metadata.json') | ConvertFrom-Json
if ($metadata.elements[0].versionCode -ne 52) { throw 'Unexpected build version.' }
$tests = 0
$failures = 0
Get-ChildItem -LiteralPath (Join-Path $repo 'app\build\test-results\testGitHubProdDebugUnitTest') -Filter 'TEST-*.xml' | ForEach-Object {
    [xml]$suite = Get-Content -Raw -LiteralPath $_.FullName
    $tests += [int]$suite.testsuite.tests
    $failures += [int]$suite.testsuite.failures + [int]$suite.testsuite.errors
}
if ($failures -ne 0 -or $tests -lt 53) { throw 'Unit tests have not passed.' }
$sourceImage = Join-Path $repo 'artwork\cheats\pokeball-original.png'
$resourceImage = Join-Path $repo 'app\src\main\res\drawable-nodpi\button_cheat_pokeball.png'
if ((Get-FileHash -LiteralPath $sourceImage).Hash -ne (Get-FileHash -LiteralPath $resourceImage).Hash) { throw 'Image source mismatch.' }
$report = [ordered]@{
    versionCode = 52
    versionName = $metadata.elements[0].versionName
    package = $metadata.applicationId
    apkSha256 = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
    unitTests = $tests
    testFailures = $failures
    nativeArm64Build = 'passed'
    lint = 'passed; 509 warnings, 210 existing errors filtered by existing baseline'
    supportedGame = 'IPGK-9DF0F2A8'
    catalogSourceDate = '2026-10-31'
    catalogCheats = 592
    catalogGroups = 48
    pokemonChoices = 493
    moveChoices = 467
    configuredRecipes = 15
    imageOriginalUnmodified = $true
    addedComponent = 'BUTTON_CHEAT_MENU'
    sourceCoreChanges = 'AREngine.h: public RunCheatOnce wrapper; existing interpreter unchanged'
    realDeviceGameplayVerified = $false
    androidUiDeviceTested = $false
}
$reportText = $report | ConvertTo-Json -Depth 6
$reportText | Set-Content -LiteralPath (Join-Path $repo 'CHEATS_VERIFICATION.json') -Encoding utf8NoBOM
$reportText | Set-Content -LiteralPath (Join-Path $delivery 'cheats-verification.json') -Encoding utf8NoBOM
Copy-Item -LiteralPath $apk -Destination (Join-Path $delivery 'NintendoDs-Y700-arm64-cheats.apk') -Force
Copy-Item -LiteralPath (Join-Path $repo 'CHEATS.ko.md') -Destination (Join-Path $delivery 'README.cheats.ko.md') -Force

Add-Type -AssemblyName System.IO.Compression
$archive = Join-Path $delivery 'NintendoDs-cheats-source.zip'
$fileStream = [System.IO.File]::Create($archive)
$zip = [System.IO.Compression.ZipArchive]::new($fileStream, [System.IO.Compression.ZipArchiveMode]::Create)
$pruned = @('.git', '.gradle', '.cxx', 'dist', 'build', '__pycache__')
function Add-SourceDirectory([string]$directory) {
    foreach ($item in Get-ChildItem -LiteralPath $directory -Force) {
        if ($item.PSIsContainer) {
            if ($item.Name -notin $pruned) { Add-SourceDirectory $item.FullName }
        } elseif ($item.Name -notin @('.git', 'local.properties') -and $item.Extension -notin @('.jks', '.keystore', '.apk', '.log', '.pyc')) {
            $relative = [System.IO.Path]::GetRelativePath($repo, $item.FullName).Replace('\', '/')
            [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $item.FullName, "melonDS-y700/$relative", [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
        }
    }
}
try { Add-SourceDirectory $repo } finally { $zip.Dispose(); $fileStream.Dispose() }
$check = [System.IO.Compression.ZipFile]::OpenRead($archive)
try {
    foreach ($name in @('melonDS-y700/app/src/main/assets/cheats/soulsilver_ko.json', 'melonDS-y700/melonDS-android-lib/src/AREngine.h', 'melonDS-y700/CHEATS.ko.md')) {
        if (-not $check.GetEntry($name)) { throw "Missing source entry: $name" }
    }
    $apkArchive = [System.IO.Compression.ZipFile]::OpenRead($apk)
    try {
        if (-not $apkArchive.GetEntry('assets/cheats/soulsilver_ko.json')) { throw 'Catalog missing from APK.' }
        if (-not $apkArchive.GetEntry('lib/arm64-v8a/libmelonDS-android-frontend.so')) { throw 'Native library missing.' }
        $catalogReader = [System.IO.StreamReader]::new($apkArchive.GetEntry('assets/cheats/soulsilver_ko.json').Open())
        try { $catalog = $catalogReader.ReadToEnd() | ConvertFrom-Json } finally { $catalogReader.Dispose() }
        if ($catalog.entries.Count -ne 592 -or $catalog.pokemon.Count -ne 493 -or $catalog.moves.Count -ne 467) { throw 'Packaged data count mismatch.' }
    } finally { $apkArchive.Dispose() }
} finally { $check.Dispose() }
Write-Output $reportText
Get-Item -LiteralPath (Join-Path $delivery 'NintendoDs-Y700-arm64-cheats.apk'), $archive | Select-Object FullName,Length

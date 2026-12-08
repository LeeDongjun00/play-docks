function Build-GameBoyCore {
    $archive = Join-Path $Root 'vendor\mgba-0.10.5.tar.gz'
    $archiveHash = '91D6FBD32ABCBDF030D58D3F562DE25EBBC9D56040D513FF8E5C19BEE9DACF14'
    Assert-Hash $archive $archiveHash
    $mgba = Join-Path $Work 'mgba-0.10.5'
    $cmakeFile = Join-Path $mgba 'CMakeLists.txt'
    $stamp = Join-Path $mgba '.playdock-archive-sha256'
    if (!(Test-Path -LiteralPath $cmakeFile) -or !(Test-Path -LiteralPath $stamp) -or
        (Get-Content -LiteralPath $stamp -TotalCount 1) -ne $archiveHash) {
        Run tar.exe @('-xf', $archive, '-C', $Work)
        Set-Content -LiteralPath $stamp -Value $archiveHash -Encoding ascii
    }
    if (!(Select-String -LiteralPath $cmakeFile -SimpleMatch 'OUTPUT_NAME playdock_mgba' -Quiet)) {
        Add-Content -LiteralPath $cmakeFile -Value "`nset_target_properties(mgba_libretro PROPERTIES PREFIX lib OUTPUT_NAME playdock_mgba)"
    }
    $mgbaBuild = Join-Path $Work 'mgba-arm64'
    Configure-Android $AndroidSdk '28.0.13004108' $mgba $mgbaBuild @(
        '-DBUILD_LIBRETRO=ON','-DBUILD_QT=OFF','-DBUILD_SDL=OFF','-DBUILD_SHARED=OFF',
        '-DBUILD_STATIC=OFF','-DDISABLE_DEPS=ON','-DBUILD_TEST=OFF'
    )
    Run (Join-Path $AndroidSdk 'cmake\3.22.1\bin\cmake.exe') @(
        '--build', $mgbaBuild, '--target', 'mgba_libretro', '--parallel', "$Jobs"
    )
}

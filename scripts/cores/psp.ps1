function Build-PspCore {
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
    $toolchain = Join-Path $PspSdk "ndk\$pspNdk\toolchains\llvm\prebuilt\windows-x86_64"
    $strip = Join-Path $toolchain 'bin\llvm-strip.exe'
    New-Item -ItemType Directory -Force $pspJni | Out-Null
    Run $strip @('--strip-unneeded', '-o', (Join-Path $pspJni 'libppsspp_jni.so'),
        (Join-Path $pspBuild 'libppsspp_jni.so'))
    Run $strip @('--strip-unneeded', '-o', (Join-Path $pspJni 'libc++_shared.so'),
        (Join-Path $toolchain 'sysroot\usr\lib\aarch64-linux-android\libc++_shared.so'))
}

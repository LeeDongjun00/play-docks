[CmdletBinding()]
param([string]$AndroidHome = $env:ANDROID_HOME)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
if (!$AndroidHome) { $AndroidHome = "$repo/.toolchain/android-sdk" }
$clang = "$AndroidHome/ndk/29.0.14206865/toolchains/llvm/prebuilt/windows-x86_64/bin/clang++.exe"
if (!(Test-Path $clang)) { throw 'NDK r29 is required.' }
New-Item -ItemType Directory -Force "$repo/.toolchain/tests" | Out-Null
$output = "$repo/.toolchain/tests/y700-profile.wasm"
$object = "$repo/.toolchain/tests/y700-profile.o"
& $clang --target=wasm32 -std=c++17 -O1 -Wall -Wextra -Werror -nostdlib -fno-exceptions -fno-rtti -fno-builtin "-I$repo" "$repo/tests/y700/profile_test.cpp" -c -o $object
if ($LASTEXITCODE -ne 0) { throw 'Profile test compilation failed.' }
& (Join-Path (Split-Path $clang) 'wasm-ld.exe') --no-entry --export=RunY700ProfileTests $object -o $output
if ($LASTEXITCODE -ne 0) { throw 'Profile test linking failed.' }
& node "$PSScriptRoot/run-profile-test.cjs" $output
if ($LASTEXITCODE -ne 0) { throw 'Profile regression test failed.' }

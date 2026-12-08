function Stage-SwitchCore {
    $edenJni = Join-Path $Work 'eden-jni\lib\arm64-v8a'
    New-Item -ItemType Directory -Force $edenJni | Out-Null
    $eden = Get-Content -Raw -LiteralPath (Join-Path $Root 'vendor\eden-arm64\sha256.json') | ConvertFrom-Json
    foreach ($entry in $eden.PSObject.Properties) {
        $file = Join-Path $Root ('vendor\eden-arm64\' + $entry.Name)
        Assert-Hash $file $entry.Value
        Copy-Item -LiteralPath $file -Destination $edenJni -Force
    }
}

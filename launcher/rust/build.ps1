$ErrorActionPreference='Stop'
$oldPath = $env:Path
try {
    $tools = Join-Path (rustc +stable-gnu --print sysroot) 'lib/rustlib/x86_64-pc-windows-gnu/bin/self-contained'
    $env:Path = "$tools;$oldPath"
    cargo +stable-gnu build --release --offline --manifest-path "$PSScriptRoot/Cargo.toml"
    if ($LASTEXITCODE) { throw 'Rust build failed' }
} finally { $env:Path = $oldPath }

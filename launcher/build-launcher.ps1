$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$output = Join-Path $root 'build\launcher'
$www = Join-Path $output 'www'
$clientMods = Join-Path $output 'clientmods'
$compiler = 'C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe'

New-Item -ItemType Directory -Path $www -Force | Out-Null
New-Item -ItemType Directory -Path $clientMods -Force | Out-Null
Copy-Item (Join-Path $PSScriptRoot 'index.html') $www -Force
Copy-Item (Join-Path $PSScriptRoot 'styles.css') $www -Force
Copy-Item (Join-Path $PSScriptRoot 'app.js') $www -Force
Copy-Item (Join-Path $PSScriptRoot 'manifest.json') $www -Force
Copy-Item (Join-Path $PSScriptRoot 'assets') (Join-Path $www 'assets') -Recurse -Force
$clientJar = Join-Path $root 'build\libs\triple_t_client-1.0.0.jar'
if (!(Test-Path -LiteralPath $clientJar)) { throw "Build the client jar first: $clientJar" }
Copy-Item -LiteralPath $clientJar -Destination $clientMods -Force

Add-Type -AssemblyName System.Drawing
$source = [System.Drawing.Bitmap]::FromFile((Join-Path $PSScriptRoot 'assets\triple-t-icon.png'))
$small = New-Object System.Drawing.Bitmap 256, 256, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$graphics = [System.Drawing.Graphics]::FromImage($small)
$graphics.Clear([System.Drawing.Color]::Transparent)
$graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$graphics.DrawImage($source, 0, 0, 256, 256)
$hIcon = $small.GetHicon()
$icon = [System.Drawing.Icon]::FromHandle($hIcon)
$iconPath = Join-Path $output 'lon-icon.ico'
$iconStream = [System.IO.File]::Create($iconPath)
$icon.Save($iconStream)
$iconStream.Dispose()
$icon.Dispose()
$graphics.Dispose()
$small.Dispose()
$source.Dispose()

$args = @(
    '/nologo',
    '/target:winexe',
    '/optimize+',
    "/win32icon:$iconPath",
    "/out:$(Join-Path $output 'LonLauncher.exe')",
    '/reference:System.Windows.Forms.dll',
    '/reference:System.Web.Extensions.dll',
    (Join-Path $PSScriptRoot 'LauncherHost.cs')
)
& $compiler @args
if ($LASTEXITCODE -ne 0) { throw "C# launcher build failed with exit code $LASTEXITCODE" }
Write-Output (Join-Path $output 'LonLauncher.exe')

# Regenerate lunar/ from src/ vanilla + ClassFinder, then build ChatReaderLunar.dll
param(
    [switch]$SkipBootstrap,
    [string]$JavaHome = $env:JAVA_HOME
)

$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$lunar = Join-Path $root "lunar"

if (-not $SkipBootstrap) {
    Write-Host "== bootstrap_lunar_client.py =="
    python (Join-Path $PSScriptRoot "bootstrap_lunar_client.py")
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

if (-not $JavaHome -or -not (Test-Path $JavaHome)) {
    $candidates = @(
        "C:\Program Files\Eclipse Adoptium\jdk-8.0.412.8-hotspot",
        "C:\Program Files\Java\jdk1.8.0_*"
    )
    foreach ($pattern in $candidates) {
        $hit = Get-Item $pattern -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($hit) { $JavaHome = $hit.FullName; break }
    }
}
if (-not $JavaHome -or -not (Test-Path $JavaHome)) {
    Write-Error "JAVA_HOME not found. Set -JavaHome or install JDK 8."
}

$env:JAVA_HOME = $JavaHome
Write-Host "JAVA_HOME=$JavaHome"

Write-Host "== cmake configure =="
cmake -S $lunar -B (Join-Path $lunar "build") -DCMAKE_BUILD_TYPE=Release
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "== cmake build Release =="
cmake --build (Join-Path $lunar "build") --config Release
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "OK: lunar\build\Release\ChatReaderLunar.dll + InjectorLunar.exe"

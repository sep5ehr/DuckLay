# Recompile embedded Java UI/hooks and rebuild ChatReader + Injector
param(
    [string]$MinecraftJar = "$env:APPDATA\.minecraft\versions\1.8.9\1.8.9.jar"
)

$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$buildDir = Join-Path $root "build"

if (-not (Test-Path $MinecraftJar)) {
    Write-Error "Minecraft jar not found: $MinecraftJar"
}

Write-Host "== compile_hitbox.ps1 =="
& (Join-Path $PSScriptRoot "compile_hitbox.ps1")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "== compile_packet_log.ps1 =="
& (Join-Path $PSScriptRoot "compile_packet_log.ps1")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "== compile_chat_hook.ps1 =="
& (Join-Path $PSScriptRoot "compile_chat_hook.ps1")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "== compile_tab_overlay.ps1 =="
& (Join-Path $PSScriptRoot "compile_tab_overlay.ps1")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "== compile_gui.ps1 =="
& (Join-Path $PSScriptRoot "compile_gui.ps1") -MinecraftJar $MinecraftJar
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "== cmake --build Release =="
cmake --build $buildDir --config Release
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "OK: outputs in $buildDir\Release"

# Compile FrenchifyGui4 against Minecraft 1.8.9 client classes, then regenerate FrenchifyGui.h
# Usage: .\scripts\compile_gui.ps1 -MinecraftJar "C:\path\to\1.8.9.jar"
param(
    [Parameter(Mandatory = $true)]
    [string]$MinecraftJar
)

$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$src = Join-Path $root "java_src\FrenchifyGui4.java"
$out = Join-Path $root "build\gui_compile"
$header = Join-Path $root "java_src\FrenchifyGui.h"

if (-not (Test-Path $MinecraftJar)) {
    Write-Error "Minecraft jar not found: $MinecraftJar"
}

New-Item -ItemType Directory -Force -Path $out | Out-Null
$stubs = Join-Path $root "build\gui_stubs"
$lwjglJar = $env:LWJGL_JAR
if ([string]::IsNullOrWhiteSpace($lwjglJar) -or -not (Test-Path $lwjglJar)) {
    throw "LWJGL 2 JAR not found. Set LWJGL_JAR to the Minecraft 1.8.9 lwjgl-2.9.4-nightly-20150209.jar file."
}
$cp = "$MinecraftJar;$lwjglJar"
if (Test-Path $stubs) { $cp = "$cp;$stubs" }
javac -source 1.8 -target 1.8 -encoding UTF-8 -cp $cp -d $out $src
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$classPath = Join-Path $out "FrenchifyGui4.class"
$bytes = [System.IO.File]::ReadAllBytes($classPath)
$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine("#pragma once")
[void]$sb.AppendLine("// Auto-generated from FrenchifyGui4.class (Minecraft classpath)")
[void]$sb.AppendLine("static const unsigned char FrenchifyGui_class[] = {")
for ($i = 0; $i -lt $bytes.Length; $i += 16) {
    $chunk = @()
    $end = [Math]::Min($i + 15, $bytes.Length - 1)
    for ($j = $i; $j -le $end; $j++) { $chunk += ("0x{0:X2}" -f $bytes[$j]) }
    [void]$sb.AppendLine("    " + ($chunk -join ", ") + ",")
}
[void]$sb.AppendLine("};")
[void]$sb.AppendLine(("static const unsigned int FrenchifyGui_class_len = {0};" -f $bytes.Length))
[System.IO.File]::WriteAllText($header, $sb.ToString())
Write-Host "OK: $($bytes.Length) bytes -> $header"

# Compile FrenchifyTabOverlayNative against stubs, then regenerate FrenchifyTabOverlayNative.h
$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$stubs = Join-Path $root "java_src\stubs"
$out = Join-Path $root "build\tab_overlay_compile"
$header = Join-Path $root "java_src\FrenchifyTabOverlayNative.h"
$src = Join-Path $root "java_src\FrenchifyTabOverlayNative.java"

New-Item -ItemType Directory -Force -Path $out | Out-Null
javac -source 1.8 -target 1.8 -encoding UTF-8 -cp $stubs -d $out $src
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$classPath = Join-Path $out "FrenchifyTabOverlayNative.class"
$bytes = [System.IO.File]::ReadAllBytes($classPath)
$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine("#pragma once")
[void]$sb.AppendLine("// Auto-generated from FrenchifyTabOverlayNative.class")
[void]$sb.AppendLine("static const unsigned char FrenchifyTabOverlayNative_class[] = {")
for ($i = 0; $i -lt $bytes.Length; $i += 16) {
    $chunk = @()
    $end = [Math]::Min($i + 15, $bytes.Length - 1)
    for ($j = $i; $j -le $end; $j++) { $chunk += ("0x{0:X2}" -f $bytes[$j]) }
    [void]$sb.AppendLine("    " + ($chunk -join ", ") + ",")
}
[void]$sb.AppendLine("};")
[void]$sb.AppendLine(("static const unsigned int FrenchifyTabOverlayNative_class_len = {0};" -f $bytes.Length))
[System.IO.File]::WriteAllText($header, $sb.ToString())
Write-Host "OK: $($bytes.Length) bytes -> $header"

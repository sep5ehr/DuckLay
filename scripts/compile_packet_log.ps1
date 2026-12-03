# Compile FrenchifyPacketLog, then regenerate FrenchifyPacketLog.h
$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$out = Join-Path $root "build\packet_log_compile"
$header = Join-Path $root "java_src\FrenchifyPacketLog.h"
$src = Join-Path $root "java_src\FrenchifyPacketLog.java"

New-Item -ItemType Directory -Force -Path $out | Out-Null
javac -source 1.8 -target 1.8 -encoding UTF-8 -d $out $src
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$classPath = Join-Path $out "FrenchifyPacketLog.class"
$bytes = [System.IO.File]::ReadAllBytes($classPath)
$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine("#pragma once")
[void]$sb.AppendLine("// Auto-generated from FrenchifyPacketLog.class")
[void]$sb.AppendLine("static const unsigned char FrenchifyPacketLog_class[] = {")
for ($i = 0; $i -lt $bytes.Length; $i += 16) {
    $chunk = @()
    $end = [Math]::Min($i + 15, $bytes.Length - 1)
    for ($j = $i; $j -le $end; $j++) { $chunk += ("0x{0:X2}" -f $bytes[$j]) }
    [void]$sb.AppendLine("    " + ($chunk -join ", ") + ",")
}
[void]$sb.AppendLine("};")
[void]$sb.AppendLine(("static const unsigned int FrenchifyPacketLog_class_len = {0};" -f $bytes.Length))
[System.IO.File]::WriteAllText($header, $sb.ToString())
Write-Host "OK: $($bytes.Length) bytes -> $header"

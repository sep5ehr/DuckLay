# Compile Lunar hitbox hook classes and regenerate lunar_headers/*.h
$ErrorActionPreference = "Stop"
$root = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$stubs = Join-Path $root "java_src\stubs_lunar"
$out = Join-Path $root "build\hitbox_lunar_compile"
$lunarHeaders = Join-Path $root "java_src\lunar_headers"
$releaseHeaders = Join-Path (Split-Path $PSScriptRoot -Parent) "java_src\lunar_headers"

New-Item -ItemType Directory -Force -Path $out | Out-Null

$rgSrc = Join-Path $root "java_src\DucklayRenderGlobalLunar.java"
$hiSrc = Join-Path $root "java_src\DucklayHitboxInstallerLunar.java"
$pumpSrc = Join-Path $root "java_src\DucklayClientPumpLunar.java"
Copy-Item $rgSrc (Join-Path $out "DucklayRenderGlobal.java") -Force
Copy-Item $hiSrc (Join-Path $out "DucklayHitboxInstaller.java") -Force
Copy-Item $pumpSrc (Join-Path $out "DucklayClientPump.java") -Force

javac -source 1.8 -target 1.8 -encoding UTF-8 -cp $stubs -d $out (Join-Path $out "DucklayRenderGlobal.java") (Join-Path $out "DucklayHitboxInstaller.java") (Join-Path $out "DucklayClientPump.java")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

function Write-ClassHeader($className, $headerPath, $arrayName, $title) {
    $classPath = Join-Path $out "$className.class"
    $bytes = [System.IO.File]::ReadAllBytes($classPath)
    $sb = New-Object System.Text.StringBuilder
    [void]$sb.AppendLine("#pragma once")
    [void]$sb.AppendLine("// $title")
    [void]$sb.AppendLine("static const unsigned char ${arrayName}[] = {")
    for ($i = 0; $i -lt $bytes.Length; $i += 16) {
        $chunk = @()
        $end = [Math]::Min($i + 15, $bytes.Length - 1)
        for ($j = $i; $j -le $end; $j++) { $chunk += ("0x{0:X2}" -f $bytes[$j]) }
        [void]$sb.AppendLine("    " + ($chunk -join ", ") + ",")
    }
    [void]$sb.AppendLine("};")
    [void]$sb.AppendLine(("static const unsigned int ${arrayName}_len = {0};" -f $bytes.Length))
    $utf8NoBom = New-Object System.Text.UTF8Encoding $false
    [System.IO.File]::WriteAllText($headerPath, $sb.ToString(), $utf8NoBom)
    Write-Host "OK: $className -> $($bytes.Length) bytes -> $headerPath"
}

Write-ClassHeader "DucklayRenderGlobal" (Join-Path $lunarHeaders "DucklayRenderGlobalLunar.h") "DucklayRenderGlobalLunar_class" "Auto-generated Lunar bytecode for DucklayRenderGlobal"
Write-ClassHeader "DucklayHitboxInstaller" (Join-Path $lunarHeaders "DucklayHitboxInstallerLunar.h") "DucklayHitboxInstallerLunar_class" "Auto-generated Lunar bytecode for DucklayHitboxInstaller"
Write-ClassHeader "DucklayClientPump" (Join-Path $lunarHeaders "DucklayClientPumpLunar.h") "DucklayClientPumpLunar_class" "Auto-generated Lunar bytecode for DucklayClientPump"
Copy-Item (Join-Path $lunarHeaders "DucklayRenderGlobalLunar.h") (Join-Path $releaseHeaders "DucklayRenderGlobalLunar.h") -Force
Copy-Item (Join-Path $lunarHeaders "DucklayHitboxInstallerLunar.h") (Join-Path $releaseHeaders "DucklayHitboxInstallerLunar.h") -Force
Copy-Item (Join-Path $lunarHeaders "DucklayClientPumpLunar.h") (Join-Path $releaseHeaders "DucklayClientPumpLunar.h") -Force

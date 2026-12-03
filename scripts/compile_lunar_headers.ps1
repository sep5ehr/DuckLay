# Regenerate java_src/lunar_headers/*Lunar.h from *Lunar.java (MCP bytecode only)
$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$stubs = Join-Path $root "java_src\stubs_lunar"
$headers = Join-Path $root "java_src\lunar_headers"

function Write-ClassHeader($classFile, $headerPath, $arrayName, $comment) {
    if (-not (Test-Path $classFile)) { throw "Missing class: $classFile" }
    $bytes = [System.IO.File]::ReadAllBytes($classFile)
    $sb = New-Object System.Text.StringBuilder
    [void]$sb.AppendLine("#pragma once")
    [void]$sb.AppendLine("// Auto-generated Lunar bytecode ($comment)")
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
    Write-Host "OK: $arrayName ($($bytes.Length) bytes) -> $headerPath"
}

New-Item -ItemType Directory -Force -Path $headers | Out-Null

python (Join-Path $root "scripts\generate_lunar_java.py")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

# GUI
$guiOut = Join-Path $root "build\gui_lunar_compile"
New-Item -ItemType Directory -Force -Path $guiOut | Out-Null
Copy-Item (Join-Path $root "java_src\DucklayGui4Lunar.java") (Join-Path $guiOut "DucklayGui4.java") -Force
javac -source 1.8 -target 1.8 -encoding UTF-8 -cp $stubs -d $guiOut (Join-Path $guiOut "DucklayGui4.java")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-ClassHeader (Join-Path $guiOut "DucklayGui4.class") (Join-Path $headers "DucklayGuiLunar.h") "DucklayGuiLunar_class" "DucklayGui4 MCP"

# Tab overlay
$tabOut = Join-Path $root "build\tab_overlay_lunar_compile"
New-Item -ItemType Directory -Force -Path $tabOut | Out-Null
Copy-Item (Join-Path $root "java_src\DucklayTabOverlayNativeLunar.java") (Join-Path $tabOut "DucklayTabOverlayNative.java") -Force
javac -source 1.8 -target 1.8 -encoding UTF-8 -cp $stubs -d $tabOut (Join-Path $tabOut "DucklayTabOverlayNative.java")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-ClassHeader (Join-Path $tabOut "DucklayTabOverlayNative.class") (Join-Path $headers "DucklayTabOverlayNativeLunar.h") "DucklayTabOverlayNativeLunar_class" "DucklayTabOverlayNative MCP"

# Hitboxes
$hbOut = Join-Path $root "build\hitbox_lunar_compile"
New-Item -ItemType Directory -Force -Path $hbOut | Out-Null
foreach ($name in @("DucklayRenderGlobalLunar.java", "DucklayHitboxInstallerLunar.java")) {
    $base = [System.IO.Path]::GetFileNameWithoutExtension($name) -replace "Lunar$", ""
    Copy-Item (Join-Path $root "java_src\$name") (Join-Path $hbOut "$base.java") -Force
    javac -source 1.8 -target 1.8 -encoding UTF-8 -cp $stubs -d $hbOut (Join-Path $hbOut "$base.java")
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
Write-ClassHeader (Join-Path $hbOut "DucklayRenderGlobal.class") (Join-Path $headers "DucklayRenderGlobalLunar.h") "DucklayRenderGlobalLunar_class" "DucklayRenderGlobal MCP"
Write-ClassHeader (Join-Path $hbOut "DucklayHitboxInstaller.class") (Join-Path $headers "DucklayHitboxInstallerLunar.h") "DucklayHitboxInstallerLunar_class" "DucklayHitboxInstaller MCP"

# Client pump
$pumpOut = Join-Path $root "build\client_pump_lunar_compile"
New-Item -ItemType Directory -Force -Path $pumpOut | Out-Null
Copy-Item (Join-Path $root "java_src\DucklayClientPumpLunar.java") (Join-Path $pumpOut "DucklayClientPump.java") -Force
javac -source 1.8 -target 1.8 -encoding UTF-8 -d $pumpOut (Join-Path $pumpOut "DucklayClientPump.java")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-ClassHeader (Join-Path $pumpOut "DucklayClientPump.class") (Join-Path $headers "DucklayClientPumpLunar.h") "DucklayClientPumpLunar_class" "DucklayClientPump MCP"

# Session HUD
$sessionOut = Join-Path $root "build\session_lunar_compile"
New-Item -ItemType Directory -Force -Path $sessionOut | Out-Null
Copy-Item (Join-Path $root "java_src\DucklayIngameGuiLunar.java") (Join-Path $sessionOut "DucklayIngameGui.java") -Force
Copy-Item (Join-Path $root "java_src\DucklaySessionHudLunar.java") (Join-Path $sessionOut "DucklaySessionHud.java") -Force
Copy-Item (Join-Path $root "java_src\DucklaySessionHudInstallerLunar.java") (Join-Path $sessionOut "DucklaySessionHudInstaller.java") -Force
javac -source 1.8 -target 1.8 -encoding UTF-8 -cp $stubs -d $sessionOut `
    (Join-Path $sessionOut "DucklaySessionHud.java") `
    (Join-Path $sessionOut "DucklayIngameGui.java") `
    (Join-Path $sessionOut "DucklaySessionHudInstaller.java")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-ClassHeader (Join-Path $sessionOut "DucklayIngameGui.class") (Join-Path $headers "DucklayIngameGuiLunar.h") "DucklayIngameGuiLunar_class" "DucklayIngameGui MCP"
Write-ClassHeader (Join-Path $sessionOut "DucklaySessionHud.class") (Join-Path $headers "DucklaySessionHudLunar.h") "DucklaySessionHudLunar_class" "DucklaySessionHud MCP"
Write-ClassHeader (Join-Path $sessionOut "DucklaySessionHudInstaller.class") (Join-Path $headers "DucklaySessionHudInstallerLunar.h") "DucklaySessionHudInstallerLunar_class" "DucklaySessionHudInstaller MCP"

$mirrorRoot = Join-Path $root "lunar\java_src"
$mirrorHeaders = Join-Path $mirrorRoot "lunar_headers"
New-Item -ItemType Directory -Force -Path $mirrorHeaders | Out-Null
Copy-Item (Join-Path $headers "*") $mirrorHeaders -Recurse -Force
foreach ($name in @("DucklayGuiNewChat.h", "DucklayPacketLog.h")) {
    $source = Join-Path $root "java_src\$name"
    if (-not (Test-Path $source)) { throw "Missing generated mirror source: $source" }
    Copy-Item $source (Join-Path $mirrorRoot $name) -Force
}
Write-Host "All lunar headers regenerated and mirrored in $mirrorHeaders"

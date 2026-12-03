# Compile hitbox hook classes against stubs, regenerate .h bytecode embeds
$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$stubs = Join-Path $root "java_src\stubs"
$out = Join-Path $root "build\hitbox_compile"
New-Item -ItemType Directory -Force -Path $out | Out-Null

$sources = @(
    (Join-Path $root "java_src\FrenchifyRenderGlobal.java"),
    (Join-Path $root "java_src\FrenchifyHitboxInstaller.java"),
    (Join-Path $root "java_src\FrenchifyIngameGui.java"),
    (Join-Path $root "java_src\FrenchifySessionHud.java"),
    (Join-Path $root "java_src\FrenchifySessionHudInstaller.java")
)
javac -source 1.8 -target 1.8 -encoding UTF-8 -cp $stubs -d $out $sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

function Write-ClassHeader($className, $headerPath, $arrayName) {
    $classPath = Join-Path $out "$className.class"
    if (-not (Test-Path $classPath)) { Write-Error "Missing $classPath" }
    $bytes = [System.IO.File]::ReadAllBytes($classPath)
    $sb = New-Object System.Text.StringBuilder
    [void]$sb.AppendLine("// Auto-generated from $className.class")
    [void]$sb.AppendLine("static const unsigned char ${arrayName}[] = {")
    for ($i = 0; $i -lt $bytes.Length; $i += 16) {
        $chunk = @()
        $end = [Math]::Min($i + 15, $bytes.Length - 1)
        for ($j = $i; $j -le $end; $j++) { $chunk += ("0x{0:X2}" -f $bytes[$j]) }
        [void]$sb.AppendLine("    " + ($chunk -join ", ") + ",")
    }
    [void]$sb.AppendLine("};")
    [void]$sb.AppendLine(("static const unsigned int ${arrayName}_len = {0};" -f $bytes.Length))
    [System.IO.File]::WriteAllText($headerPath, $sb.ToString())
    Write-Host "OK: $className -> $($bytes.Length) bytes"
}

Write-ClassHeader "FrenchifyRenderGlobal" (Join-Path $root "java_src\FrenchifyRenderGlobal.h") "FrenchifyRenderGlobal_class"
Write-ClassHeader "FrenchifyHitboxInstaller" (Join-Path $root "java_src\FrenchifyHitboxInstaller.h") "FrenchifyHitboxInstaller_class"
Write-ClassHeader "FrenchifyIngameGui" (Join-Path $root "java_src\FrenchifyIngameGui.h") "FrenchifyIngameGui_class"
Write-ClassHeader "FrenchifySessionHud" (Join-Path $root "java_src\FrenchifySessionHud.h") "FrenchifySessionHud_class"
Write-ClassHeader "FrenchifySessionHudInstaller" (Join-Path $root "java_src\FrenchifySessionHudInstaller.h") "FrenchifySessionHudInstaller_class"

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$generator = Join-Path $repoRoot "scripts\compile_lunar_headers.ps1"
& $generator
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

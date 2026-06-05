# Deploy custom MchsWindowsSsh connector into MetricsHub (CPU/RAM/disk over SSH, no WinRM).
$ErrorActionPreference = "Stop"

$src = Join-Path $PSScriptRoot "..\config\metricshub-connectors\MchsWindowsSsh"
$dest = "C:\Program Files\MetricsHub\connectors\system\MchsWindowsSsh"

if (-not (Test-Path (Join-Path $src "MchsWindowsSsh.yaml"))) {
    Write-Error "Connector source not found: $src"
}

New-Item -ItemType Directory -Force -Path $dest | Out-Null
Copy-Item -Path (Join-Path $src "*") -Destination $dest -Force
Write-Host "Installed MchsWindowsSsh connector -> $dest" -ForegroundColor Green

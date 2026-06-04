# Install MetricsHub Community on LAB-DEV into C:\Program Files\MetricsHub
$ErrorActionPreference = "Stop"

$version = "3.9.04"
$zipName = "metricshub-community-windows-$version-AMD64.zip"
$zipDir = "C:\Tools\Downloads"
$zipPath = Join-Path $zipDir $zipName
$installDir = "C:\Program Files\MetricsHub"
$url = "https://github.com/MetricsHub/metricshub-community/releases/download/v$version/$zipName"

New-Item -ItemType Directory -Force -Path $zipDir | Out-Null

if (-not (Test-Path $zipPath)) {
    Write-Host "Downloading $url ..."
    Invoke-WebRequest -Uri $url -OutFile $zipPath -UseBasicParsing
} else {
    Write-Host "Using existing zip: $zipPath"
}

if (Test-Path $installDir) {
    Write-Host "Removing previous install: $installDir"
    Remove-Item -Path $installDir -Recurse -Force
}

Write-Host "Extracting to C:\Program Files ..."
Expand-Archive -Path $zipPath -DestinationPath "C:\Program Files" -Force

if (-not (Test-Path (Join-Path $installDir "MetricsHub.exe"))) {
    Write-Error "Install failed: MetricsHub.exe not found under $installDir"
}

New-Item -ItemType Directory -Force -Path "C:\ProgramData\MetricsHub\logs" | Out-Null
& (Join-Path $PSScriptRoot "apply-metricshub-lab-config.ps1")

Write-Host ""
Write-Host "MetricsHub installed: $installDir"
Write-Host "Config: C:\ProgramData\MetricsHub\config\metricshub.yaml"
Write-Host "Start agent: .\scripts\run-metricshub-dev.ps1"
Write-Host "Note: zip install uses Java launcher + fixed log4j2 (see metricshub-log4j2.xml)."

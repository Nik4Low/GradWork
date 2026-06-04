# Full pre-deploy pipeline: backup -> checks -> optional setup hint.
param(
    [string]$TargetHost = "lab-dc.lab.local",
    [switch]$SkipTests,
    [switch]$SkipBackup,
    [switch]$SetupLabDc
)

$ErrorActionPreference = "Stop"
$here = $PSScriptRoot

if (-not $SkipBackup) {
    & (Join-Path $here "backup-pre-deploy.ps1") -TargetHost $TargetHost
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

& (Join-Path $here "pre-deploy-check.ps1") -TargetHost $TargetHost -SkipTests:$SkipTests -AllowMissingProdService
$checkCode = $LASTEXITCODE

if ($SetupLabDc) {
    & (Join-Path $here "setup-lab-dc.ps1") -TargetHost $TargetHost
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & (Join-Path $here "pre-deploy-check.ps1") -TargetHost $TargetHost -SkipTests -AllowMissingProdService
    $checkCode = $LASTEXITCODE
}

if ($checkCode -ne 0) {
    Write-Host ""
    Write-Host "Pre-deploy checks reported issues. If first deploy on LAB-DC:" -ForegroundColor Yellow
    Write-Host "  1. Install nssm on LAB-DC (see README)" -ForegroundColor Yellow
    Write-Host "  2. .\setup-lab-dc.ps1" -ForegroundColor Yellow
    Write-Host "  3. .\deploy.ps1" -ForegroundColor Yellow
    exit $checkCode
}

Write-Host ""
Write-Host "All pre-deploy steps OK. Run: .\deploy.ps1" -ForegroundColor Green

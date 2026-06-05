# Start Backend, MetricsHub, and Frontend in separate windows (Backend first for OTLP + DNS discovery).
$ErrorActionPreference = "Stop"

$backendScripts = $PSScriptRoot
$backendDir = Split-Path $backendScripts -Parent
$coursePaperDir = Split-Path $backendDir -Parent
$projectRoot = Split-Path $coursePaperDir -Parent
$frontendScripts = Join-Path $projectRoot "frontend\scripts"

$metricshubScript = Join-Path $backendScripts "run-metricshub-dev.ps1"
$backendScript = Join-Path $backendScripts "run-dev.ps1"
$frontendScript = Join-Path $frontendScripts "run-frontend.ps1"

foreach ($path in @($metricshubScript, $backendScript, $frontendScript)) {
    if (-not (Test-Path $path)) {
        Write-Error "Script not found: $path"
    }
}

function Test-ListenPort {
    param([int]$Port)
    $null -ne (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1)
}

function Wait-ListenPort {
    param(
        [int]$Port,
        [string]$Label,
        [int]$TimeoutSec = 180
    )
    $deadline = (Get-Date).AddSeconds($TimeoutSec)
    Write-Host "Waiting for $Label on port $Port ..."
    while ((Get-Date) -lt $deadline) {
        if (Test-ListenPort -Port $Port) {
            Write-Host "$Label is ready (port $Port)." -ForegroundColor Green
            return $true
        }
        Start-Sleep -Seconds 2
    }
    Write-Warning "$Label did not open port $Port within ${TimeoutSec}s."
    return $false
}

function Start-DevWindow {
    param(
        [string]$Title,
        [string]$ScriptPath
    )
    Write-Host "Starting $Title ..."
    Start-Process -FilePath "powershell.exe" -ArgumentList @(
        "-NoExit",
        "-NoProfile",
        "-ExecutionPolicy", "Bypass",
        "-Command",
        "`$host.UI.RawUI.WindowTitle = '$Title'; & '$ScriptPath'"
    ) -WorkingDirectory (Split-Path $ScriptPath -Parent)
}

Write-Host ""
Write-Host "=== MCHS dev stack ===" -ForegroundColor Cyan
Write-Host "Opens 3 windows: Backend -> MetricsHub -> Frontend"
Write-Host ""

if (-not (Test-ListenPort -Port 8083)) {
    Start-DevWindow -Title "MCHS Backend" -ScriptPath $backendScript
    Wait-ListenPort -Port 8083 -Label "Backend" -TimeoutSec 180 | Out-Null
} else {
    Write-Host "Backend already on port 8083." -ForegroundColor Yellow
}

# Allow TargetRegistryService initial discovery + MH yaml generation before agent starts.
Start-Sleep -Seconds 15

if (-not (Test-ListenPort -Port 31888)) {
    Start-DevWindow -Title "MCHS MetricsHub" -ScriptPath $metricshubScript
    Wait-ListenPort -Port 31888 -Label "MetricsHub" -TimeoutSec 120 | Out-Null
} else {
    Write-Host "MetricsHub already on port 31888." -ForegroundColor Yellow
}

if (-not (Test-ListenPort -Port 8080)) {
    Start-DevWindow -Title "MCHS Frontend" -ScriptPath $frontendScript
    Wait-ListenPort -Port 8080 -Label "Frontend" -TimeoutSec 120 | Out-Null
} else {
    Write-Host "Frontend already on port 8080." -ForegroundColor Yellow
}

Write-Host ""
Write-Host "UI:     http://localhost:8080" -ForegroundColor Green
Write-Host "API:    http://localhost:8083" -ForegroundColor Green
Write-Host "MH UI:  https://localhost:31888" -ForegroundColor Green
Write-Host "Login:  admin / admin123" -ForegroundColor Yellow
Write-Host ""

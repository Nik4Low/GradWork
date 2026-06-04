# Remove legacy topology (main + ws01.lab.local duplicate) via admin API.
# Requires backend on :8083 with AdminTopologyController (Phase 6 cleanup).
param(
    [string]$ApiBase = "http://localhost:8083",
    [string]$User = "admin",
    [string]$Password = "admin123"
)

$ErrorActionPreference = "Stop"

Write-Host "Logging in..." -ForegroundColor Cyan
$loginBody = @{ username = $User; password = $Password } | ConvertTo-Json
$login = Invoke-RestMethod -Method Post -Uri "$ApiBase/api/auth/login" -ContentType "application/json" -Body $loginBody
$headers = @{ Authorization = "Bearer $($login.token)" }

Write-Host "POST /api/admin/topology/cleanup-legacy" -ForegroundColor Cyan
try {
    $result = Invoke-RestMethod -Method Post -Uri "$ApiBase/api/admin/topology/cleanup-legacy" -Headers $headers
    Write-Host "Removed levels: $($result.removedLevels -join ', ')" -ForegroundColor Green
    Write-Host "Removed nodes:  $($result.removedNodes -join ', ')" -ForegroundColor Green
} catch {
    if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 204) {
        Write-Host "Already clean (204 No Content)." -ForegroundColor Yellow
    } else {
        throw
    }
}

$tree = Invoke-RestMethod -Uri "$ApiBase/api/topology/tree" -Headers $headers
$roots = @($tree | ForEach-Object { $_.id })
Write-Host "Tree roots: $($roots -join ', ')" -ForegroundColor Cyan

$stations = Invoke-RestMethod -Uri "$ApiBase/api/monitor/stations" -Headers $headers
Write-Host "Stations ($($stations.Count)): $($stations.id -join ', ')" -ForegroundColor Cyan

if ($roots -contains "main") {
    Write-Host "WARN: legacy root 'main' still present." -ForegroundColor Red
    exit 1
}
if ($stations.id -contains "ws01.lab.local") {
    Write-Host "WARN: duplicate node ws01.lab.local still in monitor list." -ForegroundColor Red
    exit 1
}

Write-Host "Cleanup OK." -ForegroundColor Green

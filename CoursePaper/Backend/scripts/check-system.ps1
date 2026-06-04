# System smoke check - writes NDJSON to debug-bdac21.log
$ErrorActionPreference = "Continue"
$LogPath = Join-Path $PSScriptRoot "..\..\..\debug-bdac21.log"
$ApiBase = "http://localhost:8083"
$sessionId = "bdac21"
$runId = "check-" + (Get-Date -Format "HHmmss")

function Write-DebugLog {
    param([string]$hypothesisId, [string]$location, [string]$message, [hashtable]$data)
    $entry = @{
        sessionId = $sessionId
        runId = $runId
        hypothesisId = $hypothesisId
        location = $location
        message = $message
        data = $data
        timestamp = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
    } | ConvertTo-Json -Compress
    Add-Content -Path $LogPath -Value $entry -Encoding UTF8
}

Write-DebugLog "A" "check-system.ps1:start" "Smoke check started" @{ apiBase = $ApiBase }

# H-C: port / backend availability
$portListen = Get-NetTCPConnection -LocalPort 8083 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
Write-DebugLog "C" "check-system.ps1:port" "Port 8083 status" @{
    listening = [bool]$portListen
    pid = if ($portListen) { $portListen.OwningProcess } else { $null }
}

if (-not $portListen) {
    Write-DebugLog "C" "check-system.ps1:port" "Backend not running on 8083" @{}
    Write-Host "FAIL: Backend not listening on :8083. Run scripts\run-dev.ps1 first." -ForegroundColor Red
    exit 1
}

# H-C: health
try {
    $health = Invoke-RestMethod -Uri "$ApiBase/actuator/health" -TimeoutSec 10
    Write-DebugLog "C" "check-system.ps1:health" "Actuator health" @{ status = $health.status }
} catch {
    Write-DebugLog "C" "check-system.ps1:health" "Health check failed" @{ error = $_.Exception.Message }
    Write-Host "FAIL: /actuator/health - $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}

# H-E: auth
try {
    $loginBody = @{ username = "admin"; password = "admin123" } | ConvertTo-Json
    $login = Invoke-RestMethod -Method Post -Uri "$ApiBase/api/auth/login" -ContentType "application/json" -Body $loginBody -TimeoutSec 10
    $token = $login.token
    Write-DebugLog "E" "check-system.ps1:login" "Login OK" @{ hasToken = [bool]$token }
} catch {
    Write-DebugLog "E" "check-system.ps1:login" "Login failed" @{ error = $_.Exception.Message }
    Write-Host "FAIL: login - $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}

$headers = @{ Authorization = "Bearer $token" }

# H-A/B: topology tree + seed data
try {
    $tree = Invoke-RestMethod -Uri "$ApiBase/api/topology/tree" -Headers $headers -TimeoutSec 15
    $rootIds = @($tree | ForEach-Object { $_.id })
    $hasRegionKam = $rootIds -contains "region:kam"
    Write-DebugLog "B" "check-system.ps1:tree" "Topology tree roots" @{
        rootCount = $tree.Count
        rootIds = ($rootIds -join ",")
        hasRegionKam = $hasRegionKam
    }

    if (-not $hasRegionKam) {
        Write-DebugLog "B" "check-system.ps1:tree" "region:kam missing - seed may not have run or old data present" @{
            hypothesis = "old main-level data or seed skipped"
        }
    }
} catch {
    Write-DebugLog "A" "check-system.ps1:tree" "Topology tree API failed" @{ error = $_.Exception.Message }
    Write-Host "FAIL: /api/topology/tree - $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}

# H-B: building detail
try {
    $building = Invoke-RestMethod -Uri "$ApiBase/api/topology/levels/building:gu" -Headers $headers -TimeoutSec 15
    Write-DebugLog "B" "check-system.ps1:building" "Building GU detail" @{
        levelKind = $building.levelKind
        floorCount = $building.floorSummaries.Count
        deviceCount = $building.deviceCount
    }
} catch {
    $status = if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 0 }
    Write-DebugLog "B" "check-system.ps1:building" "building:gu not found" @{
        status = $status
        error = $_.Exception.Message
    }
}

# H-D: level detail (region root)
try {
    $region = Invoke-RestMethod -Uri "$ApiBase/api/topology/levels/region:kam" -Headers $headers -TimeoutSec 15
    Write-DebugLog "D" "check-system.ps1:region" "Region detail" @{
        levelKind = $region.levelKind
        nodeCount = ($region.nodes.PSObject.Properties | Measure-Object).Count
    }
} catch {
    Write-DebugLog "D" "check-system.ps1:region" "region:kam detail failed" @{ error = $_.Exception.Message }
}

# stations
try {
    $stations = Invoke-RestMethod -Uri "$ApiBase/api/monitor/stations" -Headers $headers -TimeoutSec 15
    Write-DebugLog "B" "check-system.ps1:stations" "Stations list" @{ count = $stations.Count }
} catch {
    Write-DebugLog "B" "check-system.ps1:stations" "Stations failed" @{ error = $_.Exception.Message }
}

Write-DebugLog "ALL" "check-system.ps1:done" "Smoke check completed" @{ ok = $true }
Write-Host "Smoke check done. See debug-bdac21.log (runId=$runId)" -ForegroundColor Green

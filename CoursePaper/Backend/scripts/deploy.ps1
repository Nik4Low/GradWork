# Deploy Backend jar to LAB-DC via SMB share + nssm restart (WinRM).
# Run from LAB-DEV after Phase 0 env-vars and Flyway migrations are in place.
param(
    [string]$TargetHost = "lab-dc.lab.local",
    [string]$DeployShare = "\\$TargetHost\backend-deploy",
    [string]$NssmPath = "C:\Tools\nssm\nssm.exe",
    [string]$JavaHome = "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot",
    [switch]$SkipTests = $true,
    [switch]$SkipBuild,
    [switch]$WhatIf
)

$ErrorActionPreference = "Stop"
$env:MAVEN_HOME = if ($env:MAVEN_HOME) { $env:MAVEN_HOME } else { "C:\Tools\apache-maven-3.9.16" }
$env:Path = "$env:MAVEN_HOME\bin;$env:Path"

$backendRoot = Join-Path $PSScriptRoot ".."
$jarName = "Backend-0.0.1-SNAPSHOT.jar"
$localJar = Join-Path $backendRoot "target\$jarName"
$remoteStaging = Join-Path $DeployShare "backend.jar"
$remoteLive = "C:\backend\backend.jar"
$remoteBackup = "C:\backend\backup\backend.jar.prev"

Set-Location $backendRoot

if (-not $SkipBuild) {
    Write-Host "Building jar..." -ForegroundColor Cyan
    if ($SkipTests) {
        mvn -DskipTests package
    } else {
        mvn package
    }
    if ($LASTEXITCODE -ne 0) { throw "mvn package failed with exit code $LASTEXITCODE" }
}

if (-not (Test-Path $localJar)) {
    throw "Jar not found: $localJar. Run without -SkipBuild or build manually."
}

Write-Host "Copying $localJar -> $remoteStaging" -ForegroundColor Cyan
if ($WhatIf) {
    Write-Host "[WhatIf] Would copy jar to SMB share and restart nssm service on $TargetHost" -ForegroundColor Yellow
    exit 0
}

Copy-Item $localJar $remoteStaging -Force

& (Join-Path $PSScriptRoot "sync-env-lab-dc.ps1") -TargetHost $TargetHost

Write-Host "Applying on $TargetHost (nssm stop -> backup -> copy -> start)..." -ForegroundColor Cyan
$scriptBlock = {
    param($Nssm, $Staging, $Live, $BackupDir, $BackupFile)
    $ErrorActionPreference = "Stop"
    if (-not (Test-Path $Nssm)) {
        throw "nssm not found at $Nssm. Install once on LAB-DC (see Backend README)."
    }
    if (-not (Test-Path $Staging)) {
        throw "Staged jar missing: $Staging"
    }
    New-Item -ItemType Directory -Force -Path (Split-Path $BackupFile) | Out-Null
    if (Test-Path $Live) {
        Copy-Item $Live $BackupFile -Force
    }
    $svc = Get-Service -Name "backend" -ErrorAction SilentlyContinue
    if ($svc -and $svc.Status -eq "Running") {
        & $Nssm stop backend 2>&1 | Out-Null
        $deadline = (Get-Date).AddSeconds(30)
        while ((Get-Date) -lt $deadline) {
            $svc = Get-Service -Name "backend" -ErrorAction SilentlyContinue
            if (-not $svc -or $svc.Status -eq "Stopped") { break }
            Start-Sleep -Seconds 2
        }
    } else {
        Write-Host "  backend not running, skip nssm stop"
    }
    Copy-Item $Staging $Live -Force
    & $Nssm start backend 2>&1 | ForEach-Object { Write-Host "  $_" }
    Start-Sleep -Seconds 2
    $after = Get-Service -Name "backend" -ErrorAction SilentlyContinue
    if (-not $after -or $after.Status -ne "Running") {
        throw "nssm start backend failed (status: $($after.Status))"
    }
}

Invoke-Command -ComputerName $TargetHost -ScriptBlock $scriptBlock -ArgumentList @(
    $NssmPath,
    "C:\backend-deploy\backend.jar",
    $remoteLive,
    "C:\backend\backup",
    $remoteBackup
)

Start-Sleep -Seconds 20
$healthUrl = "http://${TargetHost}:8083/actuator/health"
Write-Host "Checking $healthUrl ..." -ForegroundColor Cyan
$healthy = $false
foreach ($i in 1..6) {
    try {
        $health = Invoke-RestMethod -Uri $healthUrl -TimeoutSec 15
        Write-Host "Health: $($health.status)" -ForegroundColor Green
        $healthy = $true
        break
    } catch {
        Write-Host "  attempt $i/6 - waiting..." -ForegroundColor Yellow
        Start-Sleep -Seconds 10
    }
}
if (-not $healthy) {
    try {
        $loginBody = @{ username = "admin"; password = "admin123" } | ConvertTo-Json
        $login = Invoke-RestMethod -Method Post -Uri "http://${TargetHost}:8083/api/auth/login" `
            -ContentType "application/json" -Body $loginBody -TimeoutSec 15
        if ($login.token) {
            Write-Host "Health: UP (via /api/auth/login; rebuild jar for public /actuator/health)" -ForegroundColor Green
            $healthy = $true
        }
    } catch {}
}
if (-not $healthy) {
    Write-Host "WARN: health check failed - service may still be starting: $($_.Exception.Message)" -ForegroundColor Yellow
    Write-Host "Rollback: nssm stop backend; Copy-Item $remoteBackup $remoteLive -Force; nssm start backend" -ForegroundColor Yellow
    exit 1
}

Write-Host "Deploy complete. Optional: .\cleanup-legacy-topology.ps1 -ApiBase http://${TargetHost}:8083" -ForegroundColor Green

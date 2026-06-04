$ErrorActionPreference = "Stop"
$env:MAVEN_HOME = if ($env:MAVEN_HOME) { $env:MAVEN_HOME } else { "C:\Tools\apache-maven-3.9.16" }
$env:Path = "$env:MAVEN_HOME\bin;$env:Path"

# Machine env-vars не попадают в уже открытые окна PowerShell — подтягиваем перед mvn
foreach ($name in @("DB_URL", "DB_USER", "DB_PASSWORD", "JWT_SECRET", "WINRM_USER", "WINRM_PASSWORD", "ENCRYPTION_KEY")) {
    $machine = [Environment]::GetEnvironmentVariable($name, "Machine")
    if ($machine) {
        Set-Item -Path "Env:$name" -Value $machine
    }
}

$required = @("DB_URL", "DB_USER", "DB_PASSWORD", "JWT_SECRET", "WINRM_USER", "WINRM_PASSWORD", "ENCRYPTION_KEY")
$missing = @()
foreach ($name in $required) {
    $val = [Environment]::GetEnvironmentVariable($name, "Process")
    if ([string]::IsNullOrEmpty($val)) {
        $missing += $name
    }
}
if ($missing.Count -gt 0) {
    Write-Error "Missing Machine env-vars: $($missing -join ', '). Set them once (see application.properties.example) and reopen PowerShell or run this script."
}

Set-Location $PSScriptRoot\..

$conn = Get-NetTCPConnection -LocalPort 8083 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($conn) {
    $pid8083 = $conn.OwningProcess
    $proc = Get-Process -Id $pid8083 -ErrorAction SilentlyContinue
    $procName = if ($proc) { $proc.ProcessName } else { "PID $pid8083" }
    Write-Host ""
    Write-Host "Port 8083 is already in use by $procName (PID $pid8083)." -ForegroundColor Yellow
    Write-Host "  Backend may already be running -> http://localhost:8083" -ForegroundColor Yellow
    Write-Host "  To restart: Stop-Process -Id $pid8083 -Force" -ForegroundColor Yellow
    Write-Host "  Or keep it running and use .\query-metrics.ps1 in another window." -ForegroundColor Yellow
    Write-Host ""
    $answer = Read-Host "Stop $procName and start a new instance? [y/N]"
    if ($answer -match '^[yY]') {
        Stop-Process -Id $pid8083 -Force -ErrorAction Stop
        Start-Sleep -Seconds 2
    } else {
        Write-Host "Aborted. Existing process left running."
        exit 0
    }
}

mvn spring-boot:run "-Dspring-boot.run.profiles=dev"

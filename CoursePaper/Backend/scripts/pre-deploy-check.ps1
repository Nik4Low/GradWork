# Pre-deploy gate: env, tests, LAB-DC readiness. Exit 1 if blocking issues found.
param(
    [string]$TargetHost = "lab-dc.lab.local",
    [switch]$SkipTests,
    [switch]$AllowMissingProdService
)

$ErrorActionPreference = "Stop"
$failed = 0
$warn = 0

function Write-Check {
    param([string]$Name, [bool]$Ok, [string]$Detail = "", [switch]$Warning)
    $mark = if ($Ok) { "OK" } elseif ($Warning) { "WARN" } else { "FAIL" }
    $color = switch ($mark) { "OK" { "Green" } "WARN" { "Yellow" } default { "Red" } }
    $line = "[$mark] $Name"
    if ($Detail) { $line += " - $Detail" }
    Write-Host $line -ForegroundColor $color
    if (-not $Ok -and -not $Warning) { $script:failed++ }
    if (-not $Ok -and $Warning) { $script:warn++ }
}

Write-Host "=== Pre-deploy check ===" -ForegroundColor Cyan

# Machine env-vars
$required = @("DB_URL", "DB_USER", "DB_PASSWORD", "JWT_SECRET", "WINRM_USER", "WINRM_PASSWORD", "ENCRYPTION_KEY")
$missing = @()
foreach ($name in $required) {
    $val = [Environment]::GetEnvironmentVariable($name, "Machine")
    if ([string]::IsNullOrEmpty($val)) { $missing += $name }
}
Write-Check "Machine env-vars ($($required.Count))" ($missing.Count -eq 0) $(if ($missing.Count) { "missing: $($missing -join ', ')" } else { "all set" })

# Maven + tests
$env:MAVEN_HOME = if ($env:MAVEN_HOME) { $env:MAVEN_HOME } else { "C:\Tools\apache-maven-3.9.16" }
$env:Path = "$env:MAVEN_HOME\bin;$env:Path"
$backendRoot = Join-Path $PSScriptRoot ".."
Set-Location $backendRoot

if ($SkipTests) {
    Write-Check "mvn test" $true "skipped (-SkipTests)"
} else {
    Write-Host "Running mvn test ..." -ForegroundColor Cyan
    mvn test -q
    Write-Check "mvn test" ($LASTEXITCODE -eq 0) $(if ($LASTEXITCODE -ne 0) { "exit $LASTEXITCODE" } else { "all green" })
}

# Hygiene (repo root)
$hygiene = Join-Path (Resolve-Path (Join-Path $PSScriptRoot "..\..\..\..")).Path "scripts\test-hygiene.ps1"
if (Test-Path $hygiene) {
    & $hygiene
    Write-Check "test-hygiene.ps1" ($LASTEXITCODE -eq 0)
} else {
    Write-Check "test-hygiene.ps1" $true "not found, skipped" -Warning
}

# Network: PG on LAB-DC
$pg = Test-NetConnection $TargetHost -Port 5432 -WarningAction SilentlyContinue
Write-Check "PostgreSQL $TargetHost`:5432" $pg.TcpTestSucceeded

# SSH :22 (primary transport) + optional WinRM
$sshUser = [Environment]::GetEnvironmentVariable("WINRM_USER", "Machine")
if ([string]::IsNullOrEmpty($sshUser)) { $sshUser = "LAB\monitor" }
$labHosts = @(
    @{ Name = "LAB-DC"; Host = $TargetHost; Ip = "192.168.10.1" },
    @{ Name = "WS01"; Host = "ws01.lab.local"; Ip = "192.168.10.10" },
    @{ Name = "LAB-DEV"; Host = "lab-dev.lab.local"; Ip = "192.168.10.20" }
)
foreach ($h in $labHosts) {
    $target = if ($h.Ip) { $h.Ip } else { $h.Host }
    $ssh = Test-NetConnection $target -Port 22 -WarningAction SilentlyContinue
    Write-Check "SSH $($h.Name) ($target`:22)" $ssh.TcpTestSucceeded $(if (-not $ssh.TcpTestSucceeded) { "run setup-lab-openssh.ps1" } else { "port open" }) -Warning:$(-not $ssh.TcpTestSucceeded -and $h.Name -ne "LAB-DC")
    # WinRM removed; monitoring uses SSH only (port 22 above)
}

# Flyway version on prod DB
try {
    $dbUser = [Environment]::GetEnvironmentVariable("DB_USER", "Machine")
    $dbPass = [Environment]::GetEnvironmentVariable("DB_PASSWORD", "Machine")
    $flyway = Invoke-Command -ComputerName $TargetHost -ScriptBlock {
        param($u, $p)
        $env:PGPASSWORD = $p
        & "C:\Program Files\PostgreSQL\16\bin\psql.exe" -h 127.0.0.1 -U $u -d mchs_monitoring -t -A -c `
            "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1;"
    } -ArgumentList $dbUser, $dbPass
    $flyway = $flyway.Trim()
    Write-Check "Flyway on LAB-DC" $true "current=$flyway (V7 applies on first new jar start)"
} catch {
    Write-Check "Flyway on LAB-DC" $false $_.Exception.Message
}

# LAB-DC prod layout (first deploy vs update)
try {
    $layout = Invoke-Command -ComputerName $TargetHost -ScriptBlock {
        @{
            jar = Test-Path "C:\backend\backend.jar"
            nssm = Test-Path "C:\Tools\nssm\nssm.exe"
            deployDir = Test-Path "C:\backend-deploy"
            smbShare = [bool](net share 2>$null | Select-String -Pattern '^backend-deploy ')
        }
    }
    $firstDeploy = -not $layout.jar
    if (-not $layout.nssm) {
        Write-Check "LAB-DC nssm" $false "missing at C:\Tools\nssm\nssm.exe"
    } elseif (-not $layout.deployDir) {
        Write-Check "LAB-DC deploy dir" $false "C:\backend-deploy missing"
    } elseif ($firstDeploy) {
        Write-Check "LAB-DC prod layout" $true "first deploy (no jar yet - OK)" -Warning
    } else {
        Write-Check "LAB-DC prod layout" $true "jar present, ready for update"
    }
} catch {
    Write-Check "LAB-DC prod layout" $false $_.Exception.Message
}

# SMB share from LAB-DEV (may be slow)
try {
    $sharePath = "\\$TargetHost\backend-deploy"
    $shareOk = $false
    $job = Start-Job { param($p) Test-Path $p } -ArgumentList $sharePath
    if (Wait-Job $job -Timeout 15) {
        $shareOk = Receive-Job $job
    } else {
        Stop-Job $job -Force
    }
    Remove-Job $job -ErrorAction SilentlyContinue
    if (-not $shareOk -and -not $AllowMissingProdService) {
        Write-Check "SMB $sharePath" $false "not reachable - run setup-lab-dc.ps1" -Warning
    } else {
        Write-Check "SMB $sharePath" $shareOk $(if (-not $shareOk) { "missing (first deploy)" } else { "reachable" })
    }
} catch {
    Write-Check "SMB share" $false $_.Exception.Message -Warning
}

# Local dev smoke (optional)
$local8083 = Get-NetTCPConnection -LocalPort 8083 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($local8083) {
    try {
        & (Join-Path $PSScriptRoot "check-system.ps1")
        $smokeOk = ($LASTEXITCODE -eq 0)
        Write-Check "check-system.ps1 (dev :8083)" $smokeOk $(if (-not $smokeOk) { "dev smoke failed - restart run-dev.ps1 if code changed" } else { "OK" }) -Warning:$(-not $smokeOk)
    } catch {
        Write-Check "check-system.ps1" $false $_.Exception.Message -Warning
    }
} else {
    Write-Check "Dev backend :8083" $true "not running (optional)" -Warning
}

Write-Host ""
Write-Host "Summary: $($script:failed) blocking, $($script:warn) warnings" -ForegroundColor $(if ($script:failed -eq 0) { "Green" } else { "Red" })
if ($script:failed -gt 0) {
    Write-Host "Fix blocking items before deploy.ps1" -ForegroundColor Red
    exit 1
}
Write-Host "Ready for backup-pre-deploy.ps1 and deploy.ps1" -ForegroundColor Green
exit 0

# One-time LAB-DC preparation: dirs, nssm service, SMB share, firewall (run from LAB-DEV via WinRM).
param(
    [string]$TargetHost = "lab-dc.lab.local",
    [string]$NssmPath = "C:\Tools\nssm\nssm.exe",
    [string]$JavaExe = "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot\bin\java.exe",
    [switch]$WhatIf
)

$ErrorActionPreference = "Stop"

Write-Host "=== LAB-DC one-time setup on $TargetHost ===" -ForegroundColor Cyan

$scriptBlock = {
    param($Nssm, $Java, $DoApply)
    $ErrorActionPreference = "Stop"
    $dirs = @("C:\backend", "C:\backend\logs", "C:\backend\backup", "C:\backend-deploy", "C:\backups\mchs-predeploy")
    foreach ($d in $dirs) {
        if (-not (Test-Path $d)) {
            if ($DoApply) { New-Item -ItemType Directory -Force -Path $d | Out-Null }
            Write-Host "  mkdir $d"
        }
    }

    if (-not (Test-Path $Nssm)) {
        Write-Host "  WARN: nssm not found at $Nssm" -ForegroundColor Yellow
        Write-Host "  Download nssm 2.24 from https://nssm.cc/download and extract to C:\Tools\nssm\" -ForegroundColor Yellow
        return @{ nssmReady = $false }
    }

    $service = Get-Service -Name "backend" -ErrorAction SilentlyContinue
    if (-not $service) {
        if (-not (Test-Path $Java)) {
            throw "Java not found at $Java - install JDK 21 (Eclipse Adoptium)."
        }
        $jar = "C:\backend\backend.jar"
        if ($DoApply) {
            & $Nssm install backend $Java "-jar $jar --spring.profiles.active=prod"
            & $Nssm set backend AppDirectory C:\backend
            & $Nssm set backend AppStdout C:\backend\logs\backend.out.log
            & $Nssm set backend AppStderr C:\backend\logs\backend.err.log
            & $Nssm set backend AppRotateFiles 1
            & $Nssm set backend Start SERVICE_AUTO_START
        }
        Write-Host "  nssm install backend (service created)"
    } else {
        Write-Host "  nssm service 'backend' already exists ($($service.Status))"
    }

    $shareExists = [bool](net share 2>$null | Select-String -Pattern '^backend-deploy ')
    if (-not $shareExists) {
        if ($DoApply) {
            net share backend-deploy=C:\backend-deploy /GRANT:"LAB\Administrator,FULL" | Out-Null
        }
        Write-Host "  SMB share backend-deploy created"
    } else {
        Write-Host "  SMB share backend-deploy already exists"
    }

    $rule = $null
    try {
        Import-Module NetSecurity -ErrorAction SilentlyContinue
        $rule = Get-NetFirewallRule -DisplayName "Backend 8083 (LabNet)" -ErrorAction SilentlyContinue
    } catch {}
    if (-not $rule) {
        if ($DoApply) {
            netsh advfirewall firewall add rule name="Backend 8083 (LabNet)" dir=in action=allow protocol=TCP localport=8083 remoteip=192.168.10.0/24 | Out-Null
        }
        Write-Host "  Firewall rule Backend 8083 (LabNet)"
    } else {
        Write-Host "  Firewall rule already present"
    }

    return @{ nssmReady = (Test-Path $Nssm) }
}

if ($WhatIf) {
    Invoke-Command -ComputerName $TargetHost -ScriptBlock $scriptBlock -ArgumentList $NssmPath, $JavaExe, $false
    Write-Host "[WhatIf] Re-run without -WhatIf to apply." -ForegroundColor Yellow
    exit 0
}

$result = Invoke-Command -ComputerName $TargetHost -ScriptBlock $scriptBlock -ArgumentList $NssmPath, $JavaExe, $true
if (-not $result.nssmReady) {
    Write-Host ""
    Write-Host "Install nssm on LAB-DC, then re-run setup-lab-dc.ps1 before deploy.ps1" -ForegroundColor Yellow
    exit 1
}

Write-Host ""
Write-Host "LAB-DC setup complete. Next: .\backup-pre-deploy.ps1 then .\deploy.ps1" -ForegroundColor Green

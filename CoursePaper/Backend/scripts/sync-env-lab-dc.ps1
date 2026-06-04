# Sync Machine env-vars from LAB-DEV to LAB-DC (required for nssm service).
param(
    [string]$TargetHost = "lab-dc.lab.local",
    [switch]$RestartService
)

$ErrorActionPreference = "Stop"
$vars = @("DB_URL", "DB_USER", "DB_PASSWORD", "JWT_SECRET", "WINRM_USER", "WINRM_PASSWORD", "ENCRYPTION_KEY", "CORS_ALLOWED_ORIGINS")
$map = @{}
$missing = @()
foreach ($name in $vars) {
    $val = [Environment]::GetEnvironmentVariable($name, "Machine")
    if ([string]::IsNullOrEmpty($val)) {
        if ($name -in @("DB_URL", "DB_USER", "DB_PASSWORD", "JWT_SECRET", "WINRM_USER", "WINRM_PASSWORD", "ENCRYPTION_KEY")) {
            $missing += $name
        }
        continue
    }
    $map[$name] = $val
}
if ($missing.Count -gt 0) {
    throw "Missing Machine env-vars on LAB-DEV: $($missing -join ', ')"
}

Write-Host "Syncing $($map.Count) env-vars to $TargetHost ..." -ForegroundColor Cyan
Invoke-Command -ComputerName $TargetHost -ScriptBlock {
    param($envMap, $restart)
    foreach ($k in $envMap.Keys) {
        [Environment]::SetEnvironmentVariable($k, $envMap[$k], "Machine")
    }
    if ($restart -and (Get-Service backend -ErrorAction SilentlyContinue)) {
        & C:\Tools\nssm\nssm.exe stop backend 2>&1 | Out-Null
        Start-Sleep -Seconds 3
        & C:\Tools\nssm\nssm.exe start backend 2>&1 | Out-Null
    }
} -ArgumentList $map, $RestartService.IsPresent

Write-Host "Env sync complete." -ForegroundColor Green

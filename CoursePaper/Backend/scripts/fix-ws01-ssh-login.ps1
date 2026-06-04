# WS01 console — run as LAB\Administrator (elevated).
# Ensures LAB\monitor can log in via SSH with password (backend uses WINRM_PASSWORD).

#Requires -RunAsAdministrator

$ErrorActionPreference = 'Stop'
$monitor = 'LAB\monitor'

Write-Host "=== SSH login for $monitor ===" -ForegroundColor Cyan

# Local Administrators (required for some OpenSSH builds + CIM metrics script)
$admins = Get-LocalGroupMember -Group Administrators -ErrorAction SilentlyContinue
if (-not ($admins | Where-Object { $_.Name -match 'monitor' })) {
    Add-LocalGroupMember -Group Administrators -Member $monitor
    Write-Host "Added $monitor to local Administrators." -ForegroundColor Green
} else {
    Write-Host "$monitor already in local Administrators." -ForegroundColor Green
}

$sshdConfig = 'C:\ProgramData\ssh\sshd_config'
$backup = "$sshdConfig.bak-$(Get-Date -Format 'yyyyMMdd-HHmmss')"
Copy-Item $sshdConfig $backup -Force

$content = Get-Content $sshdConfig -Raw
$lines = @(
    '',
    '# --- lab monitoring (fix-ws01-ssh-login.ps1) ---',
    'PasswordAuthentication yes',
    'PubkeyAuthentication yes',
    'PermitEmptyPasswords no'
)
$needed = $false
foreach ($line in @('PasswordAuthentication yes', 'PubkeyAuthentication yes')) {
    $key = ($line -split ' ')[0]
    if ($content -notmatch "(?m)^\s*$key\s") {
        $needed = $true
    }
}
if ($needed) {
    Add-Content -Path $sshdConfig -Value ($lines -join "`r`n")
    Write-Host "Appended auth settings to sshd_config (backup: $backup)" -ForegroundColor Green
} else {
    Write-Host "sshd_config already has PasswordAuthentication." -ForegroundColor Green
}

Restart-Service sshd
Get-Service sshd | Format-Table Name, Status, StartType -AutoSize

Write-Host ""
Write-Host "Test from LAB-DEV (enter monitor password when prompted):" -ForegroundColor Yellow
Write-Host "  ssh -o StrictHostKeyChecking=no ${monitor}@192.168.10.10 hostname"
Write-Host "Password must match WINRM_PASSWORD on LAB-DEV Machine env." -ForegroundColor Yellow

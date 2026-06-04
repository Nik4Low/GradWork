# Run on WS01 console as LAB\Administrator (elevated PowerShell).
# Fixes common dual-adapter confusion after domain join + completes OpenSSH Server install.
# NAT (Ethernet) = internet; LabNet = domain lab only (no default gateway is OK).

#Requires -RunAsAdministrator

$ErrorActionPreference = 'Stop'

Write-Host "=== WS01 network + OpenSSH fix ===" -ForegroundColor Cyan
Write-Host "Hostname: $env:COMPUTERNAME"

# --- 1. Show current state ---
Write-Host "`n--- Adapters ---" -ForegroundColor Yellow
Get-NetAdapter | Where-Object Status -eq 'Up' | Format-Table Name, InterfaceDescription, Status -AutoSize

Write-Host "--- IPv4 ---" -ForegroundColor Yellow
Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' } |
    Format-Table IPAddress, InterfaceAlias, PrefixLength -AutoSize

Write-Host "--- Default route (should be via NAT Ethernet -> 10.0.2.2) ---" -ForegroundColor Yellow
Get-NetRoute -DestinationPrefix '0.0.0.0/0' | Format-Table DestinationPrefix, NextHop, InterfaceAlias, RouteMetric -AutoSize

Write-Host "--- Connection profiles ---" -ForegroundColor Yellow
Get-NetConnectionProfile | Format-Table InterfaceAlias, NetworkCategory, IPv4Connectivity -AutoSize

# --- 2. Metrics: prefer NAT for internet, LabNet only for 192.168.10.0/24 ---
$labAlias = 'LabNet'
$natAlias = 'Ethernet'
foreach ($a in @($labAlias, $natAlias)) {
    if (-not (Get-NetAdapter -Name $a -ErrorAction SilentlyContinue)) {
        Write-Warning "Adapter '$a' not found — adjust names in script if yours differ."
    }
}
if (Get-NetAdapter -Name $labAlias -ErrorAction SilentlyContinue) {
    Set-NetIPInterface -InterfaceAlias $labAlias -InterfaceMetric 50 -ErrorAction SilentlyContinue
    Write-Host "Set $labAlias InterfaceMetric = 50" -ForegroundColor Green
}
if (Get-NetAdapter -Name $natAlias -ErrorAction SilentlyContinue) {
    Set-NetIPInterface -InterfaceAlias $natAlias -InterfaceMetric 10 -ErrorAction SilentlyContinue
    Write-Host "Set $natAlias InterfaceMetric = 10" -ForegroundColor Green
}

# --- 3. DNS: DC on LabNet only; NAT uses DHCP from VirtualBox ---
if (Get-NetAdapter -Name $labAlias -ErrorAction SilentlyContinue) {
    Set-DnsClientServerAddress -InterfaceAlias $labAlias -ServerAddresses 192.168.10.1
    Write-Host "LabNet DNS = 192.168.10.1" -ForegroundColor Green
}
if (Get-NetAdapter -Name $natAlias -ErrorAction SilentlyContinue) {
    Set-DnsClientServerAddress -InterfaceAlias $natAlias -ResetServerAddresses
    Write-Host "Ethernet DNS reset to DHCP (removes stray 192.168.0.1 etc.)" -ForegroundColor Green
}

# --- 4. LabNet must NOT have a default gateway (domain LAN) ---
$badGw = Get-NetRoute -InterfaceAlias $labAlias -DestinationPrefix '0.0.0.0/0' -ErrorAction SilentlyContinue
if ($badGw) {
    Write-Host "Removing wrong default gateway on $labAlias ..." -ForegroundColor Yellow
    $badGw | Remove-NetRoute -Confirm:$false
}

# --- 5. Internet smoke test ---
Write-Host "`n--- Internet test (via NAT) ---" -ForegroundColor Yellow
ping 8.8.8.8 -n 2
Test-NetConnection 8.8.8.8 -Port 443 -WarningAction SilentlyContinue | Select-Object TcpTestSucceeded

# --- 6. OpenSSH Server (stuck InstallPending) ---
Write-Host "`n--- OpenSSH Server ---" -ForegroundColor Yellow
# Literal name — do not rely on variable after Remove-WindowsCapability (can break on some hosts).
$OpenSshServerCap = 'OpenSSH.Server~~~~0.0.1.0'

function Get-OpenSshServerState {
    $c = Get-WindowsCapability -Online | Where-Object { $_.Name -eq $OpenSshServerCap } | Select-Object -First 1
    if ($c) { return $c.State }
    return 'NotPresent'
}

$stateBefore = Get-OpenSshServerState
Write-Host "Before: $stateBefore"

if ($stateBefore -eq 'Installed') {
    Write-Host "Already Installed." -ForegroundColor Green
} elseif ($stateBefore -eq 'InstallPending') {
    Write-Host "InstallPending — try remove, then install; reboot if still stuck." -ForegroundColor Yellow
    try {
        Remove-WindowsCapability -Online -Name $OpenSshServerCap -NoRestart -ErrorAction Stop
        Write-Host "Removed pending install." -ForegroundColor Green
    } catch {
        Write-Warning "Remove failed: $_"
        Write-Host "Reboot WS01, then run this script again (recommended for InstallPending)." -ForegroundColor Yellow
    }
    Start-Sleep -Seconds 5
    $stateBefore = Get-OpenSshServerState
    Write-Host "State after remove: $stateBefore"
}

if ((Get-OpenSshServerState) -ne 'Installed') {
    Write-Host "Installing OpenSSH Server (internet via NAT Ethernet) ..." -ForegroundColor Yellow
    try {
        Add-WindowsCapability -Online -Name $OpenSshServerCap
    } catch {
        Write-Warning "Add-WindowsCapability failed: $_"
        Write-Host "Trying DISM ..." -ForegroundColor Yellow
        dism.exe /Online /Add-Capability /CapabilityName:$OpenSshServerCap /NoRestart
    }
    Write-Host "After: $(Get-OpenSshServerState)"
}

$stateFinal = Get-OpenSshServerState
if ($stateFinal -ne 'Installed') {
    Write-Host "`nOpenSSH Server is still '$stateFinal'." -ForegroundColor Red
    Write-Host "1) Reboot WS01" -ForegroundColor Yellow
    Write-Host "2) Run this script again, OR: Settings -> Apps -> Optional features -> OpenSSH Server" -ForegroundColor Yellow
    Write-Host "3) Or: dism /online /add-capability /capabilityname:OpenSSH.Server~~~~0.0.1.0" -ForegroundColor Yellow
    exit 1
}

Start-Service sshd -ErrorAction SilentlyContinue
Set-Service sshd -StartupType Automatic
Enable-NetFirewallRule -Name 'OpenSSH-Server-In-TCP' -ErrorAction SilentlyContinue
if (-not (Get-NetFirewallRule -DisplayName 'Lab SSH' -ErrorAction SilentlyContinue)) {
    New-NetFirewallRule -DisplayName 'Lab SSH' -Direction Inbound `
        -LocalPort 22 -Protocol TCP -RemoteAddress 192.168.10.0/24 -Action Allow
}
Get-Service sshd | Format-Table Name, Status, StartType -AutoSize
Get-NetTCPConnection -LocalPort 22 -State Listen -ErrorAction SilentlyContinue | Select-Object LocalAddress, LocalPort, State

Write-Host "`nDone. From LAB-DEV test:" -ForegroundColor Green
Write-Host "  Test-NetConnection 192.168.10.10 -Port 22"
Write-Host "  ssh -o StrictHostKeyChecking=no LAB\monitor@192.168.10.10 hostname"

# Enable WinRM remoting for LAB\monitor on lab workstations (run on each host as Administrator).
param(
    [string[]]$Hosts = @("ws01.lab.local", "lab-dev.lab.local"),
    [string]$MonitorUser = "LAB\monitor"
)

$ErrorActionPreference = "Stop"

foreach ($computer in $Hosts) {
    Write-Host "=== Configuring WinRM on $computer ===" -ForegroundColor Cyan
    Invoke-Command -ComputerName $computer -ScriptBlock {
        param($user)
        Enable-PSRemoting -Force -SkipNetworkProfileCheck
        Set-Item WSMan:\localhost\Client\TrustedHosts -Value "*" -Force
        if (-not (Get-LocalUser -Name ($user -replace '^.*\\', '') -ErrorAction SilentlyContinue)) {
            Write-Warning "Local user for $user must exist and be in Remote Management Users"
        }
        $rule = Get-NetFirewallRule -DisplayName "Windows Remote Management (HTTP-In)" -ErrorAction SilentlyContinue
        if ($rule) { Enable-NetFirewallRule -DisplayName "Windows Remote Management (HTTP-In)" }
        Write-Output "WinRM enabled on $env:COMPUTERNAME"
    } -ArgumentList $MonitorUser
}

Write-Host "Done. Verify with: Invoke-Command -ComputerName ws01.lab.local -Credential (Get-Credential $MonitorUser) -ScriptBlock { hostname }" -ForegroundColor Green

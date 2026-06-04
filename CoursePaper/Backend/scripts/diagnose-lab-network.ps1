# Run from LAB-DEV to compare lab hosts (uses WinRM + Machine WINRM_PASSWORD).
# Usage: .\diagnose-lab-network.ps1

param(
    [string[]]$Targets = @('lab-dc.lab.local', 'ws01.lab.local', 'lab-dev.lab.local')
)

$ErrorActionPreference = 'Stop'
$wpw = [Environment]::GetEnvironmentVariable('WINRM_PASSWORD', 'Machine')
if (-not $wpw) { throw 'Set WINRM_PASSWORD (Machine) on this host first.' }
$cred = New-Object PSCredential('LAB\monitor', (ConvertTo-SecureString $wpw -AsPlainText -Force))

$scriptBlock = {
    $r = [ordered]@{}
    $r.Hostname = $env:COMPUTERNAME
    $r.Adapters = Get-NetAdapter | Where-Object Status -eq 'Up' | Select-Object Name, Status
    $r.IPv4 = Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' } |
        Select-Object IPAddress, InterfaceAlias, PrefixLength
    $r.DefaultRoute = Get-NetRoute -DestinationPrefix '0.0.0.0/0' -ErrorAction SilentlyContinue |
        Select-Object NextHop, InterfaceAlias, RouteMetric
    $r.Profiles = Get-NetConnectionProfile | Select-Object InterfaceAlias, NetworkCategory, IPv4Connectivity
    $r.DNS = Get-DnsClientServerAddress -AddressFamily IPv4 |
        Where-Object { $_.ServerAddresses } | Select-Object InterfaceAlias, ServerAddresses
    $r.OpenSSH = Get-WindowsCapability -Online | Where-Object Name -like 'OpenSSH.Server*' |
        Select-Object Name, State
    $r.Sshd = (Get-Service sshd -ErrorAction SilentlyContinue | Select-Object Status, StartType)
    $r.PingInternet = (Test-Connection 8.8.8.8 -Count 1 -Quiet -ErrorAction SilentlyContinue)
    $r.Tcp22 = (Test-NetConnection -ComputerName 127.0.0.1 -Port 22 -WarningAction SilentlyContinue).TcpTestSucceeded
    [pscustomobject]$r
}

foreach ($t in $Targets) {
    Write-Host "`n========== $t ==========" -ForegroundColor Cyan
    try {
        if ($t -eq 'lab-dev.lab.local' -and $env:COMPUTERNAME -eq 'LAB-DEV') {
            & $scriptBlock | Format-List
        } else {
            Invoke-Command -ComputerName $t -Credential $cred -ScriptBlock $scriptBlock | Format-List
        }
    } catch {
        Write-Host "FAILED: $_" -ForegroundColor Red
    }
}

# Enable OpenSSH Server on lab Windows hosts for SSH metric polling (run on each host as Administrator).

param(

    [string[]]$Hosts = @("lab-dc.lab.local", "ws01.lab.local", "lab-dev.lab.local"),

    [string]$MonitorUser = "LAB\monitor"

)



$ErrorActionPreference = "Stop"



foreach ($computer in $Hosts) {

    Write-Host "=== OpenSSH Server on $computer ===" -ForegroundColor Cyan

    Invoke-Command -ComputerName $computer -ScriptBlock {

        param($user)

        $cap = Get-WindowsCapability -Online | Where-Object Name -like 'OpenSSH.Server*'

        if ($cap.State -ne 'Installed') {

            Add-WindowsCapability -Online -Name $cap.Name

        }

        Start-Service sshd -ErrorAction SilentlyContinue

        Set-Service -Name sshd -StartupType Automatic

        $fw = Get-NetFirewallRule -Name 'OpenSSH-Server-In-TCP' -ErrorAction SilentlyContinue

        if ($fw) { Enable-NetFirewallRule -Name 'OpenSSH-Server-In-TCP' }

        Write-Output "sshd running on $env:COMPUTERNAME (port 22)"

        Write-Output "Add $user authorized key or password auth per lab policy"

    } -ArgumentList $MonitorUser

}



Write-Host "From LAB-DEV test:" -ForegroundColor Green

Write-Host "  ssh -o StrictHostKeyChecking=no $MonitorUser@192.168.10.10 hostname"


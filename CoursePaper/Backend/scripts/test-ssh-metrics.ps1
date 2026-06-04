# Test SSH metrics with password from Machine env (no prompt) - same creds as backend.
param([string]$TargetHost = "192.168.10.10")

$ErrorActionPreference = "Stop"
$user = [Environment]::GetEnvironmentVariable("WINRM_USER", "Machine")
$pass = [Environment]::GetEnvironmentVariable("WINRM_PASSWORD", "Machine")
if (-not $user) { $user = "LAB\monitor" }
if (-not $pass) { Write-Host "FAIL: WINRM_PASSWORD (Machine) not set"; exit 1 }

Write-Host "=== SSH metrics test: $TargetHost as $user ===" -ForegroundColor Cyan

if (-not (Get-Module -ListAvailable -Name Posh-SSH)) {
    Install-Module Posh-SSH -Scope CurrentUser -Force -AllowClobber
}
Import-Module Posh-SSH

$cred = New-Object PSCredential($user, (ConvertTo-SecureString $pass -AsPlainText -Force))
$session = New-SSHSession -ComputerName $TargetHost -Credential $cred -AcceptKey -ConnectionTimeout 20
if (-not $session) { Write-Host "FAIL: SSH session"; exit 1 }

$sid = $session.SessionId
$r1 = Invoke-SSHCommand -SessionId $sid -Command "(Get-CimInstance Win32_Processor).LoadPercentage"
Write-Host "CPU %: $($r1.Output.Trim())"
$r2 = Invoke-SSHCommand -SessionId $sid -Command "(Get-CimInstance Win32_OperatingSystem).Caption"
Write-Host "OS: $($r2.Output.Trim())"
$r3 = Invoke-SSHCommand -SessionId $sid -Command "(Get-CimInstance Win32_OperatingSystem | ForEach-Object { [math]::Round((1 - $_.FreePhysicalMemory/$_.TotalVisibleMemorySize)*100,1) })"
Write-Host "RAM used %: $($r3.Output.Trim())"

Remove-SSHSession -SessionId $sid | Out-Null
Write-Host "OK - password from Machine env, no manual entry (backend uses SSHJ the same way)." -ForegroundColor Green

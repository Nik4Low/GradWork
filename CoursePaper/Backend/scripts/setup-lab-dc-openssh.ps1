# Install OpenSSH Server on LAB-DC when Windows Update is unavailable (offline DC).
# Run from LAB-DEV as LAB\monitor (Domain Admin). Uses Win32-OpenSSH + SYSTEM scheduled task.
# After success: monitoring.ssh.skip-target-ids empty, lab-dc station target enabled.

param(
    [string]$DcHost = 'lab-dc.lab.local',
    [string]$DcIp = '192.168.10.1',
    [string]$OpenSshZipUrl = 'https://github.com/PowerShell/Win32-OpenSSH/releases/download/v9.5.0.0p1-Beta/OpenSSH-Win64.zip'
)

$ErrorActionPreference = 'Stop'

$pw = [Environment]::GetEnvironmentVariable('WINRM_PASSWORD', 'Machine')
if (-not $pw) { throw 'WINRM_PASSWORD (Machine) is required.' }
$sec = ConvertTo-SecureString $pw -AsPlainText -Force
$cred = New-Object PSCredential ('LAB\monitor', $sec)

$zip = Join-Path $env:TEMP 'OpenSSH-Win64.zip'
$extract = Join-Path $env:TEMP 'OpenSSH-Win64-payload'
if (-not (Test-Path $zip)) {
    Write-Host "Downloading Win32-OpenSSH ..." -ForegroundColor Cyan
    Invoke-WebRequest -Uri $OpenSshZipUrl -OutFile $zip -UseBasicParsing
}
if (Test-Path $extract) { Remove-Item $extract -Recurse -Force }
Expand-Archive -Path $zip -DestinationPath $extract -Force
$src = Join-Path $extract 'OpenSSH-Win64'
if (-not (Test-Path $src)) { throw "Expected folder not found: $src" }

$remoteTemp = "\\$DcHost\C$\Windows\Temp\OpenSSH-Win64"
Write-Host "Copying payload to $remoteTemp ..." -ForegroundColor Cyan
if (Test-Path $remoteTemp) { Remove-Item $remoteTemp -Recurse -Force }
New-Item -ItemType Directory -Force -Path $remoteTemp | Out-Null
robocopy $src $remoteTemp /E /NFL /NDL /NJH /NJS /nc /ns /np | Out-Null
if ($LASTEXITCODE -ge 8) { throw "robocopy failed ($LASTEXITCODE)" }

$installScript = @'
$ErrorActionPreference = "Stop"
$log = "C:\Windows\Temp\openssh-win32-install.log"
function Log($m) { "$(Get-Date -Format o) $m" | Tee-Object -FilePath $log -Append }
$src = "C:\Windows\Temp\OpenSSH-Win64"
$dest = "C:\Program Files\OpenSSH"
Log "Win32 OpenSSH install on $env:COMPUTERNAME"
if (-not (Test-Path $src)) { Log "Missing $src"; exit 1 }
if (Test-Path $dest) { Remove-Item $dest -Recurse -Force }
New-Item -ItemType Directory -Force -Path $dest | Out-Null
Copy-Item -Path (Join-Path $src '*') -Destination $dest -Recurse -Force
powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $dest 'install-sshd.ps1')
foreach ($fix in @('FixHostFilePermissions.ps1','FixUserFilePermissions.ps1')) {
  $p = Join-Path $dest $fix
  if (Test-Path $p) { powershell.exe -NoProfile -ExecutionPolicy Bypass -File $p | Out-Null }
}
$regPath = 'HKLM:\SOFTWARE\OpenSSH'
if (-not (Test-Path $regPath)) { New-Item -Path $regPath -Force | Out-Null }
Set-ItemProperty -Path $regPath -Name DefaultShell -Value 'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe'
$cfgPath = 'C:\ProgramData\ssh\sshd_config'
$cfg = Get-Content $cfgPath -Raw
if ($cfg -notmatch '(?m)^PasswordAuthentication yes') {
  Add-Content $cfgPath "`r`nPasswordAuthentication yes`r`nPubkeyAuthentication yes"
}
if ($cfg -notmatch 'Match Group administrators[\s\S]*PasswordAuthentication yes') {
  $cfg = $cfg -replace '(Match Group administrators\r?\n\s+AuthorizedKeysFile[^\r\n]+)',
    "`$1`r`n       PasswordAuthentication yes`r`n       PubkeyAuthentication yes"
  Set-Content $cfgPath $cfg -NoNewline
}
Set-Service sshd -StartupType Automatic
Start-Service sshd
if (-not (Get-NetFirewallRule -DisplayName 'Lab SSH' -ErrorAction SilentlyContinue)) {
  New-NetFirewallRule -DisplayName 'Lab SSH' -Direction Inbound -LocalPort 22 -Protocol TCP `
    -RemoteAddress 192.168.10.0/24 -Action Allow | Out-Null
}
Restart-Service sshd
Log "sshd=$((Get-Service sshd).Status) listeners=$((Get-NetTCPConnection -LocalPort 22 -State Listen -EA SilentlyContinue | Measure-Object).Count)"
'@

Write-Host "Installing on $DcHost (SYSTEM task) ..." -ForegroundColor Cyan
Invoke-Command -ComputerName $DcHost -Credential $cred -ScriptBlock {
    param($inner)
    $path = 'C:\Windows\Temp\install-openssh-win32.ps1'
    Set-Content -Path $path -Value $inner -Encoding UTF8
    $action = New-ScheduledTaskAction -Execute 'powershell.exe' -Argument "-NoProfile -ExecutionPolicy Bypass -File `"$path`""
    $principal = New-ScheduledTaskPrincipal -UserId 'SYSTEM' -LogonType ServiceAccount -RunLevel Highest
    Register-ScheduledTask -TaskName 'LabInstallOpenSSHWin32' -Action $action -Principal $principal -Force | Out-Null
    Start-ScheduledTask -TaskName 'LabInstallOpenSSHWin32'
    Start-Sleep -Seconds 20
    Get-Content 'C:\Windows\Temp\openssh-win32-install.log' -ErrorAction SilentlyContinue
} -ArgumentList $installScript

$tcp = New-Object System.Net.Sockets.TcpClient
try {
    $tcp.Connect($DcIp, 22)
    Write-Host "TCP $DcIp`:22 OK" -ForegroundColor Green
} catch {
    Write-Host "TCP $DcIp`:22 FAILED: $_" -ForegroundColor Red
    exit 1
} finally { $tcp.Close() }

Write-Host "Test metrics (needs Posh-SSH): .\test-ssh-metrics.ps1 -TargetHost $DcIp" -ForegroundColor Yellow

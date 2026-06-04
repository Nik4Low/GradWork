# Регистрирует задачу: при старте сервера запускается simulate-traffic.ps1.
# Сервер раз в 25 сек опрашивает станции по WinRM — трафик виден в мониторинге.
# Запускать на сервере (контроллере домена). По умолчанию задача выполняется от текущего
# пользователя, чтобы был доступ к расшаренной папке (Z: или \\VBOXSVR). Для теста:
#   & "Z:\testGradWork\scripts\simulate-traffic.ps1"

param(
    [switch]$AsSystem  # если указан — регистрировать от SYSTEM (может не видеть share)
)

$scriptPath = $null
if (Test-Path "\\VBOXSVR\VM_Share\testGradWork\scripts\simulate-traffic.ps1") {
    $scriptPath = "\\VBOXSVR\VM_Share\testGradWork\scripts\simulate-traffic.ps1"
} elseif (Test-Path "Z:\testGradWork\scripts\simulate-traffic.ps1") {
    $scriptPath = "Z:\testGradWork\scripts\simulate-traffic.ps1"
} else {
    $scriptPath = Join-Path $PSScriptRoot "simulate-traffic.ps1"
}

if (-not (Test-Path $scriptPath)) {
    Write-Host "ERROR: Script not found at $scriptPath" -ForegroundColor Red
    exit 1
}
Write-Host "Using script: $scriptPath"

$taskName = "TrafficSimulator"
$existing = Get-ScheduledTask -TaskName $taskName -ErrorAction SilentlyContinue
if ($existing) {
    Unregister-ScheduledTask -TaskName $taskName -Confirm:$false
    Write-Host "Removed existing task '$taskName'"
}

$action = New-ScheduledTaskAction -Execute "powershell.exe" `
    -Argument "-ExecutionPolicy Bypass -NoProfile -WindowStyle Hidden -File `"$scriptPath`""
$trigger = New-ScheduledTaskTrigger -AtStartup
$trigger.Delay = "PT1M"
$settings = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries `
    -StartWhenAvailable -ExecutionTimeLimit (New-TimeSpan -Hours 8760) -RestartCount 999

if ($AsSystem) {
    Register-ScheduledTask -TaskName $taskName -Action $action -Trigger $trigger -Settings $settings `
        -User "SYSTEM" -RunLevel Highest -Description "Polls workstations via WinRM every 25s (runs as SYSTEM; share may be unavailable)"
    Write-Host "Task '$taskName' registered as SYSTEM. If traffic does not appear, re-run without -AsSystem and enter your password."
} else {
    $currentUser = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
    Write-Host "Registering task as user: $currentUser (so shared folder is accessible)"
    $securePass = Read-Host "Enter password for $currentUser" -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePass)
    $plainPass = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    try {
        Register-ScheduledTask -TaskName $taskName -Action $action -Trigger $trigger -Settings $settings `
            -User $currentUser -Password $plainPass -RunLevel Highest `
            -Description "Polls workstations via WinRM every 25s for visible network traffic"
        Write-Host "Task '$taskName' registered successfully."
    } catch {
        Write-Host "Error: $_" -ForegroundColor Red
        exit 1
    }
}

Write-Host "Task starts 1 min after boot. To run now: Start-ScheduledTask -TaskName '$taskName'"
Write-Host "To test traffic immediately (in this window): & `"$scriptPath`""

$shareName = "VM_Share"
$scriptUNC = "\\VBOXSVR\$shareName\testGradWork\scripts\collect-metrics.ps1"

Write-Host "Checking VirtualBox shared folder access..."
if (-not (Test-Path "\\VBOXSVR\$shareName")) {
    Write-Host "WARNING: \\VBOXSVR\$shareName is not accessible." -ForegroundColor Yellow
    Write-Host "Trying mapped drive Z: instead..." -ForegroundColor Yellow

    if (Test-Path "Z:\testGradWork\scripts\collect-metrics.ps1") {
        $scriptUNC = "Z:\testGradWork\scripts\collect-metrics.ps1"
        Write-Host "Using mapped drive: $scriptUNC"
    } else {
        Write-Host "ERROR: Cannot find the script at UNC or mapped drive!" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "UNC path OK: $scriptUNC"
}

$taskName = "MetricsCollector"

$existingTask = Get-ScheduledTask -TaskName $taskName -ErrorAction SilentlyContinue
if ($existingTask) {
    Unregister-ScheduledTask -TaskName $taskName -Confirm:$false
    Write-Host "Removed existing task '$taskName'"
}

$action = New-ScheduledTaskAction `
    -Execute "powershell.exe" `
    -Argument "-ExecutionPolicy Bypass -NoProfile -File `"$scriptUNC`""

$triggerStartup = New-ScheduledTaskTrigger -AtStartup
$triggerStartup.Delay = "PT30S"

$triggerRepeat = New-ScheduledTaskTrigger `
    -Once `
    -At (Get-Date) `
    -RepetitionInterval (New-TimeSpan -Minutes 1)

$settings = New-ScheduledTaskSettingsSet `
    -AllowStartIfOnBatteries `
    -DontStopIfGoingOnBatteries `
    -StartWhenAvailable `
    -MultipleInstances IgnoreNew `
    -ExecutionTimeLimit (New-TimeSpan -Minutes 5) `
    -RestartCount 3 `
    -RestartInterval (New-TimeSpan -Minutes 1)

$currentUser = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
Write-Host "Registering task as user: $currentUser"
$securePass = Read-Host "Enter password for $currentUser" -AsSecureString
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePass)
$plainPass = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)

try {
    Register-ScheduledTask `
        -TaskName $taskName `
        -Action $action `
        -Trigger @($triggerStartup, $triggerRepeat) `
        -Settings $settings `
        -User $currentUser `
        -Password $plainPass `
        -RunLevel Highest `
        -Description "Collects CPU/RAM/Disk/Network metrics from domain machines. Starts at boot + repeats every 60s." `
        -ErrorAction Stop

    Start-ScheduledTask -TaskName $taskName

    Write-Host ""
    Write-Host "Task '$taskName' registered successfully."
    Write-Host "  - Runs as: $currentUser"
    Write-Host "  - Starts automatically 30s after server boot"
    Write-Host "  - Repeats every 60 seconds"
    Write-Host "  - Task has been started immediately"
} catch {
    Write-Host "ERROR: Failed to register task: $_" -ForegroundColor Red
    exit 1
}
Write-Host ""
Write-Host "To check status:  Get-ScheduledTask -TaskName '$taskName'"
Write-Host "To run now:       Start-ScheduledTask -TaskName '$taskName'"
Write-Host "To remove:        Unregister-ScheduledTask -TaskName '$taskName'"

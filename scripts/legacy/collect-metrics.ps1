param(
    [string]$LogsDir = (Join-Path $PSScriptRoot "..\logs")
)

Import-Module ActiveDirectory -ErrorAction SilentlyContinue

$processedDir = Join-Path $LogsDir "processed"
if (-not (Test-Path $LogsDir))      { New-Item -ItemType Directory -Path $LogsDir -Force | Out-Null }
if (-not (Test-Path $processedDir)) { New-Item -ItemType Directory -Path $processedDir -Force | Out-Null }

$timestamp = (Get-Date).ToString("o")
$computers = @($env:COMPUTERNAME)

try {
    $adComputers = Get-ADComputer -Filter * | Select-Object -ExpandProperty Name
    foreach ($pc in $adComputers) {
        if ($computers -notcontains $pc) { $computers += $pc }
    }
} catch {}

function Collect-LocalMetrics {
    $entry = @{
        cpu_percent           = $null
        ram_total_gb          = $null
        ram_used_gb           = $null
        ram_used_percent      = $null
        network_in_bytes_sec  = $null
        network_out_bytes_sec = $null
        os                    = ""
        domain                = ""
        ip                    = ""
        mac                   = ""
        disks                 = @()
    }

    try {
        $cpu = Get-CimInstance Win32_Processor | Measure-Object -Property LoadPercentage -Average
        $entry.cpu_percent = [math]::Round($cpu.Average, 1)
    } catch {}

    try {
        $osInfo = Get-CimInstance Win32_OperatingSystem
        $totalGb = [math]::Round($osInfo.TotalVisibleMemorySize / 1MB, 2)
        $freeGb  = [math]::Round($osInfo.FreePhysicalMemory / 1MB, 2)
        $usedGb  = [math]::Round($totalGb - $freeGb, 2)
        $entry.ram_total_gb     = $totalGb
        $entry.ram_used_gb      = $usedGb
        $entry.ram_used_percent = if ($totalGb -gt 0) { [math]::Round(($usedGb / $totalGb) * 100, 1) } else { 0 }
        $entry.os = $osInfo.Caption
        $entry.domain = (Get-CimInstance Win32_ComputerSystem).Domain
    } catch {}

    try {
        $net = Get-CimInstance Win32_PerfFormattedData_Tcpip_NetworkInterface
        $entry.network_in_bytes_sec  = [long]($net | Measure-Object -Property BytesReceivedPersec -Sum).Sum
        $entry.network_out_bytes_sec = [long]($net | Measure-Object -Property BytesSentPersec -Sum).Sum
    } catch {}

    try {
        $disks = Get-CimInstance Win32_LogicalDisk -Filter "DriveType=3"
        $entry.disks = @($disks | ForEach-Object {
            @{
                drive    = $_.DeviceID
                total_gb = [math]::Round($_.Size / 1GB, 2)
                free_gb  = [math]::Round($_.FreeSpace / 1GB, 2)
                used_pct = [math]::Round((1 - $_.FreeSpace / $_.Size) * 100, 1)
            }
        })
    } catch {}

    try {
        $netConfigs = Get-CimInstance Win32_NetworkAdapterConfiguration |
                      Where-Object { $_.IPAddress -and $_.IPAddress.Count -gt 0 }
        $bestConfig = $null
        foreach ($nc in $netConfigs) {
            $ipv4 = $nc.IPAddress | Where-Object { $_ -match '^\d+\.\d+\.\d+\.\d+$' }
            $internalIp = $ipv4 | Where-Object { $_ -match '^192\.168\.' }
            if ($internalIp) { $bestConfig = $nc; break }
            if (-not $bestConfig) { $bestConfig = $nc }
        }
        if ($bestConfig) {
            $allIps = $bestConfig.IPAddress | Where-Object { $_ -match '^\d+\.\d+\.\d+\.\d+$' }
            $preferred = $allIps | Where-Object { $_ -match '^192\.168\.' } | Select-Object -First 1
            if (-not $preferred) { $preferred = $allIps | Select-Object -First 1 }
            $entry.ip  = $preferred -as [string]
            $entry.mac = $bestConfig.MACAddress
        }
    } catch {}

    return $entry
}

$machines = @()

# Сначала опрашиваем все удалённые машины (Invoke-Command), затем собираем метрики локальной,
# чтобы снимок сервера отражал трафик отправки к станциям (BytesSentPersec).
foreach ($pc in $computers) {
    $isLocal = ($pc -eq $env:COMPUTERNAME)
    if ($isLocal) { continue }

    $entry = @{
        hostname              = $pc
        ip                    = ""
        mac                   = ""
        os                    = ""
        domain                = ""
        status                = "offline"
        cpu_percent           = $null
        ram_total_gb          = $null
        ram_used_gb           = $null
        ram_used_percent      = $null
        network_in_bytes_sec  = $null
        network_out_bytes_sec = $null
        disks                 = @()
    }

    $reachable = $false
    try {
        $reachable = (Test-Connection -ComputerName $pc -Count 1 -Quiet -ErrorAction SilentlyContinue)
    } catch { $reachable = $false }

    if (-not $reachable) {
        $machines += $entry
        continue
    }

    $entry.status = "online"

    try {
        $remoteData = Invoke-Command -ComputerName $pc -ScriptBlock {
            $r = @{}
            try {
                $cpu = Get-CimInstance Win32_Processor | Measure-Object -Property LoadPercentage -Average
                $r.cpu_percent = [math]::Round($cpu.Average, 1)
            } catch { $r.cpu_percent = $null }

            try {
                $osInfo = Get-CimInstance Win32_OperatingSystem
                $totalGb = [math]::Round($osInfo.TotalVisibleMemorySize / 1MB, 2)
                $freeGb  = [math]::Round($osInfo.FreePhysicalMemory / 1MB, 2)
                $usedGb  = [math]::Round($totalGb - $freeGb, 2)
                $r.ram_total_gb     = $totalGb
                $r.ram_used_gb      = $usedGb
                $r.ram_used_percent = if ($totalGb -gt 0) { [math]::Round(($usedGb / $totalGb) * 100, 1) } else { 0 }
                $r.os = $osInfo.Caption
                $r.domain = (Get-CimInstance Win32_ComputerSystem).Domain
            } catch {}

            try {
                $net = Get-CimInstance Win32_PerfFormattedData_Tcpip_NetworkInterface
                $r.network_in_bytes_sec  = [long]($net | Measure-Object -Property BytesReceivedPersec -Sum).Sum
                $r.network_out_bytes_sec = [long]($net | Measure-Object -Property BytesSentPersec -Sum).Sum
            } catch { $r.network_in_bytes_sec = 0; $r.network_out_bytes_sec = 0 }

            try {
                $disks = Get-CimInstance Win32_LogicalDisk -Filter "DriveType=3"
                $r.disks = @($disks | ForEach-Object {
                    @{
                        drive    = $_.DeviceID
                        total_gb = [math]::Round($_.Size / 1GB, 2)
                        free_gb  = [math]::Round($_.FreeSpace / 1GB, 2)
                        used_pct = [math]::Round((1 - $_.FreeSpace / $_.Size) * 100, 1)
                    }
                })
            } catch { $r.disks = @() }

            try {
                $netConfigs = Get-CimInstance Win32_NetworkAdapterConfiguration |
                              Where-Object { $_.IPAddress -and $_.IPAddress.Count -gt 0 }
                $best = $null
                foreach ($nc in $netConfigs) {
                    $ipv4 = $nc.IPAddress | Where-Object { $_ -match '^\d+\.\d+\.\d+\.\d+$' }
                    $internalIp = $ipv4 | Where-Object { $_ -match '^192\.168\.' }
                    if ($internalIp) { $best = $nc; break }
                    if (-not $best) { $best = $nc }
                }
                if ($best) {
                    $allIps = $best.IPAddress | Where-Object { $_ -match '^\d+\.\d+\.\d+\.\d+$' }
                    $pref = $allIps | Where-Object { $_ -match '^192\.168\.' } | Select-Object -First 1
                    if (-not $pref) { $pref = $allIps | Select-Object -First 1 }
                    $r.ip  = $pref -as [string]
                    $r.mac = $best.MACAddress
                }
            } catch {}

            return $r
        } -ErrorAction Stop

        if ($remoteData.cpu_percent -ne $null)           { $entry.cpu_percent = $remoteData.cpu_percent }
        if ($remoteData.ram_total_gb -ne $null)           { $entry.ram_total_gb = $remoteData.ram_total_gb }
        if ($remoteData.ram_used_gb -ne $null)            { $entry.ram_used_gb = $remoteData.ram_used_gb }
        if ($remoteData.ram_used_percent -ne $null)       { $entry.ram_used_percent = $remoteData.ram_used_percent }
        if ($remoteData.os)                               { $entry.os = $remoteData.os }
        if ($remoteData.domain)                           { $entry.domain = $remoteData.domain }
        if ($remoteData.ip)                               { $entry.ip = $remoteData.ip }
        if ($remoteData.mac)                              { $entry.mac = $remoteData.mac }
        if ($remoteData.network_in_bytes_sec -ne $null)   { $entry.network_in_bytes_sec = $remoteData.network_in_bytes_sec }
        if ($remoteData.network_out_bytes_sec -ne $null)  { $entry.network_out_bytes_sec = $remoteData.network_out_bytes_sec }
        if ($remoteData.disks)                            { $entry.disks = $remoteData.disks }
    } catch {
        # Invoke-Command failed — keep status online but no metrics
    }

    $machines += $entry
}

# Локальная машина (сервер): метрики снимаются после опроса станций.
if ($computers -contains $env:COMPUTERNAME) {
    $local = Collect-LocalMetrics
    $serverEntry = @{
        hostname              = $env:COMPUTERNAME
        ip                    = $local.ip
        mac                   = $local.mac
        os                    = $local.os
        domain                = $local.domain
        status                = "online"
        cpu_percent           = $local.cpu_percent
        ram_total_gb          = $local.ram_total_gb
        ram_used_gb           = $local.ram_used_gb
        ram_used_percent      = $local.ram_used_percent
        network_in_bytes_sec  = $local.network_in_bytes_sec
        network_out_bytes_sec = $local.network_out_bytes_sec
        disks                 = $local.disks
    }
    $machines += $serverEntry
}

$payload = @{
    timestamp = $timestamp
    machines  = $machines
} | ConvertTo-Json -Depth 5

$fileName = "metrics_" + (Get-Date -Format "yyyyMMdd_HHmmss") + ".json"
$payload | Out-File (Join-Path $LogsDir $fileName) -Encoding utf8

Write-Host "Collected metrics for $($machines.Count) machine(s) -> $fileName"

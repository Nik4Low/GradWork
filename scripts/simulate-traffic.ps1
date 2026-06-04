<#
.SYNOPSIS
  Имитирует опрос рабочих станций сервером: раз в 25 сек сервер отправляет запрос
  на станцию (WinRM), станция отвечает — трафик виден в мониторинге.
  Запускать на контроллере домена (сервере). Остановка: Ctrl+C.
#>

param(
    [int]$IntervalSeconds = 25
)

$ErrorActionPreference = "SilentlyContinue"
Import-Module ActiveDirectory -ErrorAction SilentlyContinue

$computers = @()
try {
    $adComputers = Get-ADComputer -Filter * | Select-Object -ExpandProperty Name
    foreach ($pc in $adComputers) {
        if ($pc -ne $env:COMPUTERNAME) { $computers += $pc }
    }
} catch {}

if ($computers.Count -eq 0) {
    Write-Host "No other domain computers found. Exiting."
    exit 0
}

Write-Host "Server polling workstations every $IntervalSeconds sec (Ctrl+C to stop)."
Write-Host "Targets: $($computers -join ', ')"

$scriptBlock = {
    Get-Date -Format "o"
    $env:COMPUTERNAME
    [System.Guid]::NewGuid().ToString("N").Substring(0, 8)
}

while ($true) {
    foreach ($pc in $computers) {
        try {
            $null = Invoke-Command -ComputerName $pc -ScriptBlock $scriptBlock -ErrorAction SilentlyContinue
        } catch {}
    }
    Start-Sleep -Seconds $IntervalSeconds
}

package com.example.Backend.services;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * PowerShell that collects CIM metrics locally on the target host (no WinRM hop).
 * Used by SSH transport to collect CIM metrics on the target host.
 */
public final class WindowsMetricsScriptBuilder {

    private WindowsMetricsScriptBuilder() {}

    /** Script block body: builds hashtable {@code $m} with metrics. */
    static String metricsCollectionBlock() {
        return """
                $m = @{}
                try {
                  $cpu = Get-CimInstance Win32_Processor | Measure-Object -Property LoadPercentage -Average
                  $m.cpu_percent = [math]::Round($cpu.Average, 1)
                } catch {}
                try {
                  $osInfo = Get-CimInstance Win32_OperatingSystem
                  $totalGb = [math]::Round($osInfo.TotalVisibleMemorySize / 1MB, 2)
                  $freeGb  = [math]::Round($osInfo.FreePhysicalMemory / 1MB, 2)
                  $usedGb  = [math]::Round($totalGb - $freeGb, 2)
                  $m.ram_total_gb = $totalGb
                  $m.ram_used_gb = $usedGb
                  $m.ram_used_percent = if ($totalGb -gt 0) { [math]::Round(($usedGb / $totalGb) * 100, 1) } else { 0 }
                  $m.os = $osInfo.Caption
                  $m.domain = (Get-CimInstance Win32_ComputerSystem).Domain
                } catch {}
                try {
                  $net = Get-CimInstance Win32_PerfFormattedData_Tcpip_NetworkInterface
                  $m.network_in_bytes_sec  = [long]($net | Measure-Object -Property BytesReceivedPersec -Sum).Sum
                  $m.network_out_bytes_sec = [long]($net | Measure-Object -Property BytesSentPersec -Sum).Sum
                } catch { $m.network_in_bytes_sec = 0; $m.network_out_bytes_sec = 0 }
                try {
                  $disks = Get-CimInstance Win32_LogicalDisk -Filter 'DriveType=3'
                  $m.disks = @($disks | ForEach-Object {
                    @{
                      drive = $_.DeviceID
                      total_gb = [math]::Round($_.Size / 1GB, 2)
                      free_gb = [math]::Round($_.FreeSpace / 1GB, 2)
                      used_pct = [math]::Round((1 - $_.FreeSpace / $_.Size) * 100, 1)
                    }
                  })
                } catch { $m.disks = @() }
                try {
                  $netConfigs = Get-CimInstance Win32_NetworkAdapterConfiguration |
                    Where-Object { $_.IPAddress -and $_.IPAddress.Count -gt 0 }
                  $best = $null
                  foreach ($nc in $netConfigs) {
                    $ipv4 = $nc.IPAddress | Where-Object { $_ -match '^\\d+\\.\\d+\\.\\d+\\.\\d+$' }
                    $internalIp = $ipv4 | Where-Object { $_ -match '^192\\.168\\.' }
                    if ($internalIp) { $best = $nc; break }
                    if (-not $best) { $best = $nc }
                  }
                  if ($best) {
                    $allIps = $best.IPAddress | Where-Object { $_ -match '^\\d+\\.\\d+\\.\\d+\\.\\d+$' }
                    $pref = $allIps | Where-Object { $_ -match '^192\\.168\\.' } | Select-Object -First 1
                    if (-not $pref) { $pref = $allIps | Select-Object -First 1 }
                    $m.ip = $pref -as [string]
                    $m.mac = $best.MACAddress
                  }
                } catch {}
                """;
    }

    /** Base64 for {@code powershell -EncodedCommand} — runs on the remote host via SSH. */
    public static String buildLocalEncodedScript(String displayHostname) {
        String label = PowerShellScriptUtils.psQuote(displayHostname);
        String script = """
                $ErrorActionPreference = 'Stop'
                $label = %s
                try {
                %s
                  $m | Add-Member -NotePropertyName hostname -NotePropertyValue $label -Force
                  $m | Add-Member -NotePropertyName status -NotePropertyValue 'online' -Force
                  $m | ConvertTo-Json -Depth 4 -Compress
                } catch {
                  @{ hostname = $label; status = 'offline'; error = $_.Exception.Message } | ConvertTo-Json -Compress
                }
                """.formatted(label, metricsCollectionBlock());

        return Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
    }

    public static String buildRemotePowerShellCommand(String displayHostname) {
        return "powershell.exe -NoProfile -NonInteractive -EncodedCommand "
                + buildLocalEncodedScript(displayHostname);
    }
}

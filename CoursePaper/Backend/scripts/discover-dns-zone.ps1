# Enumerate A-records in an AD DNS zone and emit JSON for DnsZoneDiscoveryService.
param(
    [string]$Zone = "lab.local",
    [string]$ComputerName = "lab-dc",
    [string]$SubnetCidr = "192.168.10.0/24"
)

$ErrorActionPreference = "Stop"

function Test-IpInCidr {
    param([string]$Ip, [string]$Cidr)
    if ([string]::IsNullOrWhiteSpace($Cidr)) { return $true }
    $parts = $Cidr.Split('/')
    if ($parts.Count -ne 2) { return $true }
    $network = [System.Net.IPAddress]::Parse($parts[0].Trim())
    $prefix = [int]$parts[1].Trim()
    $addr = [System.Net.IPAddress]::Parse($Ip.Trim())
    $netBytes = $network.GetAddressBytes()
    $addrBytes = $addr.GetAddressBytes()
    if ($netBytes.Length -ne $addrBytes.Length) { return $false }
    $fullBytes = [math]::Floor($prefix / 8)
    for ($i = 0; $i -lt $fullBytes; $i++) {
        if ($netBytes[$i] -ne $addrBytes[$i]) { return $false }
    }
    $remainder = $prefix % 8
    if ($remainder -eq 0) { return $true }
    $mask = [byte](0xFF -shl (8 - $remainder))
    return (($netBytes[$fullBytes] -band $mask) -eq ($addrBytes[$fullBytes] -band $mask))
}

function Get-ZoneARecordsLocal {
    param([string]$ZoneName)
    Import-Module DnsServer -ErrorAction Stop
    Get-DnsServerResourceRecord -ZoneName $ZoneName -RRType A -ErrorAction Stop
}

function Get-ZoneARecordsRemote {
    param([string]$ZoneName, [string]$Server)
    $block = {
        param($ZoneName)
        Import-Module DnsServer -ErrorAction Stop
        Get-DnsServerResourceRecord -ZoneName $ZoneName -RRType A -ErrorAction Stop
    }
    Invoke-Command -ComputerName $Server -ScriptBlock $block -ArgumentList $ZoneName -ErrorAction Stop
}

function Convert-RecordsToJson {
    param($Records, [string]$ZoneName, [string]$Cidr)
    $out = @()
    foreach ($r in $Records) {
        if ($null -eq $r.RecordData -or $null -eq $r.RecordData.IPv4Address) { continue }
        $name = $r.HostName
        if ([string]::IsNullOrWhiteSpace($name) -or $name -eq '@') { continue }
        $lower = $name.ToLower()
        if ($lower -match 'dnszones' -or $lower.StartsWith('_') -or $lower.StartsWith('gc-')) { continue }
        $ip = $r.RecordData.IPv4Address.ToString()
        if (-not (Test-IpInCidr -Ip $ip -Cidr $Cidr)) { continue }
        $fqdn = if ($name -match '\.') { $name } else { "$name.$ZoneName" }
        $out += [PSCustomObject]@{
            name = $name
            fqdn = $fqdn.ToLower()
            ip   = $ip
        }
    }
    if ($out.Count -eq 0) { return "[]" }
    return ($out | ConvertTo-Json -Compress)
}

function Get-FallbackResolveJson {
    param([string]$ZoneName, [string]$Cidr)
    $names = @('lab-dc', 'lab-dev', 'ws01')
    $out = @()
    foreach ($short in $names) {
        $fqdn = "$short.$ZoneName"
        try {
            $resolved = Resolve-DnsName -Name $fqdn -Type A -ErrorAction Stop | Where-Object { $_.Type -eq 'A' } | Select-Object -First 1
            if ($null -eq $resolved) { continue }
            $ip = $resolved.IPAddress.ToString()
            if (-not (Test-IpInCidr -Ip $ip -Cidr $Cidr)) { continue }
            $out += [PSCustomObject]@{ name = $short; fqdn = $fqdn.ToLower(); ip = $ip }
        } catch {
            continue
        }
    }
    if ($out.Count -eq 0) { return "[]" }
    return ($out | ConvertTo-Json -Compress)
}

try {
    $records = $null
    try {
        $records = Get-ZoneARecordsLocal -ZoneName $Zone
    } catch {
        try {
            $records = Get-ZoneARecordsRemote -ZoneName $Zone -Server $ComputerName
        } catch {
            Write-Output (Get-FallbackResolveJson -ZoneName $Zone -Cidr $SubnetCidr)
            exit 0
        }
    }
    Write-Output (Convert-RecordsToJson -Records $records -ZoneName $Zone -Cidr $SubnetCidr)
    exit 0
} catch {
    Write-Error $_.Exception.Message
    exit 1
}

# Copy nssm to LAB-DC if missing (run once from LAB-DEV before setup-lab-dc.ps1).
param(
    [string]$TargetHost = "lab-dc.lab.local",
    [string]$RemoteDir = "C:\Tools\nssm"
)

$ErrorActionPreference = "Stop"
$remoteExe = "\\$TargetHost\C$\Tools\nssm\nssm.exe"
if (Test-Path $remoteExe) {
    Write-Host "nssm already present on $TargetHost" -ForegroundColor Green
    exit 0
}

$nssmZip = Join-Path $env:TEMP "nssm-2.24.zip"
if (-not (Test-Path $nssmZip)) {
    Write-Host "Downloading nssm 2.24 ..."
    Invoke-WebRequest -Uri "https://nssm.cc/release/nssm-2.24.zip" -OutFile $nssmZip -UseBasicParsing
}
Expand-Archive -Path $nssmZip -DestinationPath (Join-Path $env:TEMP "nssm-2.24") -Force
$localNssm = Get-ChildItem (Join-Path $env:TEMP "nssm-2.24") -Recurse -Filter nssm.exe |
    Where-Object { $_.FullName -match 'win64' } | Select-Object -First 1
if (-not $localNssm) { throw "nssm.exe not found in zip" }

New-Item -Force -ItemType Directory -Path "\\$TargetHost\C$\Tools\nssm" | Out-Null
Copy-Item $localNssm.FullName $remoteExe -Force
Write-Host "Installed: $remoteExe" -ForegroundColor Green

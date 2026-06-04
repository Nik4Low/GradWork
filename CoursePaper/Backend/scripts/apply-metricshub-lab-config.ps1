# Writes C:\ProgramData\MetricsHub\config\metricshub.yaml from template + Machine env credentials.
$ErrorActionPreference = "Stop"

foreach ($name in @("WINRM_USER", "WINRM_PASSWORD")) {
    $machine = [Environment]::GetEnvironmentVariable($name, "Machine")
    if ($machine) { Set-Item -Path "Env:$name" -Value $machine }
}

$user = $env:WINRM_USER
$pass = $env:WINRM_PASSWORD
if ([string]::IsNullOrWhiteSpace($user) -or [string]::IsNullOrWhiteSpace($pass)) {
    Write-Error "Set Machine env WINRM_USER and WINRM_PASSWORD first (see application.properties.example)."
}

$configDir = "C:\ProgramData\MetricsHub\config"
New-Item -ItemType Directory -Force -Path $configDir | Out-Null

$template = Join-Path $PSScriptRoot "..\config\metricshub-lab.yaml.example"
if (-not (Test-Path $template)) {
    Write-Error "Template not found: $template"
}

$yaml = Get-Content $template -Raw
# Single-quoted YAML credentials — escape only apostrophe in values (DOMAIN\user needs no backslash doubling)
$userYaml = $user -replace "'", "''"
$passYaml = $pass -replace "'", "''"
$yaml = $yaml.Replace('${WINRM_USER}', $userYaml).Replace('${WINRM_PASSWORD}', $passYaml)

$outPath = Join-Path $configDir "metricshub.yaml"
Set-Content -Path $outPath -Value $yaml -Encoding UTF8
Write-Host "Wrote $outPath"

$log4jTemplate = Join-Path $PSScriptRoot "..\config\metricshub-log4j2.xml"
$log4jOut = Join-Path $configDir "metricshub-log4j2.xml"
if (Test-Path $log4jTemplate) {
    Copy-Item $log4jTemplate $log4jOut -Force
    Write-Host "Wrote $log4jOut"
}
New-Item -ItemType Directory -Force -Path (Join-Path $configDir "..\logs") | Out-Null

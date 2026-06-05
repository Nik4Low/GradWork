# Start MetricsHub agent (foreground). Run in a separate PowerShell window from run-dev.ps1.
$ErrorActionPreference = "Stop"

$dataRoot = "C:\ProgramData\MetricsHub"
$configDir = Join-Path $dataRoot "config"
$logsDir = Join-Path $dataRoot "logs"
$configFile = Join-Path $configDir "metricshub.yaml"
$installDir = "C:\Program Files\MetricsHub"
$java = Join-Path $installDir "runtime\bin\java.exe"
$agentJar = Join-Path $installDir "app\metricshub-agent.jar"
$classAgent = Join-Path $installDir "extensions\metricshub-classloader-agent.jar"
$log4jConfig = Join-Path $configDir "metricshub-log4j2.xml"
$log4jTemplate = Join-Path $PSScriptRoot "..\config\metricshub-log4j2.xml"

if (-not (Test-Path $java)) {
    Write-Error "MetricsHub not installed. Run .\scripts\install-metricshub-dev.ps1 first."
}
if (-not (Test-Path $configFile)) {
    Write-Host "Config missing; generating from template ..."
    & (Join-Path $PSScriptRoot "apply-metricshub-lab-config.ps1")
}
& (Join-Path $PSScriptRoot "install-mch-windows-ssh-connector.ps1")
if (-not (Test-Path $log4jConfig)) {
    Copy-Item $log4jTemplate $log4jConfig -Force
}

$backendPort = 8083
$backendUp = $null -ne (Get-NetTCPConnection -LocalPort $backendPort -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1)
if (-not $backendUp) {
    Write-Host ""
    Write-Host "WARNING: Spring Backend is NOT listening on port $backendPort." -ForegroundColor Red
    Write-Host "  MetricsHub will collect metrics but OTLP push will fail (ConnectException)." -ForegroundColor Yellow
    Write-Host "  Start backend first: .\run-dev.ps1   or   .\run-all-dev.ps1" -ForegroundColor Yellow
    Write-Host ""
    $answer = Read-Host "Continue without backend? [y/N]"
    if ($answer -notmatch '^[yY]') {
        Write-Host "Aborted. Start backend, then re-run this script."
        exit 1
    }
} else {
    Write-Host "Backend detected on port $backendPort (OTLP target OK)." -ForegroundColor Green
}

$agentPort = 31888
$conn = Get-NetTCPConnection -LocalPort $agentPort -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($conn) {
    $pidAgent = $conn.OwningProcess
    $proc = Get-Process -Id $pidAgent -ErrorAction SilentlyContinue
    $procName = if ($proc) { $proc.ProcessName } else { "PID $pidAgent" }
    Write-Host ""
    Write-Host "Port $agentPort is already in use by $procName (PID $pidAgent)." -ForegroundColor Yellow
    Write-Host "  MetricsHub may already be running -> https://localhost:$agentPort" -ForegroundColor Yellow
    Write-Host "  To restart: Stop-Process -Id $pidAgent -Force" -ForegroundColor Yellow
    Write-Host ""
    $answer = Read-Host "Stop $procName and start a new instance? [y/N]"
    if ($answer -match '^[yY]') {
        Stop-Process -Id $pidAgent -Force -ErrorAction Stop
        Start-Sleep -Seconds 2
    } else {
        Write-Host "Aborted. Existing process left running."
        exit 0
    }
}
Get-Process -Name "MetricsHubServiceManager" -ErrorAction SilentlyContinue | Stop-Process -Force

New-Item -ItemType Directory -Force -Path $logsDir | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $installDir "logs") | Out-Null

Write-Host "Starting MetricsHub agent ..."
Write-Host "  Config: $configFile"
Write-Host "  Logs:   $logsDir"
Write-Host '  (Uses fixed log4j2.xml - workaround for zip install Log4j ctx:outputDirectory bug)'

Set-Location $installDir

$javaArgs = @(
    "-javaagent:$classAgent",
    "-Dlog4j.configurationFile=$log4jConfig",
    "-Djpackage.app-version=3.9.04",
    "--add-exports", "java.xml/com.sun.org.apache.xerces.internal.parsers=ALL-UNNAMED",
    "--add-opens", "java.base/java.lang=ALL-UNNAMED",
    "--add-opens", "java.base/java.util=ALL-UNNAMED",
    "--add-opens", "java.base/sun.net.www.protocol.http=ALL-UNNAMED",
    "--add-opens", "java.base/sun.security.ssl=ALL-UNNAMED",
    "-jar", $agentJar
)

& $java @javaArgs

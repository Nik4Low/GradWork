# Stop MetricsHub agent listening on 31888 so run-metricshub-dev.ps1 can start with fresh config.
$ErrorActionPreference = "Stop"

& (Join-Path $PSScriptRoot "install-mch-windows-ssh-connector.ps1")

$agentPort = 31888
$conn = Get-NetTCPConnection -LocalPort $agentPort -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($conn) {
    $pidAgent = $conn.OwningProcess
    Write-Host "Stopping MetricsHub agent PID $pidAgent on port $agentPort ..."
    Stop-Process -Id $pidAgent -Force -ErrorAction Stop
    Start-Sleep -Seconds 2
}

Get-Process -Name "MetricsHubServiceManager" -ErrorAction SilentlyContinue | Stop-Process -Force

$runScript = Join-Path $PSScriptRoot "run-metricshub-dev.ps1"
if (-not (Test-Path $runScript)) {
    Write-Error "run-metricshub-dev.ps1 not found: $runScript"
}

$installDir = "C:\Program Files\MetricsHub"
$java = Join-Path $installDir "runtime\bin\java.exe"
$agentJar = Join-Path $installDir "app\metricshub-agent.jar"
$classAgent = Join-Path $installDir "extensions\metricshub-classloader-agent.jar"
$configDir = "C:\ProgramData\MetricsHub\config"
$log4jConfig = Join-Path $configDir "metricshub-log4j2.xml"

if (-not (Test-Path $java) -or -not (Test-Path $agentJar)) {
    Write-Host "MetricsHub not installed; config written, start agent manually."
    exit 0
}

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

Start-Process -FilePath $java -ArgumentList $javaArgs -WorkingDirectory $installDir -WindowStyle Minimized
Write-Host "MetricsHub agent restarted in background."

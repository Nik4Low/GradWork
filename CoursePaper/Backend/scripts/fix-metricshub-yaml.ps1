# One-off fix: write valid metricshub.yaml with correct indentation and Machine credentials.
$ErrorActionPreference = "Stop"

foreach ($name in @("WINRM_USER", "WINRM_PASSWORD")) {
    $machine = [Environment]::GetEnvironmentVariable($name, "Machine")
    if ($machine) { Set-Item -Path "Env:$name" -Value $machine }
}

$userYaml = ($env:WINRM_USER -replace "'", "''")
$passYaml = ($env:WINRM_PASSWORD -replace "'", "''")
if ([string]::IsNullOrWhiteSpace($userYaml) -or [string]::IsNullOrWhiteSpace($passYaml)) {
    Write-Error "Set Machine env WINRM_USER and WINRM_PASSWORD first."
}

$yaml = @"
loggerLevel: info
outputDirectory: C:\ProgramData\MetricsHub\logs
collectPeriod: 25s

otel:
  otel.exporter.otlp.metrics.endpoint: http://127.0.0.1:8083/internal/v1/metrics
  otel.exporter.otlp.metrics.protocol: http/protobuf
  otel.exporter.otlp.metrics.timeout: 30

resourceGroups:
  mchs-lab:
    attributes:
      site: kam-lab
    resources:
      lab-dc:
        attributes:
          host.name: LAB-DC
          host.type: win
        protocols:
          ssh:
            hostname: 192.168.10.1
            port: 22
            timeout: 25
            username: '$userYaml'
            password: '$passYaml'
        connectors: [ '+MchsWindowsSsh', '+DiskPart', '!Windows', '!#system' ]

      lab-dev:
        attributes:
          host.name: LAB-DEV
          host.type: win
        protocols:
          ssh:
            hostname: 192.168.10.20
            port: 22
            timeout: 25
            username: '$userYaml'
            password: '$passYaml'
        connectors: [ '+MchsWindowsSsh', '+DiskPart', '!Windows', '!#system' ]

      ws01:
        attributes:
          host.name: WS01
          host.type: win
        protocols:
          ssh:
            hostname: 192.168.10.10
            port: 22
            timeout: 25
            username: '$userYaml'
            password: '$passYaml'
        connectors: [ '+MchsWindowsSsh', '+DiskPart', '!Windows', '!#system' ]
"@

& (Join-Path $PSScriptRoot "install-mch-windows-ssh-connector.ps1")

$outPath = "C:\ProgramData\MetricsHub\config\metricshub.yaml"
Set-Content -Path $outPath -Value $yaml -Encoding UTF8
Write-Host "Wrote $outPath"

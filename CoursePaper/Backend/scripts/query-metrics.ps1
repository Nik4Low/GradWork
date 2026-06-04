# Last metric snapshots from prod PG on LAB-DC (runs psql remotely via WinRM)
$ErrorActionPreference = "Stop"

$pass = [Environment]::GetEnvironmentVariable("DB_PASSWORD", "Machine")
$user = [Environment]::GetEnvironmentVariable("DB_USER", "Machine")
if (-not $pass) { $pass = $env:DB_PASSWORD }
if (-not $user) { $user = if ($env:DB_USER) { $env:DB_USER } else { "app_user" } }
if (-not $pass) {
    Write-Error "DB_PASSWORD not set (Machine env-var)."
}

$sql = @"
SELECT hostname, timestamp, cpu_percent, status
FROM metric_snapshots
ORDER BY timestamp DESC
LIMIT 5;
"@

Invoke-Command -ComputerName lab-dc.lab.local -ScriptBlock {
    param($DbUser, $DbPass, $Query)
    $env:PGPASSWORD = $DbPass
    & "C:\Program Files\PostgreSQL\16\bin\psql.exe" -h 127.0.0.1 -U $DbUser -d mchs_monitoring -c $Query
} -ArgumentList $user, $pass, $sql

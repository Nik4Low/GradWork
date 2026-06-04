# Pre-deploy backup: PostgreSQL dump (LAB-DC) + project archive (LAB-DEV).
param(
    [string]$TargetHost = "lab-dc.lab.local",
    [string]$Database = "mchs_monitoring",
    [string]$BackupRoot = "",
    [switch]$SkipProjectArchive,
    [switch]$SkipDatabaseDump
)

$ErrorActionPreference = "Stop"

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..\..\..")).Path
if ([string]::IsNullOrWhiteSpace($BackupRoot)) {
    $BackupRoot = Join-Path $repoRoot "backups"
}

$stamp = Get-Date -Format "yyyy-MM-dd_HHmmss"
$dest = Join-Path $BackupRoot "pre-deploy_$stamp"
New-Item -ItemType Directory -Force -Path $dest | Out-Null

$manifest = [ordered]@{
    createdAt = (Get-Date).ToString("o")
    targetHost = $TargetHost
    database = $Database
    backupDir = $dest
    items = @()
}

Write-Host "Backup destination: $dest" -ForegroundColor Cyan

# --- PostgreSQL (via WinRM on LAB-DC) ---
if (-not $SkipDatabaseDump) {
    $dbUser = [Environment]::GetEnvironmentVariable("DB_USER", "Machine")
    $dbPass = [Environment]::GetEnvironmentVariable("DB_PASSWORD", "Machine")
    if (-not $dbUser) { $dbUser = "app_user" }
    if (-not $dbPass) {
        Write-Error "DB_PASSWORD Machine env-var is required for pg_dump."
    }

    $remoteDir = "C:\backups\mchs-predeploy"
    $remoteFile = "$remoteDir\${Database}_${stamp}.dump"

    Write-Host "Dumping PostgreSQL on $TargetHost ..." -ForegroundColor Cyan
    $flywayVersion = Invoke-Command -ComputerName $TargetHost -ScriptBlock {
        param($DbUser, $DbPass, $DbName, $RemoteDir, $RemoteFile, $PgBin)
        $ErrorActionPreference = "Stop"
        New-Item -ItemType Directory -Force -Path $RemoteDir | Out-Null
        $env:PGPASSWORD = $DbPass
        & "$PgBin\pg_dump.exe" -h 127.0.0.1 -U $DbUser -d $DbName -Fc -f $RemoteFile
        if ($LASTEXITCODE -ne 0) { throw "pg_dump failed with exit code $LASTEXITCODE" }
        $ver = & "$PgBin\psql.exe" -h 127.0.0.1 -U $DbUser -d $DbName -t -A -c `
            "SELECT COALESCE(MAX(version),'none') FROM flyway_schema_history;"
        return @{ remoteFile = $RemoteFile; flywayVersion = $ver.Trim() }
    } -ArgumentList $dbUser, $dbPass, $Database, $remoteDir, $remoteFile, "C:\Program Files\PostgreSQL\16\bin"

    $localDump = Join-Path $dest "${Database}_${stamp}.dump"
    Copy-Item "\\$TargetHost\C$\backups\mchs-predeploy\${Database}_${stamp}.dump" $localDump -Force
    $manifest.flywayVersion = $flywayVersion.flywayVersion
    $manifest.items += @{
        type = "postgresql-dump"
        path = $localDump
        sizeBytes = (Get-Item $localDump).Length
    }
    Write-Host "DB dump: $localDump ($('{0:N1}' -f ((Get-Item $localDump).Length / 1MB)) MB, Flyway $($flywayVersion.flywayVersion))" -ForegroundColor Green
}

# --- Project archive ---
if (-not $SkipProjectArchive) {
    Write-Host "Archiving project sources ..." -ForegroundColor Cyan
    $staging = Join-Path $env:TEMP "mchs-backup-$stamp"
    if (Test-Path $staging) { Remove-Item $staging -Recurse -Force }
    New-Item -ItemType Directory -Force -Path $staging | Out-Null

    $sources = @(
        (Join-Path $repoRoot "testGradWork"),
        (Join-Path $repoRoot "scripts"),
        (Join-Path $repoRoot ".gitignore")
    )
    foreach ($src in $sources) {
        if (-not (Test-Path $src)) { continue }
        $leaf = Split-Path $src -Leaf
        $destLeaf = Join-Path $staging $leaf
        if (Test-Path $src -PathType Leaf) {
            Copy-Item $src $destLeaf -Force
            continue
        }
        robocopy $src $destLeaf /E /XD target .idea node_modules logs /XF *.class /NFL /NDL /NJH /NJS /nc /ns /np | Out-Null
        if ($LASTEXITCODE -ge 8) { throw "robocopy failed for $src (exit $LASTEXITCODE)" }
    }

    $zipPath = Join-Path $dest "project_$stamp.zip"
    if (Test-Path $zipPath) { Remove-Item $zipPath -Force }
    Compress-Archive -Path (Join-Path $staging "*") -DestinationPath $zipPath -CompressionLevel Optimal
    Remove-Item $staging -Recurse -Force -ErrorAction SilentlyContinue

    $manifest.items += @{
        type = "project-zip"
        path = $zipPath
        sizeBytes = (Get-Item $zipPath).Length
    }
    Write-Host "Project archive: $zipPath ($('{0:N1}' -f ((Get-Item $zipPath).Length / 1MB)) MB)" -ForegroundColor Green
}

# --- Optional API snapshot if backend responds ---
$apiBase = "http://${TargetHost}:8083"
try {
    $health = Invoke-RestMethod -Uri "$apiBase/actuator/health" -TimeoutSec 5
    $loginBody = @{ username = "admin"; password = "admin123" } | ConvertTo-Json
    $login = Invoke-RestMethod -Method Post -Uri "$apiBase/api/auth/login" -ContentType "application/json" -Body $loginBody -TimeoutSec 10
    $headers = @{ Authorization = "Bearer $($login.token)" }
    $snapshot = @{
        health = $health.status
        treeRoots = @(Invoke-RestMethod -Uri "$apiBase/api/topology/tree" -Headers $headers -TimeoutSec 15 | ForEach-Object { $_.id })
        stations = @(Invoke-RestMethod -Uri "$apiBase/api/monitor/stations" -Headers $headers -TimeoutSec 15 | ForEach-Object { $_.id })
    }
    $snapPath = Join-Path $dest "api-snapshot.json"
    $snapshot | ConvertTo-Json -Depth 6 | Set-Content $snapPath -Encoding UTF8
    $manifest.items += @{ type = "api-snapshot"; path = $snapPath }
    Write-Host "API snapshot saved (backend was up)." -ForegroundColor Green
} catch {
    Write-Host "API snapshot skipped (backend not reachable on :8083)." -ForegroundColor Yellow
}

$manifestPath = Join-Path $dest "manifest.json"
($manifest | ConvertTo-Json -Depth 6) | Set-Content $manifestPath -Encoding UTF8
Write-Host ""
Write-Host "Backup complete: $dest" -ForegroundColor Green
Write-Host "Manifest: $manifestPath" -ForegroundColor Green
exit 0

# Статический сервер через Vite (Vue SFC, Options API)
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot\..

if (-not (Test-Path "node_modules")) {
  Write-Host "Installing npm dependencies..." -ForegroundColor Cyan
  npm install
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

Write-Host ""
Write-Host "Frontend (Vite): http://localhost:8080" -ForegroundColor Green
Write-Host "Backend API proxied to http://localhost:8083" -ForegroundColor Cyan
Write-Host ""
Write-Host "Login: admin / admin123" -ForegroundColor Yellow
Write-Host "Press Ctrl+C to stop." -ForegroundColor DarkGray
Write-Host ""

npm run dev

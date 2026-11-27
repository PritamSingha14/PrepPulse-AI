# PrepPulse AI - Start React Frontend
$ErrorActionPreference = "Stop"

Set-Location -Path "$PSScriptRoot\frontend"
Write-Host "[PrepPulse] Launching React Vite Frontend on http://localhost:3000..." -ForegroundColor Green
npm.cmd run dev

# PrepPulse AI - Start Spring Boot Backend (Local Development)
$ErrorActionPreference = "Stop"

$jbrPath = "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.2.6.3\jbr"
if (Test-Path $jbrPath) {
    $env:JAVA_HOME = $jbrPath
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
    Write-Host "[PrepPulse] Using JDK 21 at: $jbrPath" -ForegroundColor Cyan
}

# Load local development secrets from backend\.env if present (never committed to Git)
$envFile = "$PSScriptRoot\backend\.env"
if (Test-Path $envFile) {
    Write-Host "[PrepPulse] Loading environment variables from backend\.env" -ForegroundColor Cyan
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $parts = $line -split "=", 2
            $key = $parts[0].Trim()
            $val = $parts[1].Trim()
            [Environment]::SetEnvironmentVariable($key, $val, "Process")
        }
    }
}

$mvnCmd = "C:\Users\14pri\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd"
Set-Location -Path "$PSScriptRoot\backend"
Write-Host "[PrepPulse] Launching Spring Boot Backend on http://localhost:8080..." -ForegroundColor Green
& $mvnCmd spring-boot:run

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host " ARCHIVALIA - Starting Book Service Instance #2 (Port 8084)" -ForegroundColor Cyan
Write-Host " For demonstrating Spring Cloud Gateway Load Balancing (lb://)" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan

$base = Split-Path -Parent $MyInvocation.MyCommand.Path
cd "$base\book-service"
Write-Host "Launching second instance on port 8084..." -ForegroundColor Yellow
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8084"


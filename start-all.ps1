Write-Host "============================================" -ForegroundColor Cyan
Write-Host " ARCHIVALIA - Starting All Microservices" -ForegroundColor Cyan
Write-Host "============================================" -ForegroundColor Cyan

$base = Split-Path -Parent $MyInvocation.MyCommand.Path

# 1. Kill any existing instances on these ports
Write-Host "Clearing ports 8761, 8080, 8081, 8082, 8083, 8084, 5500..." -ForegroundColor Gray
@(8761, 8080, 8081, 8082, 8083, 8084, 5500) | ForEach-Object {
    $conn = Get-NetTCPConnection -LocalPort $_ -ErrorAction SilentlyContinue
    if ($conn) {
        Stop-Process -Id $conn.OwningProcess -Force -ErrorAction SilentlyContinue
    }
}
Start-Sleep -Seconds 1

Write-Host "[1/7] Starting Eureka Server (port 8761)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='[EUREKA-SERVER :8761]'; cd '$base\eureka-server'; if (Test-Path 'target\eureka-server-1.0.0.jar') { java -jar target\eureka-server-1.0.0.jar } else { mvn spring-boot:run }" -WindowStyle Normal

Write-Host "Waiting 15 seconds for Eureka to initialize..." -ForegroundColor Gray
Start-Sleep -Seconds 15

Write-Host "[2/7] Starting API Gateway (port 8080)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='[API-GATEWAY :8080]'; cd '$base\api-gateway'; if (Test-Path 'target\api-gateway-1.0.0.jar') { java -jar target\api-gateway-1.0.0.jar } else { mvn spring-boot:run }" -WindowStyle Normal
Start-Sleep -Seconds 8

Write-Host "[3/7] Starting Book Service Instance #1 (port 8081)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='[BOOK-SERVICE #1 :8081]'; cd '$base\book-service'; if (Test-Path 'target\book-service-1.0.0.jar') { java -jar target\book-service-1.0.0.jar } else { mvn spring-boot:run }" -WindowStyle Normal
Start-Sleep -Seconds 6

Write-Host "[4/7] Starting Book Service Instance #2 for Load Balancing (port 8084)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='[BOOK-SERVICE #2 :8084 (LB)]'; cd '$base\book-service'; if (Test-Path 'target\book-service-1.0.0.jar') { java -jar target\book-service-1.0.0.jar --server.port=8084 } else { mvn spring-boot:run -Dspring-boot.run.jvmArguments='-Dserver.port=8084' }" -WindowStyle Normal
Start-Sleep -Seconds 6

Write-Host "[5/7] Starting Borrow Service (port 8082)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='[BORROW-SERVICE :8082]'; cd '$base\borrow-service'; if (Test-Path 'target\borrow-service-1.0.0.jar') { java -jar target\borrow-service-1.0.0.jar } else { mvn spring-boot:run }" -WindowStyle Normal
Start-Sleep -Seconds 6

Write-Host "[6/7] Starting Fine Service (port 8083)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='[FINE-SERVICE :8083]'; cd '$base\fine-service'; if (Test-Path 'target\fine-service-1.0.0.jar') { java -jar target\fine-service-1.0.0.jar } else { mvn spring-boot:run }" -WindowStyle Normal
Start-Sleep -Seconds 5

Write-Host "[7/7] Starting Frontend Web Portal (port 5500)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='[FRONTEND-PORTAL :5500]'; cd '$base\frontend'; npx -y serve . --listen 5500 --no-clipboard" -WindowStyle Normal

Write-Host ""
Write-Host "============================================" -ForegroundColor Green
Write-Host " ALL SERVICES STARTED WITH LOAD BALANCING!" -ForegroundColor Green
Write-Host " Web Portal:       http://localhost:5500" -ForegroundColor Green
Write-Host " Eureka Dashboard: http://localhost:8761" -ForegroundColor Green
Write-Host " API Gateway:      http://localhost:8080" -ForegroundColor Green
Write-Host " Book Instance 1:  http://localhost:8081" -ForegroundColor Green
Write-Host " Book Instance 2:  http://localhost:8084 (Load Balanced)" -ForegroundColor Green
Write-Host " Borrow Service:   http://localhost:8082" -ForegroundColor Green
Write-Host " Fine Service:     http://localhost:8083" -ForegroundColor Green
Write-Host "============================================" -ForegroundColor Green
Write-Host "Wait ~15 seconds, then run '.\verify-all.ps1' to test everything!" -ForegroundColor Cyan

# ==============================================================================
# ARCHIVALIA — Start All Services in VS Code
# Uses pre-packaged JARs for ultra-fast startup (~10 seconds total)
# ==============================================================================

Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host " ARCHIVALIA — Starting Inside VS Code" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

$base = Split-Path -Parent $MyInvocation.MyCommand.Path

# 1. Kill any lingering processes on our ports
Write-Host "Clearing ports 8761, 8080, 8081, 8082, 8083, 8084, 5500..." -ForegroundColor Gray
@(8761, 8080, 8081, 8082, 8083, 8084, 5500) | ForEach-Object {
    $p = $_
    $conn = Get-NetTCPConnection -LocalPort $p -ErrorAction SilentlyContinue
    if ($conn) {
        Stop-Process -Id $conn.OwningProcess -Force -ErrorAction SilentlyContinue
    }
}

Start-Sleep -Seconds 1

# 2. Start Eureka Server (Port 8761)
Write-Host "-> [1/7] Starting Eureka Discovery Server (Port 8761)..." -ForegroundColor Yellow
$j1 = Start-Job -Name "Eureka" -ScriptBlock { 
    param($b)
    if (Test-Path "$b\eureka-server\target\eureka-server-1.0.0.jar") {
        java -jar "$b\eureka-server\target\eureka-server-1.0.0.jar"
    } else {
        Set-Location "$b\eureka-server"; mvn spring-boot:run
    }
} -ArgumentList $base

Write-Host "   Waiting 12 seconds for Eureka registry initialization..." -ForegroundColor Gray
Start-Sleep -Seconds 12

# 3. Start API Gateway (Port 8080)
Write-Host "-> [2/7] Starting Spring Cloud API Gateway (Port 8080)..." -ForegroundColor Yellow
$j2 = Start-Job -Name "Gateway" -ScriptBlock { 
    param($b)
    if (Test-Path "$b\api-gateway\target\api-gateway-1.0.0.jar") {
        java -jar "$b\api-gateway\target\api-gateway-1.0.0.jar"
    } else {
        Set-Location "$b\api-gateway"; mvn spring-boot:run
    }
} -ArgumentList $base
Start-Sleep -Seconds 5

# 4. Start Book Service Instance 1 (Port 8081)
Write-Host "-> [3a/7] Starting Book Service Instance #1 (Port 8081)..." -ForegroundColor Yellow
$j3a = Start-Job -Name "Book1" -ScriptBlock { 
    param($b)
    if (Test-Path "$b\book-service\target\book-service-1.0.0.jar") {
        java -jar "$b\book-service\target\book-service-1.0.0.jar"
    } else {
        Set-Location "$b\book-service"; mvn spring-boot:run
    }
} -ArgumentList $base
Start-Sleep -Seconds 5

# 5. Start Book Service Instance 2 (Port 8084) - For Load Balancing
Write-Host "-> [3b/7] Starting Book Service Instance #2 Load-Balanced (Port 8084)..." -ForegroundColor Yellow
$j3b = Start-Job -Name "Book2" -ScriptBlock { 
    param($b)
    if (Test-Path "$b\book-service\target\book-service-1.0.0.jar") {
        java -jar "$b\book-service\target\book-service-1.0.0.jar" --server.port=8084
    } else {
        Set-Location "$b\book-service"; mvn spring-boot:run -Dspring-boot.run.jvmArguments='-Dserver.port=8084'
    }
} -ArgumentList $base
Start-Sleep -Seconds 5

# 6. Start Borrow Service (Port 8082)
Write-Host "-> [4/7] Starting Borrow Service (Port 8082)..." -ForegroundColor Yellow
$j4 = Start-Job -Name "Borrow" -ScriptBlock { 
    param($b)
    if (Test-Path "$b\borrow-service\target\borrow-service-1.0.0.jar") {
        java -jar "$b\borrow-service\target\borrow-service-1.0.0.jar"
    } else {
        Set-Location "$b\borrow-service"; mvn spring-boot:run
    }
} -ArgumentList $base
Start-Sleep -Seconds 5

# 7. Start Fine Service (Port 8083)
Write-Host "-> [5/7] Starting Fine Service (Port 8083)..." -ForegroundColor Yellow
$j5 = Start-Job -Name "Fine" -ScriptBlock { 
    param($b)
    if (Test-Path "$b\fine-service\target\fine-service-1.0.0.jar") {
        java -jar "$b\fine-service\target\fine-service-1.0.0.jar"
    } else {
        Set-Location "$b\fine-service"; mvn spring-boot:run
    }
} -ArgumentList $base
Start-Sleep -Seconds 4

# 8. Start Frontend Portal (Port 5500)
Write-Host "-> [6/7] Starting Frontend Web Portal (Port 5500)..." -ForegroundColor Yellow
$j6 = Start-Job -Name "Frontend" -ScriptBlock { 
    param($b)
    npx -y serve "$b\frontend" --listen 5500 --no-clipboard
} -ArgumentList $base
Start-Sleep -Seconds 3

Write-Host ""
Write-Host "================================================" -ForegroundColor Green
Write-Host " ALL SERVICES ARE RUNNING IN VS CODE!" -ForegroundColor Green
Write-Host " Web Portal:       http://localhost:5500" -ForegroundColor Green
Write-Host " Eureka Dashboard: http://localhost:8761" -ForegroundColor Green
Write-Host " API Gateway:      http://localhost:8080" -ForegroundColor Green
Write-Host " Book Instance 1:  http://localhost:8081" -ForegroundColor Green
Write-Host " Book Instance 2:  http://localhost:8084" -ForegroundColor Green
Write-Host " Borrow Service:   http://localhost:8082" -ForegroundColor Green
Write-Host " Fine Service:     http://localhost:8083" -ForegroundColor Green
Write-Host "================================================" -ForegroundColor Green
Write-Host "Tip: Run '.\verify-all.ps1' to run all 10 live checks!" -ForegroundColor Cyan
Write-Host "Tip: Run 'Get-Job' to check job status anytime." -ForegroundColor Gray
Write-Host "Tip: Run 'Stop-Job *' if you want to stop all." -ForegroundColor Gray
Write-Host ""

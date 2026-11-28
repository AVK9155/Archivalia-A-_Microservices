Write-Host "Stopping all Archivalia services..." -ForegroundColor Yellow

$ports = @(8761, 8080, 8081, 8082, 8083, 8084, 5500)
foreach ($port in $ports) {
    $conns = Get-NetTCPConnection -LocalPort $port -ErrorAction SilentlyContinue
    if ($conns) {
        foreach ($conn in $conns) {
            Stop-Process -Id $conn.OwningProcess -Force -ErrorAction SilentlyContinue
            Write-Host "Killed process on port $port (PID $($conn.OwningProcess))" -ForegroundColor Gray
        }
    }
}

Write-Host "All services stopped successfully!" -ForegroundColor Green


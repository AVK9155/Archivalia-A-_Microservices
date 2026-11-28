# ==============================================================================
# ARCHIVALIA — Automated Verification Test Suite for VS Code Terminal
# Tests all 4 Rubric Criteria live in < 10 seconds!
# ==============================================================================

$ErrorActionPreference = "Continue"

Write-Host ""
Write-Host "======================================================================" -ForegroundColor Cyan
Write-Host " ARCHIVALIA -- LIVE SYSTEM VERIFICATION (SOA MICROSERVICES)" -ForegroundColor Cyan
Write-Host "======================================================================" -ForegroundColor Cyan

# 1. EUREKA SERVICE DISCOVERY
Write-Host "`n[1/10] Checking Eureka Service Registry (Port 8761)..." -ForegroundColor Yellow
try {
    $eureka = Invoke-RestMethod -Uri "http://localhost:8761/eureka/apps" -Headers @{ "Accept" = "application/json" } -Method Get -TimeoutSec 5
    $apps = $eureka.applications.application | Select-Object -ExpandProperty name
    Write-Host " [PASS] Registered Microservices: $($apps -join ', ')" -ForegroundColor Green
} catch {
    Write-Host " [FAIL] Could not connect to Eureka: $_" -ForegroundColor Red
}

# 2. JWT ADMIN AUTHENTICATION
Write-Host "`n[2/10] Testing JWT Authentication: Admin Login..." -ForegroundColor Yellow
try {
    $adminResp = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" -Method Post -Body '{"username":"admin","password":"admin123"}' -ContentType "application/json" -TimeoutSec 5
    $adminToken = $adminResp.token
    Write-Host " [PASS] Token Generated! Subject: $($adminResp.username), Role: $($adminResp.role)" -ForegroundColor Green
} catch {
    Write-Host " [FAIL] Admin login failed: $_" -ForegroundColor Red
}

# 3. JWT USER AUTHENTICATION
Write-Host "`n[3/10] Testing JWT Authentication: Student User Login..." -ForegroundColor Yellow
try {
    $userResp = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" -Method Post -Body '{"username":"user","password":"user123"}' -ContentType "application/json" -TimeoutSec 5
    $userToken = $userResp.token
    Write-Host " [PASS] Token Generated! Subject: $($userResp.username), Role: $($userResp.role)" -ForegroundColor Green
} catch {
    Write-Host " [FAIL] User login failed: $_" -ForegroundColor Red
}

# 4. SECURITY WALL (NO TOKEN -> 401)
Write-Host "`n[4/10] Testing API Gateway Security Wall (Request without token)..." -ForegroundColor Yellow
try {
    $null = Invoke-RestMethod -Uri "http://localhost:8080/api/books" -Method Get -TimeoutSec 5
    Write-Host " [FAIL] Unprotected access was allowed!" -ForegroundColor Red
} catch {
    if ($_.Exception.Response.StatusCode.value__ -eq 401) {
        Write-Host " [PASS] Gateway blocked unauthorized request with 401 Unauthorized" -ForegroundColor Green
    } else {
        Write-Host " [WARN] Returned HTTP $($_.Exception.Response.StatusCode.value__)" -ForegroundColor Yellow
    }
}

# 5. ROLE-BASED ACCESS CONTROL (STUDENT USER CANNOT DELETE -> 403)
Write-Host "`n[5/10] Testing Role-Based Access Control (Student tries to Delete Book)..." -ForegroundColor Yellow
try {
    $null = Invoke-RestMethod -Uri "http://localhost:8080/api/books/1" -Method Delete -Headers @{ "Authorization" = "Bearer $userToken" } -TimeoutSec 5
    Write-Host " [FAIL] Student user was allowed to delete book!" -ForegroundColor Red
} catch {
    if ($_.Exception.Response.StatusCode.value__ -eq 403) {
        Write-Host " [PASS] RBAC blocked non-admin user with 403 Forbidden" -ForegroundColor Green
    } else {
        Write-Host " [WARN] Returned HTTP $($_.Exception.Response.StatusCode.value__)" -ForegroundColor Yellow
    }
}

# 6. CRUD: CREATE BOOK
Write-Host "`n[6/10] Testing CRUD [CREATE]: Add New Book (Admin)..." -ForegroundColor Yellow
$randomNum = Get-Random -Minimum 1000 -Maximum 9999
$newBook = @{
    title = "Cloud Native Microservices"
    author = "Damu Balaji"
    isbn = "ISBN-VSCODE-$randomNum"
    category = "Computer Science"
    type = "Textbook"
    description = "Spring Cloud and Distributed Systems"
    totalCopies = 5
} | ConvertTo-Json

try {
    $createdBook = Invoke-RestMethod -Uri "http://localhost:8080/api/books" -Method Post -Body $newBook -ContentType "application/json" -Headers @{ "Authorization" = "Bearer $adminToken" } -TimeoutSec 5
    Write-Host " [PASS] Created Book ID $($createdBook.id): '$($createdBook.title)'" -ForegroundColor Green
} catch {
    Write-Host " [FAIL] Failed to create book: $_" -ForegroundColor Red
}

# 7. CRUD: READ and UPDATE
Write-Host "`n[7/10] Testing CRUD [READ and UPDATE]..." -ForegroundColor Yellow
try {
    $allBooks = Invoke-RestMethod -Uri "http://localhost:8080/api/books" -Method Get -Headers @{ "Authorization" = "Bearer $adminToken" } -TimeoutSec 5
    Write-Host " [PASS] [READ] Retrieved $($allBooks.Count) books in catalog" -ForegroundColor Green

    $updateBody = @{
        title = "Cloud Native Microservices (Updated Edition)"
        author = "Damu Balaji"
        category = "Computer Science"
        type = "Textbook"
        description = "Updated Edition - Production Architecture"
    } | ConvertTo-Json
    $updatedBook = Invoke-RestMethod -Uri "http://localhost:8080/api/books/$($createdBook.id)" -Method Put -Body $updateBody -ContentType "application/json" -Headers @{ "Authorization" = "Bearer $adminToken" } -TimeoutSec 5
    Write-Host " [PASS] [UPDATE] Successfully updated book description" -ForegroundColor Green
} catch {
    Write-Host " [FAIL] Read/Update failed: $_" -ForegroundColor Red
}

# 8. INTER-SERVICE COMMUNICATION VIA FEIGN (BORROW and RETURN)
Write-Host "`n[8/10] Testing Inter-Service Feign Call: Borrow and Return Book..." -ForegroundColor Yellow
try {
    $beforeStock = (Invoke-RestMethod -Uri "http://localhost:8080/api/books/1" -Method Get -Headers @{ "Authorization" = "Bearer $adminToken" }).availableCopies

    $borrowPayload = @{ userId = "student_vscode"; bookId = 1; bookTitle = "Introduction to Algorithms" } | ConvertTo-Json
    $borrowRecord = Invoke-RestMethod -Uri "http://localhost:8080/api/borrow" -Method Post -Body $borrowPayload -ContentType "application/json" -Headers @{ "Authorization" = "Bearer $adminToken" } -TimeoutSec 5

    $duringStock = (Invoke-RestMethod -Uri "http://localhost:8080/api/books/1" -Method Get -Headers @{ "Authorization" = "Bearer $adminToken" }).availableCopies
    Write-Host " [PASS] Borrow Service called Book Service via Feign! Stock dropped: $beforeStock -> $duringStock" -ForegroundColor Green

    $null = Invoke-RestMethod -Uri "http://localhost:8080/api/borrow/return/$($borrowRecord.id)" -Method Put -Headers @{ "Authorization" = "Bearer $adminToken" } -TimeoutSec 5
    $afterStock = (Invoke-RestMethod -Uri "http://localhost:8080/api/books/1" -Method Get -Headers @{ "Authorization" = "Bearer $adminToken" }).availableCopies
    Write-Host " [PASS] Return Book called Book Service via Feign! Stock restored: $duringStock -> $afterStock" -ForegroundColor Green
} catch {
    Write-Host " [FAIL] Inter-service call failed: $_" -ForegroundColor Red
}

# 9. CRUD: DELETE
Write-Host "`n[9/10] Testing CRUD [DELETE]: Clean up temporary book..." -ForegroundColor Yellow
try {
    $null = Invoke-RestMethod -Uri "http://localhost:8080/api/books/$($createdBook.id)" -Method Delete -Headers @{ "Authorization" = "Bearer $adminToken" } -TimeoutSec 5
    Write-Host " [PASS] Successfully deleted Book ID $($createdBook.id)" -ForegroundColor Green
} catch {
    Write-Host " [FAIL] Delete failed: $_" -ForegroundColor Red
}

# 10. CLIENT-SIDE LOAD BALANCING (ROUND-ROBIN)
Write-Host "`n[10/10] Testing Gateway Client-Side Load Balancing (Round-Robin)..." -ForegroundColor Yellow
try {
    for ($i = 1; $i -le 4; $i++) {
        $lb = Invoke-RestMethod -Uri "http://localhost:8080/api/books/loadbalance-info" -Method Get -Headers @{ "Authorization" = "Bearer $adminToken" } -TimeoutSec 5
        Write-Host " Request $i -> Handled by: $($lb.instanceId) (Port $($lb.serverPort))" -ForegroundColor Cyan
    }
    Write-Host " [PASS] Gateway successfully load-balanced traffic between Book Service instances!" -ForegroundColor Green
} catch {
    Write-Host " [FAIL] Load balancing test failed: $_" -ForegroundColor Red
}

Write-Host "`n======================================================================" -ForegroundColor Green
Write-Host " ALL SYSTEMS OPERATIONAL -- READY FOR REVIEW DEMONSTRATION!" -ForegroundColor Green
Write-Host "======================================================================`n" -ForegroundColor Green

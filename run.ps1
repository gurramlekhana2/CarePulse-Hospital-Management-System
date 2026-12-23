Write-Host "======================================================================" -ForegroundColor Cyan
Write-Host "   CAREPULSE HOSPITAL MANAGEMENT SYSTEM (PURE JAVA EDITION)" -ForegroundColor Cyan
Write-Host "======================================================================" -ForegroundColor Cyan
Write-Host ""

$javaCmd = Get-Command java -ErrorAction SilentlyContinue
if (-not $javaCmd) {
    Write-Host "[ERROR] Java was not found in your PATH." -ForegroundColor Red
    Write-Host "Please restart your PowerShell window or check Java 17 installation." -ForegroundColor Yellow
    exit 1
}

Write-Host "[1/2] Compiling Hospital Management System..." -ForegroundColor Green
javac HospitalApp.java
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] Compilation failed." -ForegroundColor Red
    exit 1
}

Write-Host "[2/2] Starting Hospital Server on http://localhost:8080 ..." -ForegroundColor Green
Write-Host ""
Write-Host "======================================================================" -ForegroundColor Yellow
Write-Host "   Portal is LIVE at: http://localhost:8080" -ForegroundColor Yellow
Write-Host ""
Write-Host "   DEMO ACCOUNTS:" -ForegroundColor White
Write-Host "   - Admin Portal:   Username: admin     / Password: admin123" -ForegroundColor White
Write-Host "   - Patient Portal: Username: john_doe  / Password: patient123" -ForegroundColor White
Write-Host ""
Write-Host "   Press Ctrl+C in this terminal to stop the server." -ForegroundColor Gray
Write-Host "======================================================================" -ForegroundColor Yellow
Write-Host ""

Start-Process "http://localhost:8080"
java HospitalApp

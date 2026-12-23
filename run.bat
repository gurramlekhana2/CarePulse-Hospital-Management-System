@echo off
title CarePulse Hospital Management System
cls
echo ======================================================================
echo    CAREPULSE HOSPITAL MANAGEMENT SYSTEM (PURE JAVA EDITION)
echo ======================================================================
echo.

where java >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Java was not found in your current terminal session.
    echo Please make sure Java 17 is installed or restart your command prompt.
    echo.
    pause
    exit /b 1
)

echo [1/2] Compiling Hospital Management System...
javac HospitalApp.java
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Compilation failed.
    pause
    exit /b 1
)

echo [2/2] Starting Hospital Server on http://localhost:8080 ...
echo.
echo ======================================================================
echo   Portal is LIVE at: http://localhost:8080
echo.
echo   DEMO LOGIN ACCOUNTS:
echo   - Admin Portal:   Username: admin     / Password: admin123
echo   - Patient Portal: Username: john_doe  / Password: patient123
echo.
echo   Press Ctrl+C in this window anytime to stop the server.
echo ======================================================================
echo.

start http://localhost:8080

java HospitalApp
pause

@echo off
chcp 65001 >nul
title He thong Quan ly Ho so So hoa TDS (Java Spring Boot)
cd /d "%~dp0"

if not exist "target\digitization-system-1.0.0.jar" (
    echo [LOI] Khong tim thay file target\digitization-system-1.0.0.jar
    pause
    exit /b 1
)

netstat -ano | findstr ":3000 " | findstr "LISTENING" >nul
if %errorlevel%==0 (
    echo [THONG BAO] Server TDS dang chay san tai http://localhost:3000/login
    start "" "http://localhost:3000/login"
    exit /b 0
)

echo ========================================================
echo   Dang khoi dong He thong Quan ly Ho so So hoa TDS...
echo   URL: http://localhost:3000/login
echo   (Nhan Ctrl + C trong cua so nay de dung server)
echo ========================================================

start "" cmd /c "timeout /t 4 /nobreak >nul && start http://localhost:3000/login"
java -jar "target\digitization-system-1.0.0.jar"
pause

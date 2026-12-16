@echo off
REM ============================================================
REM  Smart Library - start script for Windows
REM  Double-click this file, or run:  start.bat
REM  It asks for YOUR admin email and password (they are NOT stored in any file),
REM  then starts the website at http://localhost:8080
REM ============================================================
setlocal
cd /d "%~dp0"

if "%SMARTLIB_ADMIN_EMAIL%"=="" (
    echo.
    echo First, choose the administrator login for this library.
    echo Leave BOTH answers empty to use the old demo admin: admin@library.com / admin123
    set /p SMARTLIB_ADMIN_EMAIL=Admin email: 
    set /p SMARTLIB_ADMIN_PASSWORD=Admin password ^(at least 8 characters^): 
)

echo.
echo Starting Smart Library... the first start downloads libraries and can take a few minutes.
echo When you see "Started SmartLibraryApplication", open  http://localhost:8080
echo Press Ctrl+C in this window to stop the website.
echo.
call mvn spring-boot:run
pause

@echo off
chcp 65001 >nul 2>nul
title Express System - First Time Setup
echo ============================================
echo   Express System - First Time Setup
echo   Run this ONLY on first use!
echo ============================================
echo.

:: Check MySQL
sc query MySQL80 2>nul | find "RUNNING" >nul
if %errorlevel% neq 0 (
    echo [ERROR] MySQL service is not running!
    echo Please start MySQL first.
    pause
    exit /b 1
)
echo [OK] MySQL is running

:: Get MySQL password
echo.
set /p MYSQL_PWD="Enter your MySQL root password: "

:: Test MySQL connection
mysql -u root -p%MYSQL_PWD% --ssl-mode=DISABLED --default-auth=mysql_native_password -e "SELECT 1" >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Cannot connect to MySQL! Check your password.
    pause
    exit /b 1
)
echo [OK] MySQL connection successful

:: Detect Maven
echo.
where mvn >nul 2>&1
if %errorlevel% equ 0 (
    for /f "tokens=*" %%a in ('where mvn') do set "MVN_PATH=%%~dpa"
    echo [OK] Maven found
) else (
    echo Maven not found in PATH.
    set /p MVN_PATH="Enter full path to mvn.cmd (e.g D:\apache-maven\apache-maven-3.9.6\bin\mvn.cmd): "
    if not exist "%MVN_PATH%" (
        echo [ERROR] File not found: %MVN_PATH%
        pause
        exit /b 1
    )
)

:: Write config.env
echo.
echo Writing config.env ...
(
    echo # Auto-generated config
    echo MYSQL_PASSWORD=%MYSQL_PWD%
    echo MAVEN_PATH=%MVN_PATH%
) > "%~dp0config.env"
echo [OK] config.env created

:: Update application.yml with user's password
echo.
echo Updating application.yml with your password...
powershell -Command "(Get-Content '%~dp0express-backend\src\main\resources\application.yml') -replace 'password: .*', 'password: %MYSQL_PWD%' | Set-Content '%~dp0express-backend\src\main\resources\application.yml' -Encoding UTF8"
echo [OK] application.yml updated

:: Init database
echo.
echo Initializing database ...
mysql -u root -p%MYSQL_PWD% --ssl-mode=DISABLED --default-auth=mysql_native_password --default-character-set=utf8mb4 < "%~dp0init.sql"
if %errorlevel% neq 0 (
    echo [WARN] Database init had some errors, but may still work.
) else (
    echo [OK] Database initialized
)

echo.
echo ============================================
echo   Setup Complete!
echo   Your MySQL password has been saved to config.env
echo   application.yml has been updated
echo   Database initialized
echo.
echo   Next step: double-click "一键启动.bat" to run the system
echo ============================================
pause
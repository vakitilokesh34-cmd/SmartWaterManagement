@echo off
setlocal

echo ==========================================================
echo   Smart Water Monitor - Project Runner
echo ==========================================================

echo [INFO] Checking Java...
java -version
if %errorlevel% neq 0 (
    echo [WARNING] 'java' command failed. Maven might fail.
) else (
    echo [INFO] Java found.
)

REM 1. Check for global Maven
set MVN_CMD=mvn
where mvn >nul 2>nul
if %errorlevel% equ 0 goto :RUN_BUILD

REM 2. Check for known path (Fallback)
if exist "C:\Program Files (x86)\apache-maven-3.9.12\bin\mvn.cmd" (
    echo [INFO] Maven found at standard location.
    set MVN_CMD="C:\Program Files (x86)\apache-maven-3.9.12\bin\mvn.cmd"
    goto :RUN_BUILD
)

echo [ERROR] Apache Maven is NOT installed or not in your PATH.
echo.
echo Please allow the agent to detect it or install it explicitly.
pause
exit /b 1

:RUN_BUILD
echo [INFO] Using Maven: %MVN_CMD%
echo [INFO] Building and starting the application...
echo.

call %MVN_CMD% clean package jetty:run

if %errorlevel% neq 0 (
    echo [ERROR] Failed to run the application. Please check the error messages above.
    pause
    exit /b 1
)

pause

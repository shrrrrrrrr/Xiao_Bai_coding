@echo off
rem ============================================================
rem  Xiao_Bai_coding build entry (bypasses PowerShell policy)
rem  Usage: build.bat            compile + package
rem         build.bat -Clean     clean then compile
rem         build.bat -Test      compile + run self-check
rem         build.bat -Run       compile + start the IDE
rem ============================================================
setlocal
cd /d "%~dp0"

where powershell >nul 2>nul
if errorlevel 1 (
    echo [build] PowerShell not found. Please build manually with javac / jar.
    exit /b 1
)

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" %*
if errorlevel 1 (
    echo.
    echo [build] FAILED - see the messages above.
    exit /b 1
)
exit /b 0
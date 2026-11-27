@echo off
rem ============================================================
rem  Start Xiao_Bai_coding IDE.
rem  Builds the project first when the jar is missing.
rem ============================================================
setlocal
cd /d "%~dp0"

if not exist "build\dist\XiaoBaiCoding.jar" (
    echo [run] jar not found, building first ...
    call "%~dp0build.bat"
    if errorlevel 1 exit /b 1
)

set "JAVAW=javaw.exe"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" set "JAVAW=%JAVA_HOME%\bin\javaw.exe"

echo [run] starting Xiao_Bai_coding ...
start "" "%JAVAW%" -Dfile.encoding=UTF-8 -jar "build\dist\XiaoBaiCoding.jar"
exit /b 0
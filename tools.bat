@echo off
rem ============================================================
rem  Xiao_Bai_coding dev tools
rem    tools.bat snapshot        -> build/snapshots/ui-light.png
rem    tools.bat snapshot dark   -> build/snapshots/ui-dark.png
rem    tools.bat magic           -> magic comment end-to-end check
rem ============================================================
setlocal
cd /d "%~dp0"

if not exist "build\classes\com\xiaobai\ide\app\Main.class" (
    echo [tools] build first: call build.bat
    call "%~dp0build.bat"
    if errorlevel 1 exit /b 1
)

set "JAVAC=javac.exe"
set "JAVA=java.exe"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JAVAC=%JAVA_HOME%\bin\javac.exe"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"

if not exist "build\tools" mkdir "build\tools"

if /I "%~1"=="magic" goto magic
if /I "%~1"=="probe" goto probe
if /I "%~1"=="snapshot" goto snapshot

echo usage: tools.bat [snapshot ^| snapshot dark ^| magic ^| probe]
exit /b 1

:snapshot
"%JAVAC%" -encoding UTF-8 -nowarn -cp "build\classes" -d "build\tools" "tools\UiSnapshot.java"
if errorlevel 1 exit /b 1
if /I "%~2"=="dark" (
    "%JAVA%" -Dstdout.encoding=UTF-8 -cp "build\classes;build\tools" UiSnapshot dark
) else (
    "%JAVA%" -Dstdout.encoding=UTF-8 -cp "build\classes;build\tools" UiSnapshot
)
exit /b %ERRORLEVEL%

:probe
"%JAVAC%" -encoding UTF-8 -nowarn -cp "build\classes" -d "build\tools" "tools\RenderProbe.java"
if errorlevel 1 exit /b 1
"%JAVA%" -Dstdout.encoding=UTF-8 -cp "build\classes;build\tools" RenderProbe %2
exit /b %ERRORLEVEL%

:magic
"%JAVAC%" -encoding UTF-8 -nowarn -cp "build\classes" -d "build\tools" "tools\MagicFlowCheck.java"
if errorlevel 1 exit /b 1
"%JAVA%" -Dstdout.encoding=UTF-8 -cp "build\classes;build\tools" MagicFlowCheck
exit /b %ERRORLEVEL%

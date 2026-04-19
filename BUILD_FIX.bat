@echo off
setlocal
set "SCRIPT_DIR=%~dp0"

rem Prefer bundled JDK/Maven (if present) so this project can build without global installs.
set "MAVEN_CMD=mvn"
if exist "%SCRIPT_DIR%tools\maven\apache-maven-3.9.6\bin\mvn.cmd" (
    set "MAVEN_CMD=%SCRIPT_DIR%tools\maven\apache-maven-3.9.6\bin\mvn.cmd"
)

if exist "%SCRIPT_DIR%tools\temurin17\" (
    for /d %%D in ("%SCRIPT_DIR%tools\temurin17\jdk-*") do (
        set "JAVA_HOME=%%D"
        set "PATH=%%D\bin;%PATH%"
        goto :after_jdk
    )
)
:after_jdk

echo ==========================================
echo GatherGate Build ^& Synchronization Fix
echo ==========================================
echo.
echo 1. Cleaning old build artifacts...
"%MAVEN_CMD%" clean
if %ERRORLEVEL% NEQ 0 (
    echo Error during clean. Please ensure Maven is in your PATH.
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo 2. Compiling updated source code...
"%MAVEN_CMD%" compile
if %ERRORLEVEL% NEQ 0 (
    echo Error during compilation. Please check for syntax errors.
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo 3. Success! Project synchronized.
echo You can now run the application with: mvn javafx:run
echo.
pause

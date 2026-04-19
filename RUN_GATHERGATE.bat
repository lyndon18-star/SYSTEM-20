@echo off
setlocal
set "SCRIPT_DIR=%~dp0"

rem Ensure local DB is running (best for login/signup out-of-the-box)
call "%SCRIPT_DIR%START_LOCAL_MYSQL.bat"
if %ERRORLEVEL% NEQ 0 (
  echo Failed to start local MySQL. Aborting.
  exit /b %ERRORLEVEL%
)

rem Prefer bundled JDK/Maven (if present) so this project can run without global installs.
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

rem Force the app to use the local DB instance (matches gathergate.properties)
set "GATHERGATE_DB_URL=jdbc:mysql://127.0.0.1:3307/gathergate?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
set "GATHERGATE_DB_USER=root"
set "GATHERGATE_DB_PASSWORD="

cd /d "%SCRIPT_DIR%"

echo ==========================================
echo GatherGate - Run
echo ==========================================
echo.
echo Starting app (Maven JavaFX)...
echo.

"%MAVEN_CMD%" -q javafx:run
if %ERRORLEVEL% NEQ 0 (
  echo.
  echo App exited with error code %ERRORLEVEL%.
  pause
  exit /b %ERRORLEVEL%
)


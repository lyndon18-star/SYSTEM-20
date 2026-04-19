@echo off
setlocal
set "SCRIPT_DIR=%~dp0"

set "MYSQL_PORT=3307"
set "MYSQL_HOST=127.0.0.1"
set "DATADIR=%SCRIPT_DIR%.local-mysql\data"
set "LOGERR=%SCRIPT_DIR%.local-mysql\mysqld.err"
set "PIDFILE=%DATADIR%\Asrock.pid"

if not exist "%DATADIR%" (
  echo ERROR: Local MySQL data directory not found: "%DATADIR%"
  echo This project expects a local data dir at ".local-mysql\\data".
  pause
  exit /b 1
)

rem Check if the port is already open (MySQL already running)
powershell -NoProfile -ExecutionPolicy Bypass -Command "exit -not (Test-NetConnection -ComputerName %MYSQL_HOST% -Port %MYSQL_PORT% -WarningAction SilentlyContinue).TcpTestSucceeded" >nul 2>&1
if %ERRORLEVEL%==0 (
  echo Local MySQL already running on %MYSQL_HOST%:%MYSQL_PORT%.
  exit /b 0
)

rem Locate MySQL Server installation (mysqld.exe)
set "MYSQL_BASEDIR="
for /d %%D in ("C:\Program Files\MySQL\MySQL Server*") do set "MYSQL_BASEDIR=%%D"
if not defined MYSQL_BASEDIR (
  for /d %%D in ("C:\Program Files (x86)\MySQL\MySQL Server*") do set "MYSQL_BASEDIR=%%D"
)

if not defined MYSQL_BASEDIR (
  echo ERROR: Could not find MySQL Server installation under "C:\Program Files\MySQL".
  echo Install MySQL 8.x and try again, or update this script with your MySQL path.
  pause
  exit /b 1
)

set "MYSQLD=%MYSQL_BASEDIR%\bin\mysqld.exe"
if not exist "%MYSQLD%" (
  echo ERROR: mysqld.exe not found: "%MYSQLD%"
  pause
  exit /b 1
)

rem Remove stale PID file (common after unclean shutdown)
del /f /q "%PIDFILE%" >nul 2>&1

echo Starting local MySQL on %MYSQL_HOST%:%MYSQL_PORT% ...
echo - basedir: "%MYSQL_BASEDIR%"
echo - datadir: "%DATADIR%"

start "GatherGate MySQL" /min "%MYSQLD%" --basedir="%MYSQL_BASEDIR%" --datadir="%DATADIR%" --port=%MYSQL_PORT% --bind-address=%MYSQL_HOST% --log-error="%LOGERR%" --pid-file="%PIDFILE%"

rem Wait up to ~15 seconds for MySQL to accept connections
for /l %%I in (1,1,15) do (
  powershell -NoProfile -ExecutionPolicy Bypass -Command "exit -not (Test-NetConnection -ComputerName %MYSQL_HOST% -Port %MYSQL_PORT% -WarningAction SilentlyContinue).TcpTestSucceeded" >nul 2>&1
  if %ERRORLEVEL%==0 goto :ready
  timeout /t 1 >nul
)

echo ERROR: MySQL did not start in time.
echo Check the error log: "%LOGERR%"
pause
exit /b 1

:ready
echo Local MySQL is ready on %MYSQL_HOST%:%MYSQL_PORT%.
exit /b 0

@echo off
REM ===========================================================================
REM  Retrade - one-click local dev (backend + C-end frontend) without fighting
REM  "bash" on Windows.
REM
REM  Why this wrapper exists:
REM    On Windows, typing `bash` inside cmd.exe does NOT necessarily reach
REM    Git Bash. It often resolves to the WSL launcher
REM    (%LOCALAPPDATA%\Microsoft\WindowsApps\bash.exe). If the "Windows
REM    Subsystem for Linux" feature is not enabled you get:
REM
REM        Bash/Service/0x8007274c
REM
REM    and run-c2c-dev.sh never even starts (the error happens before the
REM    script runs). This wrapper locates Git Bash explicitly and delegates to
REM    scripts/run-c2c-dev.sh, so the invocation is always correct.
REM
REM  This is the full-stack companion to run-app.cmd (which starts backend
REM    only). run-c2c-dev brings up backend (8081) AND the Vite frontend
REM    (8088) so you can open the C-end site in a browser.
REM
REM  Usage (from the repo root, in cmd.exe):
REM    scripts\run-c2c-dev.cmd                 REM backend 8081 + frontend 8088
REM    scripts\run-c2c-dev.cmd 8081            REM custom backend port
REM    scripts\run-c2c-dev.cmd --skip-deps     REM skip Docker/Redis/MySQL checks
REM    scripts\run-c2c-dev.cmd --no-build      REM reuse the existing jar
REM    scripts\run-c2c-dev.cmd --no-frontend   REM backend only (same as run-app)
REM    scripts\run-c2c-dev.cmd --verify-only   REM only re-check running services
REM ===========================================================================
setlocal

set "SCRIPT=%~dp0run-c2c-dev.sh"
REM Git Bash prefers forward slashes; convert the backslashes in the path.
set "SCRIPT=%SCRIPT:\=/%"

set "PF=%ProgramFiles%"
set "PF86=%ProgramFiles(x86)%"
set "LAP=%LOCALAPPDATA%"

set "BASH="
if exist "%PF%\Git\bin\bash.exe"   set "BASH=%PF%\Git\bin\bash.exe"
if not defined BASH if exist "%PF86%\Git\bin\bash.exe" set "BASH=%PF86%\Git\bin\bash.exe"
if not defined BASH if exist "%LAP%\Programs\Git\bin\bash.exe" set "BASH=%LAP%\Programs\Git\bin\bash.exe"

REM Fallback: derive from wherever git.exe lives (git.exe sits in <root>\cmd).
if not defined BASH (
  for /f "delims=" %%G in ('where git 2^>nul') do (
    if not defined BASH if exist "%%~dpG..\bin\bash.exe" set "BASH=%%~dpG..\bin\bash.exe"
  )
)

if not defined BASH (
  echo [run-c2c-dev] Git Bash not found.
  echo [run-c2c-dev] Install "Git for Windows", or invoke it explicitly:
  echo [run-c2c-dev]   "C:\Program Files\Git\bin\bash.exe" scripts/run-c2c-dev.sh
  exit /b 1
)

where java >nul 2>nul
if errorlevel 1 (
  echo [run-c2c-dev] java not found on PATH. Install JDK 21 and reopen the terminal.
  exit /b 1
)

echo [run-c2c-dev] bash   : %BASH%
echo [run-c2c-dev] script : %SCRIPT%
echo [run-c2c-dev] ---------------------------------------------------------------

"%BASH%" "%SCRIPT%" %*

set "RC=%ERRORLEVEL%"

if not "%RC%"=="0" (
  echo.
  echo [run-c2c-dev] finished with exit code %RC%
)
exit /b %RC%

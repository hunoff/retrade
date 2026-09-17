@echo off
REM ===========================================================================
REM  Retrade - start the app from cmd.exe / PowerShell without fighting "bash".
REM
REM  Why this wrapper exists:
REM    On Windows, typing `bash` inside cmd.exe does NOT necessarily reach
REM    Git Bash. It often resolves to the WSL launcher
REM    (%LOCALAPPDATA%\Microsoft\WindowsApps\bash.exe). If the "Windows
REM    Subsystem for Linux" feature is not enabled you get:
REM
REM        Bash/Service/0x8007274c
REM
REM    and run-app.sh never even starts (the error happens before the script
REM    runs). This wrapper locates Git Bash explicitly and delegates to
REM    scripts/run-app.sh, so the invocation is always correct.
REM
REM  Usage (from the repo root, in cmd.exe):
REM    scripts\run-app.cmd                 REM port 8081, build + start
REM    scripts\run-app.cmd 9090            REM custom port
REM    scripts\run-app.cmd --skip-deps     REM skip Docker/Redis/MySQL checks
REM    scripts\run-app.cmd --no-build      REM reuse the existing jar
REM    scripts\run-app.cmd --verify-only   REM only re-check /v3/api-docs
REM ===========================================================================
setlocal

set "SCRIPT=%~dp0run-app.sh"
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
  echo [run-app] Git Bash not found.
  echo [run-app] Install "Git for Windows", or invoke it explicitly:
  echo [run-app]   "C:\Program Files\Git\bin\bash.exe" scripts/run-app.sh
  exit /b 1
)

where java >nul 2>nul
if errorlevel 1 (
  echo [run-app] java not found on PATH. Install JDK 21 and reopen the terminal.
  exit /b 1
)

echo [run-app] bash   : %BASH%
echo [run-app] script : %SCRIPT%
echo [run-app] ---------------------------------------------------------------

"%BASH%" "%SCRIPT%" %*
set "RC=%ERRORLEVEL%"

if not "%RC%"=="0" (
  echo.
  echo [run-app] finished with exit code %RC%
)
exit /b %RC%

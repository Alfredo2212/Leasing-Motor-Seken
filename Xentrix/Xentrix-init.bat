@echo off
setlocal
cd /d "%~dp0"
if "%XENTRIX_DESKTOP%"=="" (
  for /f "usebackq delims=" %%D in (`powershell -NoProfile -Command "[Environment]::GetFolderPath('Desktop')"`) do set "XENTRIX_DESKTOP=%%D"
)
if "%XENTRIX_USER%"=="" set "XENTRIX_USER=%USERNAME%"
net session >nul 2>&1
if errorlevel 1 (
  echo Meminta izin Administrator...
  powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs -ArgumentList @($env:XENTRIX_DESKTOP, $env:XENTRIX_USER)"
  exit /b
)
if not "%~1"=="" set "XENTRIX_DESKTOP=%~1"
if not "%~2"=="" set "XENTRIX_USER=%~2"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\Start-Server.ps1" -InstallerDesktop "%XENTRIX_DESKTOP%" -InstallerUser "%XENTRIX_USER%"
if errorlevel 1 pause

@echo off
setlocal
cd /d "%~dp0"
net session >nul 2>&1
if errorlevel 1 (
  echo Meminta izin Administrator...
  powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
  exit /b
)

set "UPDATE_PS1=%~dp0scripts\Update-Server.ps1"
if not exist "%UPDATE_PS1%" set "UPDATE_PS1=%~dp0Update-Server.ps1"
if not exist "%UPDATE_PS1%" set "UPDATE_PS1=C:\Xentrix\scripts\Update-Server.ps1"
if not exist "%UPDATE_PS1%" (
  echo Tidak menemukan scripts\Update-Server.ps1.
  echo Pastikan patch berisi skrip itu, atau Xentrix sudah terpasang di C:\Xentrix.
  pause
  exit /b 1
)

rem Jangan kirim path yang berakhir dengan garis miring. PowerShell akan menyimpan kutip di dalamnya.
set "BATDIR=%~dp0"
if "%BATDIR:~-1%"=="\" set "BATDIR=%BATDIR:~0,-1%"
powershell -NoProfile -ExecutionPolicy Bypass -File "%UPDATE_PS1%" -BatDir "%BATDIR%"
if errorlevel 1 (
  echo.
  echo Pembaruan gagal. Folder patch tidak dihapus agar bisa dijalankan ulang.
  pause
  exit /b 1
)
echo.
pause

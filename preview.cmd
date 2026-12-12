@echo off
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0preview.ps1"
exit /b %errorlevel%

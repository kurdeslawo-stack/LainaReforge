@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\build-owner-package.ps1" %*
exit /b %ERRORLEVEL%

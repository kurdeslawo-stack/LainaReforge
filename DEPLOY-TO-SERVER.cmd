@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\deploy-to-server.ps1" %*
exit /b %ERRORLEVEL%

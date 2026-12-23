@echo off
setlocal
cd /d "%~dp0..\..\android"
call gradlew.bat :app:assembleDebug --max-workers=4

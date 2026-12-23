@echo off
setlocal
cd /d "%~dp0"
if not defined ANDROID_HOME set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
set "SERIAL=emulator-5562"
curl.exe -fsS http://127.0.0.1:8000/health >nul 2>nul || start "AquaHub Server" "%~dp0start.cmd"
"%ADB%" -s %SERIAL% get-state 2>nul | findstr /x device >nul || start "AquaHub Android" "%ANDROID_HOME%\emulator\emulator.exe" -avd AquaHub34 -port 5562 -gpu software -no-audio -no-boot-anim -no-snapshot -memory 2048
for /L %%i in (1,1,150) do (
    "%ADB%" -s %SERIAL% shell getprop sys.boot_completed 2>nul | findstr /b 1 >nul && goto ready
    timeout /t 3 /nobreak >nul
)
echo Android startup timed out
pause
exit /b 1
:ready
"%ADB%" -s %SERIAL% emu avd name | findstr /r /b "AquaHub34[^a-zA-Z0-9_-]*$" >nul || exit /b 1
"%ADB%" -s %SERIAL% install -r "%~dp0..\..\android\app\build\outputs\apk\debug\app-debug.apk" || exit /b 1
"%ADB%" -s %SERIAL% shell input keyevent KEYCODE_WAKEUP
"%ADB%" -s %SERIAL% shell wm dismiss-keyguard
"%ADB%" -s %SERIAL% shell am start -n com.aquacontrol.app/.MainActivity || pause

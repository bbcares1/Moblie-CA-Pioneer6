@echo off
setlocal
rem Ryan - Run this in the root of the feature branch, with one emulator or USB phone.
cd /d "%~dp0"
where dotnet.exe >nul 2>&1
if errorlevel 1 (
    echo Install the .NET 10 SDK, then run this file again.
    pause
    exit /b 1
)

rem Forward the device's loopback port to the demo server without opening a LAN port.
set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if defined ANDROID_HOME set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
if not exist "%ADB%" set "ADB=adb.exe"
"%ADB%" reverse tcp:5288 tcp:5288
if errorlevel 1 (
    echo No single Android device connected. You can still use the browser.
    echo After connecting one device, run adb reverse tcp:5288 tcp:5288.
) else (
    echo Android link ready. In Android Studio run app, then tap Open JWT demo.
)

rem Launch the separate test host. The team's regular backend never loads the demo accounts.
echo Open http://127.0.0.1:5288/ to check access in a browser.
echo The passwords appear below after the build. Press Ctrl+C to stop.
set "JWT_DEMO_PORT=5288"
set "ASPNETCORE_ENVIRONMENT=Development"
dotnet run --project "backend\AndroidBackend\JwtDemo\JwtDemo.csproj" --no-launch-profile
if errorlevel 1 pause

@echo off
setlocal
cd /d "%~dp0"
where dotnet.exe >nul 2>&1
if errorlevel 1 (
    echo Install the .NET 10 SDK, then run this file again.
    pause
    exit /b 1
)

set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if defined ANDROID_HOME set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
if not exist "%ADB%" set "ADB=adb.exe"
"%ADB%" reverse tcp:5288 tcp:5288
if errorlevel 1 (
    echo No single Android device connected.
    echo After connecting one device, run adb reverse tcp:5288 tcp:5288.
) else (
    echo Android link ready. In Android Studio run app.
)

set "DOTNET_ENVIRONMENT=Development"
if defined JWT_DEMO_MYSQL (
    echo Using the configured development database. Sign in with an existing test account.
) else (
    echo Session demo only. The temporary passwords appear below after the build.
    echo Connect a test database as described in BACKEND.md to view or edit records.
)
echo Press Ctrl+C to stop.
set "JWT_DEMO_PORT=5288"
set "ASPNETCORE_ENVIRONMENT=Development"
dotnet run --project "backend\AndroidBackend\AndroidBackend\AndroidBackend.csproj" --no-launch-profile
if errorlevel 1 pause

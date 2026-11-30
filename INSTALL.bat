@echo off
setlocal EnableExtensions
chcp 65001 >nul
REM 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
cd /d "%~dp0"
set "TOOLS=%USERPROFILE%\3R_Tools"

where adb >nul 2>nul
if errorlevel 1 (
  if not defined ANDROID_HOME if exist "%LOCALAPPDATA%\Android\Sdk" set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
  if not defined ANDROID_HOME if exist "%TOOLS%\android-sdk" set "ANDROID_HOME=%TOOLS%\android-sdk"
  if defined ANDROID_HOME set "PATH=%ANDROID_HOME%\platform-tools;%PATH%"
)
where adb >nul 2>nul
if errorlevel 1 ( echo [ERROR] adb not found. Run BUILD_APK.bat first - it installs platform-tools. & goto :end )

set "APK=OUTPUT\3R_Player.apk"
if not exist "%APK%" ( echo [ERROR] %APK% not found. Run BUILD_APK.bat first. & goto :end )

echo Connected devices:
adb devices
adb get-state >nul 2>nul
if errorlevel 1 (
  echo [ERROR] No authorized phone found.
  echo   1. Settings ^> About phone ^> tap Build number 7 times
  echo   2. Settings ^> Developer options ^> USB debugging ON
  echo   3. Connect by USB and tap Allow on the phone, then run this again.
  echo   Or just copy OUTPUT\3R_Player.apk to the phone and open it.
  goto :end
)
echo Installing %APK% ...
adb install -r "%APK%"
if errorlevel 1 (
  echo [ERROR] Install failed. If an older copy signed with another key is installed, uninstall it first.
  goto :end
)
echo Installed OK. Launching...
adb shell monkey -p com.mohamedgamil.r3player -c android.intent.category.LAUNCHER 1 >nul
:end
echo.
pause
endlocal

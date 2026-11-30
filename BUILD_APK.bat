@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul
title 3R Player - Build
REM 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
REM Installs anything missing (JDK 17, Android SDK) into %USERPROFILE%\3R_Tools, builds, signs and copies the APK to OUTPUT.
cd /d "%~dp0"
set "ROOT=%CD%"
set "LOG=%ROOT%\build_log.txt"
set "TOOLS=%USERPROFILE%\3R_Tools"
set "KEYDIR=%TOOLS%\keys"
set "PS=powershell -NoProfile -ExecutionPolicy Bypass -Command"
echo === 3R Player build %DATE% %TIME% === > "%LOG%"
if not exist "%TOOLS%" mkdir "%TOOLS%"

REM ---------------------------------------------------------------- 1) JDK
echo [1/9] Java JDK 17-21 ...
call :find_jdk
if not defined JAVA_OK call :install_jdk
if errorlevel 1 goto :fail
if not defined JAVA_OK ( echo [ERROR] Could not set up a JDK. & goto :fail )
echo       JAVA_HOME=%JAVA_HOME%

REM ---------------------------------------------------------------- 2) Android SDK
echo [2/9] Android SDK ...
if not defined ANDROID_HOME if defined ANDROID_SDK_ROOT set "ANDROID_HOME=%ANDROID_SDK_ROOT%"
if not defined ANDROID_HOME if exist "%LOCALAPPDATA%\Android\Sdk" set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
if not defined ANDROID_HOME set "ANDROID_HOME=%TOOLS%\android-sdk"
if not exist "%ANDROID_HOME%" mkdir "%ANDROID_HOME%"
set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
echo       SDK: %ANDROID_HOME%
set "SDKM=%ANDROID_HOME%\cmdline-tools\latest\bin\sdkmanager.bat"
set "NEED_PKGS=0"
if not exist "%ANDROID_HOME%\platforms\android-35" set "NEED_PKGS=1"
if not exist "%ANDROID_HOME%\build-tools\34.0.0" set "NEED_PKGS=1"
if not exist "%ANDROID_HOME%\platform-tools\adb.exe" set "NEED_PKGS=1"
if "%NEED_PKGS%"=="1" call :install_sdk
if errorlevel 1 goto :fail
if not exist "%ANDROID_HOME%\platforms\android-35" ( echo [ERROR] Android platform 35 is missing. & goto :fail )
set "PATH=%ANDROID_HOME%\platform-tools;%PATH%"
set "SDKDIR=%ANDROID_HOME:\=\\%"
> "%ROOT%\local.properties" echo sdk.dir=%SDKDIR%

REM ---------------------------------------------------------------- 3) Signing key (created once, kept OUTSIDE the project)
echo [3/9] Signing key ...
call :make_key
if errorlevel 1 goto :fail

REM ---------------------------------------------------------------- 4) Gradle
echo [4/9] Gradle ...
if not exist "%ROOT%\gradle\wrapper\gradle-wrapper.jar" ( echo [ERROR] gradle\wrapper\gradle-wrapper.jar is missing. Re-extract the project zip. & goto :fail )
echo       first run downloads Gradle + libraries: 5-15 minutes, please wait
if /i "%~1"=="clean" ( echo       clean... & call :gradle clean )

REM ---------------------------------------------------------------- 5) Unit tests (failure is reported but does not stop the APK)
echo [5/9] Unit tests ...
set "TESTS=PASSED"
call :gradle testDebugUnitTest
if errorlevel 1 (
  echo       [WARNING] Some tests failed or did not compile - continuing. Details in build_log.txt
  set "TESTS=FAILED"
)

REM ---------------------------------------------------------------- 6) Release APK
echo [6/9] Building signed Release APK ...
call :gradle assembleRelease
if errorlevel 1 goto :gradlefail

REM ---------------------------------------------------------------- 7) Verify + copy
echo [7/9] Verifying ...
set "APK="
for /r "%ROOT%\app\build\outputs\apk\release" %%F in (*.apk) do set "APK=%%F"
if not defined APK ( echo [ERROR] No release APK was produced. & goto :gradlefail )
if not exist "%ROOT%\OUTPUT" mkdir "%ROOT%\OUTPUT"
copy /y "!APK!" "%ROOT%\OUTPUT\3R_Player.apk" >nul
if errorlevel 1 ( echo [ERROR] Could not copy the APK. & goto :fail )

echo [8/9] DONE
echo.
echo ==================================================
echo   APK: %ROOT%\OUTPUT\3R_Player.apk
echo   Unit tests: %TESTS%
echo ==================================================
echo.
echo [9/9] Install on the phone now? USB debugging must be ON.
choice /c YN /m "Install"
if errorlevel 2 goto :end
call "%ROOT%\INSTALL.bat"
goto :end

REM ================================================================ subroutines
:gradle
"%JAVA_HOME%\bin\java.exe" -Xmx64m -Xms64m -Dorg.gradle.appname=gradlew -classpath "%ROOT%\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %* --console=plain >> "%LOG%" 2>&1
exit /b %errorlevel%

:find_jdk
set "JAVA_OK="
if defined JAVA_HOME call :check_java "%JAVA_HOME%\bin\java.exe"
if defined JAVA_OK exit /b 0
for /f "delims=" %%P in ('where java 2^>nul') do if not defined JAVA_OK call :check_java "%%P"
if defined JAVA_OK exit /b 0
for %%R in ("%ProgramFiles%\Android\Android Studio\jbr" "%LOCALAPPDATA%\Programs\Android Studio\jbr") do if not defined JAVA_OK call :check_java "%%~R\bin\java.exe"
for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-*" "%ProgramFiles%\Java\jdk-*" "%ProgramFiles%\Microsoft\jdk-*" "%TOOLS%\jdk17\jdk-*") do if not defined JAVA_OK call :check_java "%%~fD\bin\java.exe"
exit /b 0

REM %1 = full path to java.exe ; accepts JDK 17..21 that also has keytool
:check_java
set "JEXE=%~1"
if not exist "%JEXE%" exit /b 1
"%JEXE%" -version > "%TEMP%\r3_jv.txt" 2>&1
set "MAJOR="
for /f "tokens=3" %%V in ('findstr /i /c:"version" "%TEMP%\r3_jv.txt"') do if not defined MAJOR set "MAJOR=%%~V"
if not defined MAJOR exit /b 1
for /f "tokens=1 delims=." %%M in ("%MAJOR%") do set "MAJOR=%%M"
set /a MAJORN=%MAJOR% 2>nul
if %MAJORN% LSS 17 exit /b 1
if %MAJORN% GTR 21 exit /b 1
for %%B in ("%JEXE%") do set "BINDIR=%%~dpB"
for %%H in ("%BINDIR%..") do set "CAND=%%~fH"
if not exist "%CAND%\bin\keytool.exe" exit /b 1
set "JAVA_HOME=%CAND%"
set "JAVA_OK=1"
set "PATH=%CAND%\bin;%PATH%"
exit /b 0

:install_jdk
echo       No suitable JDK found - downloading Temurin JDK 17 (about 180 MB)...
if exist "%TOOLS%\jdk17" rmdir /s /q "%TOOLS%\jdk17"
mkdir "%TOOLS%\jdk17"
%PS% "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -UseBasicParsing -Uri 'https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile '%TOOLS%\jdk17.zip'" >> "%LOG%" 2>&1
if errorlevel 1 ( echo [ERROR] JDK download failed. Check your internet connection. & exit /b 1 )
%PS% "Expand-Archive -Force -Path '%TOOLS%\jdk17.zip' -DestinationPath '%TOOLS%\jdk17'" >> "%LOG%" 2>&1
del /q "%TOOLS%\jdk17.zip" >nul 2>nul
call :find_jdk
exit /b 0

:install_sdk
if exist "%SDKM%" goto :sdk_have_tools
echo       Downloading Android command-line tools...
%PS% "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -UseBasicParsing -Uri 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip' -OutFile '%TOOLS%\cmdtools.zip'" >> "%LOG%" 2>&1
if errorlevel 1 ( echo [ERROR] Android tools download failed. Check your internet connection. & exit /b 1 )
if exist "%TOOLS%\cmdtmp" rmdir /s /q "%TOOLS%\cmdtmp"
%PS% "Expand-Archive -Force -Path '%TOOLS%\cmdtools.zip' -DestinationPath '%TOOLS%\cmdtmp'" >> "%LOG%" 2>&1
if not exist "%ANDROID_HOME%\cmdline-tools" mkdir "%ANDROID_HOME%\cmdline-tools"
if exist "%ANDROID_HOME%\cmdline-tools\latest" rmdir /s /q "%ANDROID_HOME%\cmdline-tools\latest"
move "%TOOLS%\cmdtmp\cmdline-tools" "%ANDROID_HOME%\cmdline-tools\latest" >nul
rmdir /s /q "%TOOLS%\cmdtmp" >nul 2>nul
del /q "%TOOLS%\cmdtools.zip" >nul 2>nul
:sdk_have_tools
if not exist "%SDKM%" ( echo [ERROR] sdkmanager not found. & exit /b 1 )
echo       Accepting licenses and installing SDK packages (first time: a few minutes)...
> "%TOOLS%\yes.txt" (for /l %%i in (1,1,60) do @echo y)
call "%SDKM%" --sdk_root="%ANDROID_HOME%" --licenses < "%TOOLS%\yes.txt" >> "%LOG%" 2>&1
call "%SDKM%" --sdk_root="%ANDROID_HOME%" "platform-tools" "platforms;android-35" "build-tools;34.0.0" < "%TOOLS%\yes.txt" >> "%LOG%" 2>&1
if errorlevel 1 ( echo [ERROR] SDK package install failed. See build_log.txt & exit /b 1 )
exit /b 0

:make_key
if exist "%ROOT%\keystore.properties" ( echo       using keystore.properties from the project folder & exit /b 0 )
if exist "%KEYDIR%\keystore.properties" ( echo       using your key in %KEYDIR% & exit /b 0 )
if not exist "%KEYDIR%" mkdir "%KEYDIR%"
echo       creating a new signing key in %KEYDIR%  (BACK THIS FOLDER UP - needed for future updates)
set "KPASS=R3%RANDOM%%RANDOM%x%RANDOM%"
"%JAVA_HOME%\bin\keytool.exe" -genkeypair -keystore "%KEYDIR%\3r-release.jks" -storepass %KPASS% -keypass %KPASS% -alias r3player -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Mohamed Gamil, O=3R Player" >> "%LOG%" 2>&1
if errorlevel 1 ( echo [ERROR] Could not create the signing key. & exit /b 1 )
set "KDIRF=%KEYDIR:\=/%"
> "%KEYDIR%\keystore.properties" echo storeFile=%KDIRF%/3r-release.jks
>> "%KEYDIR%\keystore.properties" echo storePassword=%KPASS%
>> "%KEYDIR%\keystore.properties" echo keyAlias=r3player
>> "%KEYDIR%\keystore.properties" echo keyPassword=%KPASS%
exit /b 0

:gradlefail
echo.
echo ===== BUILD ERRORS =====
findstr /i /c:"e: file" /c:"error:" /c:"What went wrong" /c:"FAILED" /c:"Execution failed" "%LOG%" > "%ROOT%\build_errors.txt"
type "%ROOT%\build_errors.txt"
echo ========================
echo These lines are saved in build_errors.txt. Send that file and build_log.txt to get it fixed.
:fail
echo.
echo BUILD FAILED. Full log: %LOG%
:end
echo.
pause
endlocal
exit /b 0

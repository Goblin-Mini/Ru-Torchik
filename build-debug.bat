@echo off
setlocal

rem Builds the debug APK and copies it to Rutorushka-debug.apk in the repo root.
rem Runs unit lint (lintDebug) with every build so NewApi/i18n errors fail here,
rem before they reach the CI release job. Extra arguments are passed to Gradle
rem (for example: build-debug.bat testDebugUnitTest).

set "ROOT=%~dp0"
cd /d "%ROOT%"

set "JDK17=C:\Work\tools\jdk17\jdk-17.0.20.1+1"
if not exist "%JDK17%\bin\java.exe" set "JDK17=%USERPROFILE%\.jdks\openjdk-17.0.2"
if not exist "%JDK17%\bin\java.exe" (
    echo ERROR: JDK 17 not found. Set JAVA_HOME to a JDK 17 installation.
    exit /b 1
)

set "JAVA_HOME=%JDK17%"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not defined ANDROID_SDK_ROOT if exist "C:\Work\tools\androidsdk" set "ANDROID_SDK_ROOT=C:\Work\tools\androidsdk"

if not exist "%ROOT%gradlew.bat" (
    echo ERROR: gradlew.bat not found in %ROOT%
    exit /b 1
)

if not exist "%ROOT%keystore.properties" (
    echo WARNING: keystore.properties not found. The debug APK will use the standard Android debug key.
)

echo Building debug APK with %JAVA_HOME%
set "GRADLE_LOG=%TEMP%\rutorushka-debug-build.log"
call "%ROOT%gradlew.bat" :app:assembleDebug :app:lintDebug --console=plain --no-daemon %* > "%GRADLE_LOG%" 2>&1
set "BUILD_RC=%ERRORLEVEL%"
type "%GRADLE_LOG%"

if not "%BUILD_RC%"=="0" (
    echo.
    echo BUILD FAILED. Log: %GRADLE_LOG%
    exit /b %BUILD_RC%
)

set "APK=%ROOT%app\build\outputs\apk\debug\app-debug.apk"
if not exist "%APK%" (
    echo ERROR: Debug APK not found at %APK%
    exit /b 1
)

copy /Y "%APK%" "%ROOT%Rutorushka-debug.apk" >nul
if errorlevel 1 (
    echo ERROR: Failed to copy the APK to %ROOT%Rutorushka-debug.apk
    exit /b 1
)

echo.
echo Debug APK: %ROOT%Rutorushka-debug.apk
exit /b 0

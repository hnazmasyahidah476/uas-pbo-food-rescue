@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
if not exist out\web mkdir out\web
if not exist lib mkdir lib

set "JAVAC_CMD=javac"
set "JAVA_CMD=java"
if exist "C:\Program Files\Java\jdk-26.0.2.1\bin\javac.exe" (
  set "JAVAC_CMD=C:\Program Files\Java\jdk-26.0.2.1\bin\javac.exe"
  set "JAVA_CMD=C:\Program Files\Java\jdk-26.0.2.1\bin\java.exe"
)

powershell -NoProfile -Command "Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { '\"' + ($_.FullName -replace '\\','/') + '\"' } | Set-Content -Encoding ASCII out\sources.txt"
"%JAVAC_CMD%" -encoding UTF-8 -d out @out\sources.txt
if errorlevel 1 exit /b 1
copy /Y web\index.html out\web\index.html >nul
"%JAVA_CMD%" -cp "out;lib\*" foodrescue.web.FoodRescueWebApp %*

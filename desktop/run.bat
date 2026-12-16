@echo off
rem Запуск десктоп-версии: desktop\run.bat (нужен JDK 11+)
setlocal
cd /d "%~dp0.."
if exist desktop\build rmdir /s /q desktop\build
mkdir desktop\build
dir /s /b app\src\main\java\*.java desktop\src\*.java | findstr /V /C:"MainActivity.java" > desktop\sources.txt
javac -encoding UTF-8 -d desktop\build @desktop\sources.txt
if errorlevel 1 exit /b 1
echo Build OK, starting game...
java -Xss4m -cp desktop\build com.catforest.desktop.DesktopLauncher
endlocal

@echo off
setlocal DisableDelayedExpansion
cd /d "%~dp0" || exit /b 1
if exist ".data\java-home.txt" set /p "JAVA_HOME="<".data\java-home.txt"
set "JAVA=java.exe"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java.exe"
"%JAVA%" --source 26 -Dfile.encoding=UTF-8 "demo\ExecutarDemo.java"
exit /b %errorlevel%

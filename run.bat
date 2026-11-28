@echo off
setlocal
cd /d "%~dp0"
set JAVA_HOME=%ProgramFiles%\Microsoft\jdk-21.0.13.102-hotspot
echo Starting Student Hub. Open http://localhost:8081 after startup.
call "C:\Tools\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
if errorlevel 1 pause

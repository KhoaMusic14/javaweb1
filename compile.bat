@echo off
setlocal
set JAVA_HOME=%ProgramFiles%\Microsoft\jdk-21.0.13.102-hotspot
C:\Tools\apache-maven-3.9.9\bin\mvn.cmd clean package
if errorlevel 1 pause

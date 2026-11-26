@echo off
cd /d "%~dp0\.."
call gradlew.bat :desktop:run

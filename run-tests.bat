@echo off
set "ROOT=%~dp0"
call "%ROOT%build.bat" || exit /b 1
java -cp "%ROOT%build\classes" queuemate.QueueMateTests
if errorlevel 1 (echo ERROR: Automated tests failed.& exit /b 1)
echo Automated tests passed.

@echo off
set "ROOT=%~dp0"
call "%ROOT%build.bat" || exit /b 1
start "QueueMate Admin" javaw -cp "%ROOT%build\classes" queuemate.admin.AdminMain

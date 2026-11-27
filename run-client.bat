@echo off
set "ROOT=%~dp0"
call "%ROOT%build.bat" || exit /b 1
start "QueueMate Customer" javaw -cp "%ROOT%build\classes" queuemate.customer.CustomerMain

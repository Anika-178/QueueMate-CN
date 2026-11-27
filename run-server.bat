@echo off
set "ROOT=%~dp0"
call "%ROOT%build.bat" || exit /b 1
java -cp "%ROOT%build\classes" queuemate.server.ServerMain 5050

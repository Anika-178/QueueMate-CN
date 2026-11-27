@echo off
setlocal
set "ROOT=%~dp0"
cd /d "%ROOT%" || (echo ERROR: Cannot access project directory.& exit /b 1)
if not exist "%ROOT%build" mkdir "%ROOT%build"
if not exist "%ROOT%build\classes" mkdir "%ROOT%build\classes"
dir /s /b "%ROOT%src\main\java\*.java" > "%ROOT%build\sources.txt"
dir /s /b "%ROOT%src\test\java\*.java" > "%ROOT%build\tests.txt"
javac -encoding UTF-8 -d "%ROOT%build\classes" @"%ROOT%build\sources.txt" @"%ROOT%build\tests.txt"
if errorlevel 1 (echo ERROR: Build failed.& exit /b 1)
echo Build successful.

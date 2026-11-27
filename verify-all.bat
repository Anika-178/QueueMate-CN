@echo off
setlocal EnableExtensions
set "ROOT=%~dp0"
cd /d "%ROOT%" || (echo ERROR: Cannot access project directory.& exit /b 1)

where java >nul 2>&1 || (echo ERROR: java was not found on PATH.& echo Install JDK 17 and configure PATH or JAVA_HOME.& exit /b 1)
where javac >nul 2>&1 || (echo ERROR: javac was not found on PATH.& echo Install JDK 17 and configure PATH or JAVA_HOME.& exit /b 1)

for /f "tokens=3" %%V in ('java -version 2^>^&1 ^| findstr /i "version"') do set "JAVA_VERSION=%%~V"
if not "%JAVA_VERSION:~0,3%"=="17." (echo ERROR: Java 17 is required. & java -version & exit /b 1)
for /f "tokens=2" %%V in ('javac -version 2^>^&1') do set "JAVAC_VERSION=%%V"
if not "%JAVAC_VERSION:~0,3%"=="17." (echo ERROR: javac 17 is required. & javac -version & exit /b 1)

echo [1/2] Compiling QueueMate...
call "%ROOT%build.bat"
if errorlevel 1 (echo VERIFICATION FAILED: compilation failed.& exit /b 1)

echo [2/2] Running automated tests...
call "%ROOT%run-tests.bat"
if errorlevel 1 (echo VERIFICATION FAILED: automated tests failed.& exit /b 1)

echo VERIFICATION PASSED: Java 17 compilation and automated tests completed successfully.
exit /b 0

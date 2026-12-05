@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"
title StockMate - Inventory Management System

where javac >nul 2>&1
if errorlevel 1 (
    echo ERROR: Java JDK 17 or later is required.
    echo Install a JDK and make sure javac is available in PATH.
    pause
    exit /b 1
)

if not exist "src\Main.java" (
    echo ERROR: src\Main.java was not found.
    echo Run this file from the extracted StockMate project folder.
    pause
    exit /b 1
)

if not exist "lib\sqlite-jdbc-3.54.1.0.jar" (
    echo ERROR: SQLite JDBC driver was not found in the lib folder.
    pause
    exit /b 1
)

if not exist "out" mkdir "out"

set "SOURCE_LIST=%TEMP%\stockmate-sources-%RANDOM%.txt"
(for /r src %%F in (*.java) do (
    set "SOURCE=%%F"
    set "SOURCE=!SOURCE:\=/!"
    echo "!SOURCE!"
)) > "%SOURCE_LIST%"

echo.
echo Compiling StockMate...
javac --release 17 -encoding UTF-8 -cp "lib\sqlite-jdbc-3.54.1.0.jar" -d out @"%SOURCE_LIST%"
set "COMPILE_EXIT=%ERRORLEVEL%"
del "%SOURCE_LIST%" >nul 2>&1

if not "%COMPILE_EXIT%"=="0" (
    echo.
    echo ERROR: Compilation failed. Review the messages above.
    pause
    exit /b %COMPILE_EXIT%
)

if /i "%~1"=="--build-only" (
    echo Compilation completed successfully.
    exit /b 0
)

echo.
echo Starting StockMate...
java -cp "out;lib\sqlite-jdbc-3.54.1.0.jar" Main

if errorlevel 1 (
    echo.
    echo StockMate closed with an error.
    pause
)

endlocal

@echo off
REM Pre-commit check script for Android RSS Reader
REM This script runs all architecture guardrail checks before commit

echo ========================================
echo Android RSS Reader - Pre-commit Checks
echo ========================================
echo.

REM Step 1: Run dependency direction checks
echo [1/3] Checking Architecture Dependencies...
call gradlew checkArchitectureDependencies --no-daemon
if %errorlevel% neq 0 (
    echo [FAILED] Architecture dependency checks
    exit /b 1
)
echo [PASSED] Architecture dependency checks
echo.

REM Step 2: Run code style checks
echo [2/3] Checking Code Style (Detekt)...
call gradlew checkCodeStyle --no-daemon
if %errorlevel% neq 0 (
    echo [FAILED] Code style checks
    exit /b 1
)
echo [PASSED] Code style checks
echo.

REM Step 3: Run unit tests
echo [3/3] Running Unit Tests...
call gradlew test --no-daemon
if %errorlevel% neq 0 (
    echo [FAILED] Unit tests
    exit /b 1
)
echo [PASSED] Unit tests
echo.

echo ========================================
echo All pre-commit checks passed!
echo ========================================
echo.
echo You can now commit your changes.
exit /b 0
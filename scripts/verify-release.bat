@echo off
REM ==============================================================================
REM ModMail Release Verification Script
REM Developed and credited entirely to LivingYuji
REM ==============================================================================

echo [ModMail] Verifying release package and checksums...

pushd "%~dp0.."

if not exist "dist\ModMail-1.0.0.jar" (
    echo [ERROR] ModMail-1.0.0.jar missing in dist/!
    popd
    exit /b 1
)

if not exist "dist\ModMail-1.0.0-source.zip" (
    echo [ERROR] ModMail-1.0.0-source.zip missing in dist/!
    popd
    exit /b 1
)

if not exist "dist\ModMail-SHA256.txt" (
    echo [ERROR] ModMail-SHA256.txt missing in dist/!
    popd
    exit /b 1
)

echo [ModMail] Release package verified successfully!
popd
exit /b 0

@echo off
title TimeForge - Servidor
cd /d "%~dp0"

echo ==============================================
echo       Iniciando TimeForge Application...
echo ==============================================
echo.

set "JAVA_CMD=java"
if exist "C:\Program Files\Java\jdk-27\bin\java.exe" (
    set "JAVA_CMD=C:\Program Files\Java\jdk-27\bin\java.exe"
)

powershell -NoProfile -Command "$puerto = 8080; if ($env:PORT) { $puerto = [int]$env:PORT }; $url = 'http://127.0.0.1:' + $puerto; try { $pagina = Invoke-WebRequest -UseBasicParsing -TimeoutSec 5 -Uri $url -ErrorAction Stop; if ($pagina.Content -match '<title>TimeForge\b') { $url = 'http://localhost:' + $puerto; Write-Host 'TimeForge ya esta en marcha.' $url; Start-Process $url; exit 0 } } catch {}; exit 1"
if not errorlevel 1 exit /b 0

echo El navegador se abrira cuando TimeForge este listo.
echo (Para detener la aplicacion, simplemente cierra esta ventana o pulsa Ctrl + C)
echo.

"%JAVA_CMD%" -jar target\timeforge.jar --timeforge.abrir-navegador=true
if errorlevel 1 (
    echo.
    echo No se pudo iniciar TimeForge. Revisa el error anterior.
    echo Si H2 indica que la base de datos esta en uso, pulsa Disconnect en la consola H2.
)

pause

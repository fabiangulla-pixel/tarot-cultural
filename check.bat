@echo off
rem CI local: lint + formato + tests del pipeline; tests Kotlin si hay Gradle/JDK.
setlocal
cd /d "%~dp0"

echo [1/3] ruff check...
python -m ruff check corpus_pipeline || goto :fallo

echo [2/3] ruff format --check...
python -m ruff format --check corpus_pipeline || goto :fallo

echo [3/3] tests del pipeline...
pushd corpus_pipeline
python -m unittest discover -s . -p "test_*.py"
if errorlevel 1 (popd & goto :fallo)
popd

where java >nul 2>nul
if %errorlevel%==0 (
    if exist gradlew.bat (
        echo [extra] tests Kotlin ^(gradlew test^)...
        call gradlew.bat --quiet test || goto :fallo
    ) else (
        echo [AVISO] Hay JDK pero falta el wrapper de Gradle: abre el proyecto en Android Studio una vez.
    )
) else (
    echo [AVISO] Sin JDK en esta maquina: los tests Kotlin se corren en Android Studio.
)

echo.
echo [OK] Todas las verificaciones pasaron.
exit /b 0

:fallo
echo.
echo [FALLO] Revisa la salida anterior.
exit /b 1

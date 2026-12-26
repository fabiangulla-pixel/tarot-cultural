@echo off
rem CI local: delega en scripts\check.py (ruff + tests Python + tests y lint Android).
rem Usa el venv del proyecto si existe; si no, el python del PATH (necesita ruff).
setlocal
cd /d "%~dp0"
set "PY=python"
if defined ARCANAPP_PYTHON set "PY=%ARCANAPP_PYTHON%"
if not defined ARCANAPP_PYTHON if exist "C:\venvs\arcanapp\Scripts\python.exe" set "PY=C:\venvs\arcanapp\Scripts\python.exe"
"%PY%" scripts\check.py %*
exit /b %errorlevel%

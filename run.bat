@echo off
cd /d "%~dp0"
if exist "runtime\bin\javaw.exe" (
  start "" "runtime\bin\javaw.exe" -jar "MOTO6809-rebuilt.jar"
) else (
  echo Java introuvable : installez un JDK 17+ ou gardez le dossier "runtime" a cote de ce fichier.
  pause
)

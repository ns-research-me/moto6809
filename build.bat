@echo off
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
  echo javac introuvable : installez un JDK 17 ou plus et ajoutez-le au PATH.
  exit /b 1
)
if exist "build\classes" rmdir /s /q "build\classes"
mkdir "build\classes"
javac -encoding UTF-8 -d "build\classes" src\swing\*.java
if errorlevel 1 exit /b 1
xcopy /Y /Q resources\* "build\classes\" >nul
jar --create --file "MOTO6809-rebuilt.jar" --main-class swing.Menu -C "build\classes" .
if errorlevel 1 exit /b 1
echo Build OK : MOTO6809-rebuilt.jar

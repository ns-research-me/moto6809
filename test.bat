@echo off
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
  echo javac introuvable : installez un JDK 17 ou plus et ajoutez-le au PATH.
  exit /b 1
)
if not exist "build\classes" (
  call build.bat
  if errorlevel 1 exit /b 1
)
if exist "build\test-classes" rmdir /s /q "build\test-classes"
mkdir "build\test-classes"
javac -encoding UTF-8 -cp "build\classes;MOTO6809-rebuilt.jar" -d "build\test-classes" test\swing\*.java
if errorlevel 1 exit /b 1
java -cp "build\classes;build\test-classes" swing.SimulatorTest
if errorlevel 1 exit /b 1
java -cp "build\classes;build\test-classes" swing.ExamplesCheck
if errorlevel 1 exit /b 1
java -cp "build\classes;build\test-classes" swing.LocalizationTest
if errorlevel 1 exit /b 1
java -cp "build\classes;build\test-classes" swing.GuiSmokeTest

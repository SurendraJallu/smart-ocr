@echo off
setlocal
set "ROOT=%~dp0"
set "TEMP_PROJECT=%TEMP%\smart_ocr_mobile_platforms"

where flutter >nul 2>nul
if errorlevel 1 (
  echo Flutter was not found on PATH. Install Flutter and reopen this terminal.
  exit /b 1
)

if exist "%TEMP_PROJECT%" rmdir /s /q "%TEMP_PROJECT%"
flutter create --project-name smart_ocr_mobile --org com.smartocr --platforms=android,ios "%TEMP_PROJECT%"
if errorlevel 1 exit /b 1

if exist "%ROOT%android" rmdir /s /q "%ROOT%android"
if exist "%ROOT%ios" rmdir /s /q "%ROOT%ios"
xcopy "%TEMP_PROJECT%\android" "%ROOT%android" /E /I /Y >nul
xcopy "%TEMP_PROJECT%\ios" "%ROOT%ios" /E /I /Y >nul
copy /Y "%TEMP_PROJECT%\.metadata" "%ROOT%.metadata" >nul

powershell -NoProfile -Command "$p='%ROOT%android\app\src\main\AndroidManifest.xml'; $x=Get-Content -Raw $p; if($x -notmatch 'android.permission.INTERNET'){ $x=$x -replace '<application','<uses-permission android:name=""android.permission.INTERNET"" />' + [Environment]::NewLine + '<application' }; $x=$x -replace '<application','<application android:usesCleartextTraffic=""true""'; Set-Content -Path $p -Value $x"
if errorlevel 1 exit /b 1
python "%ROOT%scripts\patch_dev_plist.py"
if errorlevel 1 exit /b 1

echo Flutter Android and iOS platform folders generated and configured for local HTTP development.
echo IMPORTANT: These HTTP exceptions are for local development only. Use HTTPS and remove them before production.
echo.
echo Next:
echo   cd /d "%ROOT%"
echo   flutter pub get
echo   flutter analyze
echo   flutter run
endlocal

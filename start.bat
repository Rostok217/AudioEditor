@echo off
setlocal
pushd "%~dp0"

echo Determining configuration...

set "FFMPEG_FULL_PATH=%~dp0tools\ffmpeg.exe"

echo FFMPEG Path: %FFMPEG_FULL_PATH%
echo Starting Audio Editor...

start "" ".\AudioClient\runtime\bin\javaw.exe" ^
    -Dlauncher.ffmpeg.path="%FFMPEG_FULL_PATH%" ^
    -jar .\server.jar

timeout /t 8 >nul

cd AudioClient
if exist "AudioEditor.exe" (
    start /wait "" "AudioEditor.exe"
) else (
    ".\runtime\bin\java.exe" ^
        -Dlauncher.ffmpeg.path="%FFMPEG_FULL_PATH%" ^
        -jar "app\audio-editor-client-1.0.0.jar"
)
cd ..

taskkill /F /IM java.exe >nul 2>&1
taskkill /F /IM javaw.exe >nul 2>&1
taskkill /F /IM AudioEditor.exe >nul 2>&1

popd
exit
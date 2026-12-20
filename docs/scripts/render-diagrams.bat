@echo off
setlocal
chcp 65001 > nul
pushd "%~dp0"

if "%PLANTUML_JAR%"=="" set "PLANTUML_JAR=plantuml.jar"
if not exist "%PLANTUML_JAR%" (
    if exist "..\..\plantuml.jar" (
        set "PLANTUML_JAR=..\..\plantuml.jar"
    ) else (
        echo [ERROR] Khong tim thay file PlantUML JAR tai: "%PLANTUML_JAR%"
        echo Vui long tai plantuml.jar va dat tai thu muc goc du an ^(plantuml.jar^) hoac thiet lap bien moi truong PLANTUML_JAR.
        echo Vi du: set "PLANTUML_JAR=C:\tools\plantuml.jar"
        popd
        exit /b 1
    )
)

echo Dang render so do PlantUML voi UTF-8...
java "-Dfile.encoding=UTF-8" -jar "%PLANTUML_JAR%" -charset UTF-8 "..\plantuml\*.puml" -o ..\diagrams
if errorlevel 1 (
    echo [ERROR] Render so do PlantUML that bai. Vui long kiem tra Java va cau hinh PlantUML.
    popd
    exit /b 1
)

echo Hoan tat! Anh PNG da duoc xuat vao thu muc docs\diagrams\
popd
endlocal

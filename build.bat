@echo off
echo 正在编译 "遗迹之眼" 游戏...

if not exist "bin" mkdir bin

javac -encoding UTF-8 -d bin src\com\ruinseye\*.java

if %errorlevel% neq 0 (
    echo 编译失败！
    pause
    exit /b 1
)

echo 编译成功！
echo.
echo 按任意键开始游戏...
pause > nul

java -cp bin com.ruinseye.Game

pause

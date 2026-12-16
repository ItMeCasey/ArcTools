@echo off
rem Opens Minecraft 26.3 with Arc Tools and JEI in a world set up for trying the tools. The world is rebuilt each time.
title Arc Tools
set ARCTOOLS_PLAY=1
set "PATH=%ProgramFiles%\Git\usr\bin;%PATH%"
rem Test runs mute the game through options.txt; playing needs the sound back.
powershell -NoProfile -Command "$f = '%~dp0neoforge-26.3\run\options.txt'; if (Test-Path $f) { (Get-Content $f) -notmatch '^soundCategory_' | Set-Content $f }"
cd /d "%~dp0neoforge-26.3"
"%ProgramFiles%\Git\usr\bin\bash.exe" "%USERPROFILE:\=/%/.claude/tools/gradle-slot.sh" ./gradlew runClient -PdevTools -PdevMods=jei --no-daemon
if errorlevel 1 pause

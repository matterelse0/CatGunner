#!/usr/bin/env bash
# Запуск десктоп-версии: ./desktop/run.sh (нужен JDK 11+)
set -e
cd "$(dirname "$0")/.."
rm -rf desktop/build
mkdir -p desktop/build
find app/src/main/java desktop/src -name "*.java" ! -name "MainActivity.java" > /tmp/catforest_sources.txt
javac -encoding UTF-8 -d desktop/build @/tmp/catforest_sources.txt
echo "Сборка OK, запускаю игру..."
java -Xss4m -cp desktop/build com.catforest.desktop.DesktopLauncher

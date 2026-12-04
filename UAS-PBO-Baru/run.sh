#!/bin/sh
set -e
mkdir -p out out/web lib
javac -encoding UTF-8 -d out $(find src -name "*.java")
cp web/index.html out/web/index.html
case "$1" in
  test)
    java -cp "out:lib/*" foodrescue.test.TestRunner
    java -cp "out:lib/*" foodrescue.test.WebApiTest
    ;;
  demo) java -cp "out:lib/*" foodrescue.app.Main demo ;;
  cli)  java -cp "out:lib/*" foodrescue.app.Main ;;
  *)    java -cp "out:lib/*" foodrescue.web.FoodRescueWebApp ;;
esac

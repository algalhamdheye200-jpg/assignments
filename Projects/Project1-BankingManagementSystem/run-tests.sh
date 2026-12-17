#!/bin/sh
# macOS / Linux version of run-tests.ps1
set -e
cd "$(dirname "$0")"
SERVER=${SERVER:-jdbc:mysql://localhost:3306}; DBUSER=${DBUSER:-root}; DBPASS=${DBPASS:-root}
JAR=lib/mysql-connector-j-8.0.33.jar
if [ ! -f "$JAR" ]; then
  mkdir -p lib
  curl -fsSL -o "$JAR" https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar
fi
javac --release 8 -Xlint:-options -cp "$JAR" -d out-test $(find src test -name "*.java")
java -Dtest.server.url="$SERVER" -Dtest.user="$DBUSER" -Dtest.password="$DBPASS" -cp "out-test:resources:$JAR" com.banking.BankingSystemTest

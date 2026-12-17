#!/bin/sh
# macOS / Linux version of run-tests.ps1
set -e
cd "$(dirname "$0")"
SERVER=${SERVER:-jdbc:mysql://localhost:3306}; DBUSER=${DBUSER:-root}; DBPASS=${DBPASS:-root}
JAR=lib/mysql-connector-j-8.0.33.jar
JUNIT=lib/junit-platform-console-standalone-1.10.2.jar
mkdir -p lib
[ -f "$JAR" ] || curl -fsSL -o "$JAR" https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar
[ -f "$JUNIT" ] || curl -fsSL -o "$JUNIT" https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar
javac --release 8 -Xlint:-options -cp "$JAR:$JUNIT" -d out-test $(find src test -name "*.java")
java -Dtest.server.url="$SERVER" -Dtest.user="$DBUSER" -Dtest.password="$DBPASS" -jar "$JUNIT" \
  --class-path "out-test:resources:$JAR" --select-class com.banking.BankingSystemTest --details=tree --disable-banner

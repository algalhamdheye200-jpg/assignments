# Compiles the app and the JUnit 5 test suite, then runs the tests against MySQL.
# The tests create their own database (banking_test_db); banking_db is not touched.
# Override the server with: .\run-tests.ps1 -User root -Password secret -Server jdbc:mysql://localhost:3306
param([string]$Server = "jdbc:mysql://localhost:3306", [string]$User = "root", [string]$Password = "root")
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
$jar = "lib\mysql-connector-j-8.0.33.jar"
$junit = "lib\junit-platform-console-standalone-1.10.2.jar"
New-Item -ItemType Directory -Force lib | Out-Null
if (-not (Test-Path $jar)) {
    Invoke-WebRequest "https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar" -OutFile $jar
}
if (-not (Test-Path $junit)) {
    Invoke-WebRequest "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar" -OutFile $junit
}
Get-ChildItem src, test -Recurse -Filter *.java | ForEach-Object { $_.FullName } | Set-Content files.txt
javac --release 8 -Xlint:-options -cp "$jar;$junit" -d out-test "@files.txt"
if ($LASTEXITCODE -ne 0) { exit 1 }
java "-Dtest.server.url=$Server" "-Dtest.user=$User" "-Dtest.password=$Password" -jar $junit `
    --class-path "out-test;resources;$jar" --select-class com.banking.BankingSystemTest --details=tree --disable-banner
exit $LASTEXITCODE

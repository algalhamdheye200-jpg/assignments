# Compiles and starts the Banking Management System (no Maven needed).
# Needs JDK 8+ and MySQL with sql/schema.sql applied (see README).
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
$jar = "lib\mysql-connector-j-8.0.33.jar"
if (-not (Test-Path $jar)) {
    New-Item -ItemType Directory -Force lib | Out-Null
    Invoke-WebRequest "https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar" -OutFile $jar
}
Get-ChildItem src -Recurse -Filter *.java | ForEach-Object { $_.FullName } | Set-Content files.txt
javac --release 8 -Xlint:-options -d out "@files.txt"
if ($LASTEXITCODE -ne 0) { exit 1 }
java -cp "out;resources;$jar" com.banking.Main

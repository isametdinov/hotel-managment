# Runs the unit, persistence and concurrency test suites.
$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
try {
    mvn test
    if ($LASTEXITCODE -ne 0) { throw "Tests failed with code $LASTEXITCODE." }
}
finally {
    Pop-Location
}

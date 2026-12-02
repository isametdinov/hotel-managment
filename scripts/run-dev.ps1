# Runs the desktop application from source with the JavaFX Maven plugin.
$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
try {
    mvn javafx:run
    if ($LASTEXITCODE -ne 0) { throw "The application exited with code $LASTEXITCODE." }
}
finally {
    Pop-Location
}

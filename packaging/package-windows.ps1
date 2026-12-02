<#
.SYNOPSIS
    Builds the HotelBookingApp Windows application image and, optionally, an EXE installer.

.DESCRIPTION
    Runs the test suite, builds the jar, collects runtime dependencies and calls jpackage.
    The application image is written to target\dist\HotelBookingApp.
    The EXE installer additionally requires WiX (jpackage --type exe) and is written to target\dist.

.PARAMETER Installer
    Also build an EXE installer. Requires WiX Toolset to be installed.

.EXAMPLE
    packaging\package-windows.ps1

.EXAMPLE
    packaging\package-windows.ps1 -Installer
#>
param(
    [switch]$Installer
)

$ErrorActionPreference = "Stop"

$appName = "HotelBookingApp"
$appVersion = "1.0.0"
$mainClass = "com.example.hotelbooking.Launcher"
$mainJar = "hotel-booking-app.jar"
$vendor = "Hotel Booking"
$description = "Hotel room booking desktop application for reception staff"

$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
try {
    if (-not (Get-Command jpackage -ErrorAction SilentlyContinue)) {
        throw "jpackage was not found. Install JDK 17 or newer and make sure its bin directory is on PATH."
    }
    if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
        throw "mvn was not found. Install Maven and make sure it is on PATH."
    }

    $inputDirectory = Join-Path $projectRoot "target\package-input"
    $destination = Join-Path $projectRoot "target\dist"
    New-Item -ItemType Directory -Force -Path $inputDirectory | Out-Null
    New-Item -ItemType Directory -Force -Path $destination | Out-Null

    Write-Host "1/4 Running tests and building the jar..." -ForegroundColor Cyan
    mvn -B clean package
    if ($LASTEXITCODE -ne 0) { throw "mvn clean package failed." }

    Write-Host "2/4 Collecting runtime dependencies..." -ForegroundColor Cyan
    mvn -B dependency:copy-dependencies "-DincludeScope=runtime" "-DoutputDirectory=$inputDirectory"
    if ($LASTEXITCODE -ne 0) { throw "Collecting runtime dependencies failed." }
    Copy-Item -Path (Join-Path $projectRoot "target\$mainJar") -Destination $inputDirectory -Force

    Write-Host "3/4 Building the application image with jpackage..." -ForegroundColor Cyan
    jpackage `
        --type app-image `
        --name $appName `
        --app-version $appVersion `
        --vendor $vendor `
        --description $description `
        --input $inputDirectory `
        --main-jar $mainJar `
        --main-class $mainClass `
        --dest $destination
    if ($LASTEXITCODE -ne 0) { throw "jpackage app-image failed." }

    if ($Installer) {
        Write-Host "4/4 Building the EXE installer (requires WiX)..." -ForegroundColor Cyan
        jpackage `
            --type exe `
            --name $appName `
            --app-version $appVersion `
            --vendor $vendor `
            --description $description `
            --input $inputDirectory `
            --main-jar $mainJar `
            --main-class $mainClass `
            --dest $destination `
            --win-shortcut `
            --win-menu `
            --win-per-user-install `
            --win-upgrade-uuid "8f3a5c92-4b6d-4c1e-9a71-3d2c5e7b9f40"
        if ($LASTEXITCODE -ne 0) { throw "jpackage exe failed. Is the WiX Toolset installed?" }
        Write-Host "Installer written to $destination" -ForegroundColor Green
    }
    else {
        Write-Host "Application image written to $destination\$appName\$appName.exe" -ForegroundColor Green
    }

    Write-Host ""
    Write-Host "The database is stored outside the installation folder:" -ForegroundColor Yellow
    Write-Host "  %LOCALAPPDATA%\HotelBookingApp\hotel-booking.db"
}
finally {
    Pop-Location
}

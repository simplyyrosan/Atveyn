# Atveyn Alpha Emulator Launcher & Installer
# Updated automatically with the latest alpha release build.

$ErrorActionPreference = "Stop"

$AVD_NAME = "AtveynTestDevice"
$LATEST_ALPHA_TAG = "v1.81-alpha.2"
$LATEST_ALPHA_APK = "app\build\outputs\apk\release\alpha_1.81-alpha.2.apk"

$ANDROID_HOME = "C:\Users\rosan\android-sdk"
$ADB = "$ANDROID_HOME\platform-tools\adb.exe"
$EMULATOR = "$ANDROID_HOME\emulator\emulator.exe"

Write-Host "=== Atveyn Alpha Emulator Runner ($LATEST_ALPHA_TAG) ===" -ForegroundColor Cyan

# 1. Start AtveynTestDevice if no emulator/device is connected
$devices = & $ADB devices | Where-Object { $_ -match "\bdevice\b" -and $_ -notmatch "List of devices" }
if (-not $devices) {
    Write-Host "Starting emulator: $AVD_NAME..." -ForegroundColor Green
    Start-Process $EMULATOR -ArgumentList "-avd $AVD_NAME -no-audio"
    Write-Host "Waiting for device to boot..." -ForegroundColor Cyan
    & $ADB wait-for-device
    while (((& $ADB shell getprop sys.boot_completed) -join "").Trim() -ne "1") {
        Start-Sleep -Seconds 2
    }
    Start-Sleep -Seconds 2
    Write-Host "Emulator booted!" -ForegroundColor Green
} else {
    Write-Host "Using running Android device/emulator." -ForegroundColor Green
}

# 2. Resolve local alpha APK or download latest alpha pre-release from GitHub
$apkToInstall = Join-Path $PSScriptRoot $LATEST_ALPHA_APK
if (-not (Test-Path $apkToInstall)) {
    Write-Host "Local APK not found at $LATEST_ALPHA_APK. Fetching latest alpha from GitHub..." -ForegroundColor Yellow
    $releases = Invoke-RestMethod -Uri "https://api.github.com/repos/simplyyrosan/Atveyn/releases?per_page=10" -Headers @{ "User-Agent" = "Atveyn-Alpha-Runner" }
    $alphaRelease = $releases | Where-Object { $_.prerelease -eq $true -and -not $_.draft } | Select-Object -First 1
    $apkAsset = $alphaRelease.assets | Where-Object { $_.name -like "*.apk" } | Select-Object -First 1
    if (-not $apkAsset) {
        throw "No alpha APK asset found on GitHub Releases."
    }
    $outDir = Split-Path $apkToInstall -Parent
    New-Item -ItemType Directory -Force -Path $outDir | Out-Null
    $apkToInstall = Join-Path $outDir $apkAsset.name
    Write-Host "Downloading $($apkAsset.name)..." -ForegroundColor Cyan
    Invoke-WebRequest -Uri $apkAsset.browser_download_url -OutFile $apkToInstall
}

# 3. Install & Launch
Write-Host "Installing $(Split-Path $apkToInstall -Leaf)..." -ForegroundColor Cyan
& $ADB install -r $apkToInstall

Write-Host "Launching Atveyn Alpha..." -ForegroundColor Green
& $ADB shell am start -n com.atveyn.app/.MainActivity
Write-Host "Done! Atveyn Alpha ($LATEST_ALPHA_TAG) is running on $AVD_NAME." -ForegroundColor Green

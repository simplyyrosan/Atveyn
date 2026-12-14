# Start AtveynTestDevice Emulator Only (No App Download/Install)
$ErrorActionPreference = "Stop"

$AVD_NAME = "AtveynTestDevice"
$ANDROID_HOME = "C:\Users\rosan\android-sdk"
$ADB = "$ANDROID_HOME\platform-tools\adb.exe"
$EMULATOR = "$ANDROID_HOME\emulator\emulator.exe"

$devices = & $ADB devices | Where-Object { $_ -match "\bdevice\b" -and $_ -notmatch "List of devices" }
if ($devices) {
    Write-Host "Emulator/device is already running." -ForegroundColor Green
    exit 0
}

Write-Host "Starting emulator: $AVD_NAME..." -ForegroundColor Cyan
Start-Process $EMULATOR -ArgumentList "-avd $AVD_NAME -no-audio"

Write-Host "Waiting for $AVD_NAME to boot..." -ForegroundColor Cyan
& $ADB wait-for-device
while (((& $ADB shell getprop sys.boot_completed) -join "").Trim() -ne "1") {
    Start-Sleep -Seconds 2
}
Write-Host "$AVD_NAME is ready!" -ForegroundColor Green

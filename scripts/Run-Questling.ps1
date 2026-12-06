# Launch the installed app on a Windows Android emulator. This does not clear app data.
param([string]$SdkPath = $env:ANDROID_HOME, [string]$AvdName = 'Questling_Demo')
$ErrorActionPreference = 'Stop'
$questRoot = Split-Path $PSScriptRoot -Parent
if (-not $SdkPath -and (Test-Path (Join-Path $questRoot 'local.properties'))) {
    $questLine = Get-Content (Join-Path $questRoot 'local.properties') | Where-Object { $_ -like 'sdk.dir=*' } | Select-Object -First 1
    if ($questLine) { $SdkPath = $questLine.Substring(8) }
}
if (-not $SdkPath) { $SdkPath = Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
$questAdb = Join-Path $SdkPath 'platform-tools/adb.exe'
$questEmulator = Join-Path $SdkPath 'emulator/emulator.exe'
if (-not (Test-Path $questAdb)) { throw 'Install Android Studio and its SDK, or pass -SdkPath. See README.md.' }
$questPreparedAvds = Join-Path (Split-Path $questRoot -Parent) 'tmp/questling-tools/android-user/avd'
if (Test-Path $questPreparedAvds) { $env:ANDROID_AVD_HOME = $questPreparedAvds }
$env:ANDROID_HOME = $SdkPath
$questDevice = (& $questAdb devices | Select-String '^emulator-\d+\s+device' | Select-Object -First 1)
if (-not $questDevice) {
    # User-run interactive launcher: the emulator window is the intended result.
    Start-Process -FilePath $questEmulator -ArgumentList @('-avd',$AvdName,'-no-snapshot','-gpu','swiftshader') -WindowStyle Normal
    & $questAdb wait-for-device
    do { Start-Sleep -Seconds 2; $questBoot = & $questAdb shell getprop sys.boot_completed } until ($questBoot.Trim() -eq '1')
    $questDevice = (& $questAdb devices | Select-String '^emulator-\d+\s+device' | Select-Object -First 1)
}
$questSerial = ($questDevice.Line -split '\s+')[0]
$questApk = Join-Path $questRoot 'distribution/Questling.apk'
if (-not (Test-Path $questApk)) { $questApk = Join-Path $questRoot 'app/build/outputs/apk/debug/app-debug.apk' }
& $questAdb -s $questSerial install -r $questApk
if ($LASTEXITCODE -ne 0) { throw 'APK installation failed.' }
& $questAdb -s $questSerial shell am start -n 'edu.wichita.questling/.MainActivity'

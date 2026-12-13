param(
    [switch]$ForceBuild
)

$ErrorActionPreference = "Stop"

if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    $candidates = @(
        "C:\Program Files\Android\Android Studio\jbr",
        "C:\Program Files\JetBrains\IntelliJ IDEA 2026.3.0.1\jbr",
        "$env:USERPROFILE\.jdks\openjdk-27.0.1.1"
    )
    foreach ($c in $candidates) {
        if (Test-Path "$c\bin\java.exe") {
            $env:JAVA_HOME = $c
            break
        }
    }
}
if (-not $env:JAVA_HOME) {
    Write-Error "JAVA_HOME not found. Set JAVA_HOME to JDK 17+ or Android Studio JBR."
}

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "$env:LOCALAPPDATA\Android\Sdk" }
$adb = "$sdk\platform-tools\adb.exe"
$emu = "$sdk\emulator\emulator.exe"
$apk = "$PSScriptRoot\customer-android\app\build\outputs\apk\debug\app-debug.apk"

$needsBuild = $ForceBuild -or -not (Test-Path $apk)
if (-not $needsBuild) {
    $apkTime = (Get-Item $apk).LastWriteTimeUtc
    $newer = Get-ChildItem "$PSScriptRoot\customer-android\app\src", "$PSScriptRoot\customer-android\app\build.gradle.kts" -Recurse -File -ErrorAction SilentlyContinue |
        Where-Object { $_.LastWriteTimeUtc -gt $apkTime } |
        Select-Object -First 1
    if ($newer) { $needsBuild = $true }
}

if ($needsBuild) {
    Write-Host "Building Customer Android debug APK..."
    Push-Location "$PSScriptRoot\customer-android"
    & ".\gradlew.bat" assembleDebug
    if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }
    Pop-Location
} else {
    Write-Host "Debug APK is up-to-date; skipping Gradle build (pass -ForceBuild to rebuild)."
}

$devices = & $adb devices | Select-String "\tdevice$"
if (-not $devices) {
    $avd = (& $emu -list-avds | Select-Object -First 1)
    if (-not $avd) {
        Write-Error "No Android device connected and no AVD found. Create an AVD in Android Studio."
    }
    Write-Host "Starting Android emulator ($avd)..."
    Start-Process -FilePath $emu -ArgumentList "-avd $avd"
    & $adb wait-for-device
    $tries = 0
    while ((& $adb shell getprop sys.boot_completed 2>$null).Trim() -ne "1" -and $tries -lt 60) {
        Start-Sleep -Seconds 2
        $tries++
    }
}

Write-Host "Installing APK..."
& $adb install -r $apk
Write-Host "Launching DriveRent Customer App..."
& $adb shell am start -n "com.driverent.customer/.ui.onboarding.OnboardingActivity"

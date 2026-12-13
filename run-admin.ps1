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
    Write-Error "JAVA_HOME not found. Set JAVA_HOME to JDK 21+ or Android Studio JBR."
}
& "$PSScriptRoot\gradlew.bat" :admin-desktop:run

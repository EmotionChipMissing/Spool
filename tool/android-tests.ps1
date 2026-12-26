$ErrorActionPreference = 'Stop'
if (!$env:MOI_SOURCE -or !$env:MOI_SDK) { throw 'Set MOI_SOURCE and MOI_SDK to the Moi 2.4.0 source and SDK paths.' }
$prior = @($env:GRADLE_USER_HOME,$env:ANDROID_HOME,$env:ANDROID_SDK_ROOT,$env:JAVA_HOME)
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    $env:GRADLE_USER_HOME = Join-Path $env:MOI_SDK 'gradle-home'
    $env:ANDROID_HOME = Join-Path $env:MOI_SDK 'android'
    $env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
    $env:JAVA_HOME = Join-Path $env:MOI_SDK 'jdk17.0.21_1'
    $cache = Join-Path $env:MOI_SDK 'spool-verify'
    & "$env:MOI_SDK/gradle-8.11.1/bin/gradle.bat" -p verification --project-cache-dir $cache --rerun-tasks testDebugUnitTest
    if ($LASTEXITCODE) {throw 'Local Android renderer tests failed.'}
} finally {
    $env:GRADLE_USER_HOME,$env:ANDROID_HOME,$env:ANDROID_SDK_ROOT,$env:JAVA_HOME = $prior
    Pop-Location
}

<#
dev.ps1 - Unified entry point for CloudPivot Android emulator development workflow.
Usage:
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 check
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 start   [-Headless]
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 build   [-Flavor debug|release] [-Publish]
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 install [-Flavor debug|release] [-ApkPath <file>]
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 launch  [-Package <pkg>] [-WaitSec 10]
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 screenshot [-Name <label>]
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 logs    [-Tag <label>]
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 test    [-Flavor debug|release] [-Headless]
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 regression [-Flavor debug|release] [-Headless]
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 stop
  powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 validate
Exit codes: 0 = PASS, 1 = FAIL, 2 = BLOCKED (e.g. no hardware acceleration / device offline).
#>
param(
    [Parameter(Position = 0)]
    [ValidateSet("check", "start", "build", "install", "launch", "screenshot", "logs", "test", "regression", "stop", "validate")]
    [string]$Action = "check",
    [ValidateSet("debug", "release")]
    [string]$Flavor = "debug",
    [string]$SdkRoot = "",
    [string]$ProjectRoot = "",
    [string]$Serial = "emulator-5554",
    [string]$AvdName = "CloudPivot_Dev_API35",
    [string]$ApkPath = "",
    [string]$Package = "com.quanlian.office.debug",
    [string]$Activity = "com.quanlian.office.SplashActivity",
    [string]$Name = "shot",
    [string]$Tag = "app",
    [int]$TimeoutSec = 420,
    [int]$WaitSec = 10,
    [switch]$Headless,
    [switch]$Publish
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot

function Get-FlavorApkPath {
    param([string]$FlavorName)
    if ($FlavorName -eq "release") {
        return (Join-Path $cfg.ProjectRoot "app\build\outputs\apk\release\app-release.apk")
    }
    return (Join-Path $cfg.ProjectRoot "app\build\outputs\apk\debug\app-debug.apk")
}

Write-Output ("[DEV] action={0} flavor={1} sdk={2} serial={3}" -f $Action, $Flavor, $cfg.SdkRoot, $Serial)

switch ($Action) {
    "validate" {
        $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "validate-scripts.ps1" -Parameters @{}
        exit $code
    }
    "check" {
        $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "check-environment.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; ProjectRoot = $cfg.ProjectRoot }
        exit $code
    }
    "start" {
        $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "start-emulator.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; AvdName = $AvdName; Serial = $Serial; TimeoutSec = $TimeoutSec; Headless = $Headless }
        exit $code
    }
    "build" {
        if ($Flavor -eq "release") {
            $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "build-release.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; ProjectRoot = $cfg.ProjectRoot; Publish = $Publish }
        } else {
            $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "build-debug.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; ProjectRoot = $cfg.ProjectRoot }
        }
        exit $code
    }
    "install" {
        $targetApk = $ApkPath
        if ([string]::IsNullOrWhiteSpace($targetApk)) { $targetApk = Get-FlavorApkPath -FlavorName $Flavor }
        $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "install-app.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; ApkPath = $targetApk }
        exit $code
    }
    "launch" {
        $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "launch-app.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; Package = $Package; Activity = $Activity; WaitSec = $WaitSec }
        exit $code
    }
    "screenshot" {
        $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "capture-screenshots.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; Name = $Name }
        exit $code
    }
    "logs" {
        $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "collect-logs.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; Tag = $Tag }
        exit $code
    }
    "test" {
        $targetApk = Get-FlavorApkPath -FlavorName $Flavor
        if ($Flavor -eq "release") {
            $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "run-tests.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; AvdName = $AvdName; ApkPath = $targetApk; TimeoutSec = $TimeoutSec; Headless = $Headless }
        } else {
            $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "run-tests.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; AvdName = $AvdName; ApkPath = $targetApk; TimeoutSec = $TimeoutSec; Headless = $Headless }
        }
        exit $code
    }
    "regression" {
        Write-Output "`n==> build ($Flavor)"
        if ($Flavor -eq "release") {
            $buildCode = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "build-release.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; ProjectRoot = $cfg.ProjectRoot }
        } else {
            $buildCode = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "build-debug.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; ProjectRoot = $cfg.ProjectRoot }
        }
        if ($buildCode -ne 0) { Write-Output ("[FAIL] regression aborted: build exit {0}" -f $buildCode); exit $buildCode }

        Write-Output "`n==> emulator smoke (run-tests.ps1)"
        $targetApk = Get-FlavorApkPath -FlavorName $Flavor
        $testCode = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "run-tests.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; AvdName = $AvdName; ApkPath = $targetApk; TimeoutSec = $TimeoutSec; Headless = $Headless }
        if ($testCode -eq 0) { Write-Output "RESULT=PASS"; exit 0 }
        if ($testCode -eq 2) { Write-Output "RESULT=BLOCKED"; exit 2 }
        Write-Output "RESULT=FAIL"
        exit 1
    }
    "stop" {
        $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName "stop-emulator.ps1" -Parameters @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; AvdName = $AvdName }
        exit $code
    }
}

Write-Output ("[FAIL] unknown action: {0}" -f $Action)
exit 1

<#
collect-logs.ps1 - Collect logcat from the target device into a file.
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/collect-logs.ps1 -Tag smoke
Exits:  0 = logs collected, 1 = failed, 2 = BLOCKED (device offline).
#>
param(
    [string]$SdkRoot = "",
    [string]$Serial = "emulator-5554",
    [string]$LogDir = "",
    [string]$Tag = "app",
    [string]$ProjectRoot = ""
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot
if ([string]::IsNullOrWhiteSpace($LogDir)) { $LogDir = Join-Path $cfg.ProjectRoot "artifacts\logs" }

if (-not (Test-Path -LiteralPath $cfg.Adb)) { Write-Output ("[FAIL] adb missing: {0}" -f $cfg.Adb); exit 1 }
if (-not (Test-AdbDeviceOnline -Adb $cfg.Adb -Serial $Serial)) {
    Write-Output ("[BLOCKED] device '{0}' is not online (adb get-state != device)" -f $Serial)
    exit 2
}

New-Item -ItemType Directory -Force -Path $LogDir | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$out = Join-Path $LogDir ("logcat-{0}-{1}.txt" -f $Tag, $stamp)

$r = Invoke-ProcessCapture -FilePath $cfg.Adb -ArgumentList @("-s", $Serial, "logcat", "-d", "-v", "threadtime") -TimeoutSec 60
if ($r.TimedOut) { Write-Output "[FAIL] logcat timed out"; exit 1 }
if ($r.ExitCode -ne 0) {
    Write-Output ("[FAIL] logcat failed (exit {0}): {1}" -f $r.ExitCode, $r.StdErr.Trim())
    exit 1
}
$text = $r.StdOut
if ($null -eq $text) { $text = "" }
[System.IO.File]::WriteAllText($out, $text, (New-Object System.Text.UTF8Encoding($false)))
$lines = ($text -split "`n").Count
Write-Output ("[OK] logcat saved: {0} ({1} lines)" -f $out, $lines)
exit 0

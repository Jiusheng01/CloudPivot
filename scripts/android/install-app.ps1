<#
install-app.ps1 - Install an APK to the target Android device/emulator.
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/install-app.ps1 -ApkPath <file>
Exits:  0 = installed, 1 = failed, 2 = BLOCKED (device offline / not found).
#>
param(
    [string]$SdkRoot = "",
    [string]$Serial = "emulator-5554",
    [Parameter(Mandatory = $true)][string]$ApkPath,
    [int]$TimeoutSec = 180,
    [string]$ProjectRoot = ""
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot

if (-not (Test-Path -LiteralPath $cfg.Adb)) { Write-Output ("[FAIL] adb missing: {0}" -f $cfg.Adb); exit 1 }
if (-not (Test-Path -LiteralPath $ApkPath)) { Write-Output ("[FAIL] APK not found: {0}" -f $ApkPath); exit 1 }
if (-not (Test-AdbDeviceOnline -Adb $cfg.Adb -Serial $Serial)) {
    Write-Output ("[BLOCKED] device '{0}' is not online (adb get-state != device)" -f $Serial)
    exit 2
}

Write-Output ("[INSTALL] {0} -> {1}" -f $ApkPath, $Serial)
$r = Invoke-ProcessCapture -FilePath $cfg.Adb -ArgumentList @("-s", $Serial, "install", "-r", "-d", $ApkPath) -TimeoutSec $TimeoutSec
if (-not [string]::IsNullOrWhiteSpace($r.StdOut)) { Write-Output $r.StdOut.Trim() }
if (-not [string]::IsNullOrWhiteSpace($r.StdErr)) { Write-Output $r.StdErr.Trim() }
if ($r.TimedOut) { Write-Output ("[FAIL] install timed out after {0}s" -f $TimeoutSec); exit 1 }
if ($r.ExitCode -eq 0 -and ($r.StdOut + $r.StdErr) -match 'Success') {
    Write-Output "[OK] install succeeded"
    exit 0
}
Write-Output ("[FAIL] install failed (exit {0})" -f $r.ExitCode)
exit 1

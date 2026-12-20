<#
launch-app.ps1 - Launch app on target device and verify the process is alive.
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/launch-app.ps1 [-Package <pkg>] [-Activity <act>]
Exits:  0 = launched, 1 = failed, 2 = BLOCKED (device offline).
#>
param(
    [string]$SdkRoot = "",
    [string]$Serial = "emulator-5554",
    [string]$Package = "com.quanlian.office.debug",
    [string]$Activity = "com.quanlian.office.SplashActivity",
    [int]$WaitSec = 10,
    [string]$ProjectRoot = ""
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot

if (-not (Test-Path -LiteralPath $cfg.Adb)) { Write-Output ("[FAIL] adb missing: {0}" -f $cfg.Adb); exit 1 }
if (-not (Test-AdbDeviceOnline -Adb $cfg.Adb -Serial $Serial)) {
    Write-Output ("[BLOCKED] device '{0}' is not online (adb get-state != device)" -f $Serial)
    exit 2
}

$component = "{0}/{1}" -f $Package, $Activity
Write-Output ("[LAUNCH] {0} on {1}" -f $component, $Serial)
$start = Invoke-ProcessCapture -FilePath $cfg.Adb -ArgumentList @("-s", $Serial, "shell", "am", "start", "-W", "-n", $component) -TimeoutSec 40
$combined = ($start.StdOut + "`n" + $start.StdErr).Trim()
if ($combined.Length -gt 0) { Write-Output $combined }
if ($start.TimedOut) { Write-Output "[FAIL] am start timed out"; exit 1 }
if ($start.ExitCode -ne 0 -or $combined -match '(?im)^\s*Error:|Exception|does not exist|Unable to find') {
    Write-Output ("[FAIL] am start failed (exit {0})" -f $start.ExitCode)
    exit 1
}

$pidValue = ""
for ($i = 0; $i -lt $WaitSec; $i++) {
    $p = Invoke-ProcessCapture -FilePath $cfg.Adb -ArgumentList @("-s", $Serial, "shell", "pidof", $Package) -TimeoutSec 15
    if ($p.ExitCode -eq 0 -and -not [string]::IsNullOrWhiteSpace($p.StdOut)) {
        $pidValue = $p.StdOut.Trim()
        break
    }
    Start-Sleep -Seconds 1
}
if ([string]::IsNullOrWhiteSpace($pidValue)) {
    Write-Output ("[FAIL] process {0} not running within {1}s" -f $Package, $WaitSec)
    exit 1
}
Write-Output ("[OK] {0} running (pid {1})" -f $Package, $pidValue)
exit 0

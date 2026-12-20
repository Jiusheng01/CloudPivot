<#
stop-emulator.ps1 - Stop the target emulator for the given AVD (adb emu kill; falls back to process stop).
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/stop-emulator.ps1 [-Serial emulator-5554]
Exits:  0 = stopped or nothing running, 1 = error.
#>
param(
    [string]$SdkRoot = "",
    [string]$Serial = "emulator-5554",
    [string]$AvdName = "CloudPivot_Dev_API35",
    [string]$ProjectRoot = ""
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot

if (-not (Test-Path -LiteralPath $cfg.Adb)) { Write-Output ("[FAIL] adb missing: {0}" -f $cfg.Adb); exit 1 }
if (-not (Test-IsEmulatorSerial -Serial $Serial)) {
    Write-Output ("[FAIL] Serial '{0}' is not an emulator serial; refusing to stop physical devices" -f $Serial)
    exit 1
}

$stopped = $false
if (Test-AdbDeviceOnline -Adb $cfg.Adb -Serial $Serial) {
    [void](Invoke-ProcessCapture -FilePath $cfg.Adb -ArgumentList @("-s", $Serial, "emu", "kill") -TimeoutSec 15)
    Write-Output ("[OK] sent 'emu kill' to {0}" -f $Serial)
    $stopped = $true
    for ($i = 0; $i -lt 10; $i++) {
        Start-Sleep -Seconds 1
        $devs = Get-AdbDeviceStates -Adb $cfg.Adb
        $still = $devs | Where-Object { $_.Serial -eq $Serial }
        if (-not $still) { break }
    }
}

$leftover = @()
try {
    $leftover = Get-CimInstance Win32_Process -ErrorAction SilentlyContinue | Where-Object {
        ($_.Name -match '^(qemu-system|emulator)') -and ($_.CommandLine -like ("*" + $AvdName + "*"))
    }
} catch { }
if ($leftover -and @($leftover).Count -gt 0) {
    foreach ($p in $leftover) {
        try { Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue } catch { }
    }
    Write-Output ("[OK] stopped {0} emulator process(es) for AVD {1}" -f @($leftover).Count, $AvdName)
    $stopped = $true
}

if (-not $stopped) { Write-Output ("[WARN] no running emulator found for {0}" -f $Serial) }
exit 0

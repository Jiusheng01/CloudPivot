<#
check-emulator.ps1 - Check emulator binary, acceleration backend, target AVD and devices.
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/check-emulator.ps1 [-AvdName <name>]
Exits:  0 = emulator binary + AVD available (acceleration reported separately), 1 = missing.
#>
param(
    [string]$SdkRoot = "",
    [string]$AvdName = "CloudPivot_Dev_API35",
    [string]$ProjectRoot = ""
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot
if ([string]::IsNullOrWhiteSpace($AvdName)) { $AvdName = $cfg.AvdName }

if (-not (Test-Path -LiteralPath $cfg.Emulator)) {
    Write-Output ("[FAIL] emulator binary missing: {0}" -f $cfg.Emulator)
    exit 1
}
if (-not (Test-Path -LiteralPath $cfg.Adb)) {
    Write-Output ("[FAIL] adb missing: {0}" -f $cfg.Adb)
    exit 1
}

Write-Output ("[INFO] emulator: {0}" -f $cfg.Emulator)
$props = Join-Path (Split-Path -Parent $cfg.Emulator) "source.properties"
if (Test-Path -LiteralPath $props) {
    $rev = Get-Content -LiteralPath $props | Select-String -Pattern '^Pkg\.Revision='
    if ($rev) { Write-Output ("[INFO] {0}" -f $rev.Line) }
}

Write-Output "== Acceleration =="
$accel = Get-EmulatorAccelStatus -Emulator $cfg.Emulator
if ($accel.Ok) {
    Write-Output ("[OK] ACCEL=OK : {0}" -f $accel.Detail)
} else {
    Write-Output ("[BLOCKED] ACCEL=BLOCKED (exit {0}) : {1}" -f $accel.ExitCode, $accel.Detail)
}

Write-Output "== AVD =="
$avdIni = Get-AvdIniPath -AvdName $AvdName
if ($avdIni) {
    Write-Output ("[OK] AVD {0} exists : {1}" -f $AvdName, $avdIni)
} else {
    Write-Output ("[MISSING] AVD {0} not found" -f $AvdName)
    Write-Output ("[HINT] create it: `"$($cfg.AvdManager)`" create avd -n $AvdName -k `"system-images;android-35;google_apis;x86_64`" -d pixel_6 --force")
    exit 1
}

Write-Output "== Connected devices =="
$devs = Get-AdbDeviceStates -Adb $cfg.Adb
if ($devs.Count -eq 0) {
    Write-Output "[INFO] no devices"
} else {
    foreach ($d in $devs) { Write-Output ("[INFO] {0} {1}" -f $d.Serial, $d.State) }
}
exit 0

<#
start-emulator.ps1 - Start the target AVD and wait until Android finishes booting.
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/start-emulator.ps1 [-AvdName <name>] [-Headless]
Exits:  0 = booted (or already booted), 1 = failed / timed out, 2 = BLOCKED (no hardware acceleration).
#>
param(
    [string]$SdkRoot = "",
    [string]$AvdName = "CloudPivot_Dev_API35",
    [string]$Serial = "emulator-5554",
    [int]$TimeoutSec = 420,
    [switch]$Headless,
    [string]$ExtraArgs = "",
    [string]$ProjectRoot = ""
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot
if ([string]::IsNullOrWhiteSpace($AvdName)) { $AvdName = $cfg.AvdName }
Set-AndroidProcessEnvironment $cfg

function Test-BootCompleted {
    param([string]$Adb, [string]$TargetSerial)
    if (-not (Test-AdbDeviceOnline -Adb $Adb -Serial $TargetSerial)) { return $false }
    $r = Invoke-ProcessCapture -FilePath $Adb -ArgumentList @("-s", $TargetSerial, "shell", "getprop", "sys.boot_completed") -TimeoutSec 15
    return ($r.ExitCode -eq 0 -and $r.StdOut.Trim() -eq "1")
}

if (-not (Test-Path -LiteralPath $cfg.Emulator)) { Write-Output ("[FAIL] emulator binary missing: {0}" -f $cfg.Emulator); exit 1 }
if (-not (Test-Path -LiteralPath $cfg.Adb)) { Write-Output ("[FAIL] adb missing: {0}" -f $cfg.Adb); exit 1 }
if (-not (Test-IsEmulatorSerial -Serial $Serial)) {
    Write-Output ("[FAIL] Serial '{0}' is not an emulator serial (expected emulator-<port>); refusing to touch physical devices" -f $Serial)
    exit 1
}

if (Test-BootCompleted -Adb $cfg.Adb -Serial $Serial) {
    Write-Output ("[OK] emulator already booted ({0})" -f $Serial)
    exit 0
}

Write-Output "[CHECK] hardware acceleration before start"
$accel = Get-EmulatorAccelStatus -Emulator $cfg.Emulator
if (-not $accel.Ok) {
    Write-Output ("[BLOCKED] hardware acceleration unavailable (exit {0}): {1}" -f $accel.ExitCode, $accel.Detail)
    Write-Output "[BLOCKED] x86_64 API 35 images cannot boot without a hypervisor."
    Write-Output "[BLOCKED] Remediation (administrator required):"
    Write-Output "[BLOCKED]   Option A (recommended, WHPX): enable Windows optional feature 'HypervisorPlatform' (Windows Hypervisor Platform), then reboot."
    Write-Output "[BLOCKED]   Option B (legacy, deprecated 2026-12-31): install Android Emulator Hypervisor Driver (AEHD) as administrator, then verify: sc query aehd."
    Write-Output "[BLOCKED] No emulator process was started."
    exit 2
}

$avdIni = Get-AvdIniPath -AvdName $AvdName
if (-not $avdIni) {
    Write-Output ("[FAIL] AVD '{0}' not found; create it first (see check-emulator.ps1)" -f $AvdName)
    exit 1
}

$emuArgs = @("-avd", $AvdName)
if ($Headless) { $emuArgs += @("-no-window", "-no-audio", "-no-boot-anim") }
if (-not [string]::IsNullOrWhiteSpace($ExtraArgs)) {
    $emuArgs += ($ExtraArgs -split '\s+' | Where-Object { $_ -ne "" })
}

$logDir = Join-Path $cfg.ProjectRoot "artifacts\emulator"
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$outLog = Join-Path $logDir ("emulator-{0}-out.log" -f $stamp)
$errLog = Join-Path $logDir ("emulator-{0}-err.log" -f $stamp)

Write-Output ("[START] {0} {1}" -f $cfg.Emulator, ($emuArgs -join " "))
$proc = Start-Process -FilePath $cfg.Emulator -ArgumentList $emuArgs -PassThru -RedirectStandardOutput $outLog -RedirectStandardError $errLog -WindowStyle Hidden

$start = Get-Date
$deadline = $start.AddSeconds($TimeoutSec)
$booted = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 5
    if (Test-BootCompleted -Adb $cfg.Adb -Serial $Serial) { $booted = $true; break }
    if ($proc.HasExited) {
        Write-Output ("[FAIL] emulator exited early (exit {0})" -f $proc.ExitCode)
        if (Test-Path -LiteralPath $errLog) {
            $tail = Get-Content -LiteralPath $errLog -Tail 15 -ErrorAction SilentlyContinue
            foreach ($l in $tail) { Write-Output ("  [emu-err] {0}" -f $l) }
        }
        exit 1
    }
}

if (-not $booted) {
    Write-Output ("[FAIL] emulator did not finish booting within {0}s (log: {1})" -f $TimeoutSec, $errLog)
    exit 1
}

$elapsed = [int]((Get-Date) - $start).TotalSeconds
# Unlock screen so screenshots/UI automation are not blocked by keyguard.
[void](Invoke-ProcessCapture -FilePath $cfg.Adb -ArgumentList @("-s", $Serial, "shell", "input", "keyevent", "82") -TimeoutSec 15)
Write-Output ("[OK] emulator booted in ~{0}s (serial {1})" -f $elapsed, $Serial)
Write-Output ("[INFO] emulator log: {0}" -f $errLog)
exit 0

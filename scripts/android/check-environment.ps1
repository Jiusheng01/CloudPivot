<#
check-environment.ps1 - Verify the Android toolchain, AVD, and acceleration state.
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/check-environment.ps1 [-SdkRoot <path>]
Exits:  0 = toolchain files present, 1 = something required is missing.
Notes:  acceleration is reported separately as ACCEL=OK|BLOCKED (admin action may be needed).
#>
param(
    [string]$SdkRoot = "",
    [string]$ProjectRoot = ""
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot
Set-AndroidProcessEnvironment $cfg

$failed = $false
function Report-Item {
    param([string]$Name, [string]$Path, [bool]$Required = $true)
    if (Test-Path -LiteralPath $Path) {
        Write-Host ("[OK] {0} : {1}" -f $Name, $Path)
        return
    }
    if ($Required) {
        Write-Host ("[MISSING] {0} : {1}" -f $Name, $Path)
        $script:failed = $true
    } else {
        Write-Host ("[WARN] {0} : {1}" -f $Name, $Path)
    }
}

Write-Output "== SDK resolution =="
Write-Output ("[INFO] SDK root : {0} (source: {1})" -f $cfg.SdkRoot, $cfg.SdkSource)
if ($cfg.SdkValidRoots.Count -gt 1) {
    Write-Output ("[WARN] multiple valid Android SDK roots detected: {0}" -f ($cfg.SdkValidRoots -join " ; "))
    Write-Output "[WARN] using the first resolved root; consider unifying ANDROID_HOME / ANDROID_SDK_ROOT / local.properties"
}
Write-Output ("[INFO] ANDROID_HOME={0} ANDROID_SDK_ROOT={1} JAVA_HOME={2}" -f $env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, $env:JAVA_HOME)

Write-Output "== SDK components =="
Report-Item "adb" $cfg.Adb
Report-Item "emulator" $cfg.Emulator
Report-Item "avdmanager" $cfg.AvdManager
Report-Item "sdkmanager" $cfg.SdkManager
Report-Item "build-tools 34.0.0 (aapt2)" (Join-Path $cfg.BuildTools "aapt2.exe")
Report-Item "platform android-34 (android.jar)" (Join-Path $cfg.SdkRoot "platforms\android-34\android.jar")

$sysImg = Join-Path $cfg.SdkRoot "system-images\android-35\google_apis\x86_64"
Report-Item "system image android-35 google_apis x86_64" $sysImg
$sysProps = Join-Path $sysImg "source.properties"
if (Test-Path -LiteralPath $sysProps) {
    $rev = (Get-Content -LiteralPath $sysProps | Select-String -Pattern '^Pkg\.Revision=' | Select-Object -First 1)
    if ($rev) { Write-Output ("[INFO] system image revision: {0}" -f $rev.Line) }
}

Write-Output "== JDK / Gradle =="
Report-Item "JDK (java.exe)" $cfg.JavaExe
Report-Item "Gradle 8.7" $cfg.Gradle

Write-Output "== AVD =="
$avdIni = Get-AvdIniPath -AvdName $cfg.AvdName
if ($avdIni) {
    Write-Output ("[OK] AVD {0} : {1}" -f $cfg.AvdName, $avdIni)
    $avdDir = Join-Path (Split-Path -Parent $avdIni) ($cfg.AvdName + ".avd")
    $cfgIni = Join-Path $avdDir "config.ini"
    if (Test-Path -LiteralPath $cfgIni) {
        $keys = @('abi.type', 'image.sysdir.1', 'tag.id', 'hw.cpu.ncore', 'hw.ramSize', 'hw.lcd.width', 'hw.lcd.height', 'hw.lcd.density', 'disk.dataPartition.size', 'hw.gpu.enabled')
        foreach ($k in $keys) {
            $line = Get-Content -LiteralPath $cfgIni | Where-Object { $_ -match ("^" + [regex]::Escape($k) + "=") } | Select-Object -First 1
            if ($line) { Write-Output ("[INFO] AVD {0}" -f $line) }
        }
    }
} else {
    Write-Output ("[MISSING] AVD {0} not found under ~/.android/avd (or ANDROID_AVD_HOME)" -f $cfg.AvdName)
    $failed = $true
}

Write-Output "== Hardware acceleration =="
$accel = Get-EmulatorAccelStatus -Emulator $cfg.Emulator
if ($accel.Ok) {
    Write-Output ("[OK] ACCEL=OK : {0}" -f $accel.Detail)
} else {
    Write-Output ("[BLOCKED] ACCEL=BLOCKED (exit {0}) : {1}" -f $accel.ExitCode, $accel.Detail)
    Write-Output "[BLOCKED] remediation: enable Windows Hypervisor Platform (WHPX) as administrator and reboot, or install the AEHD driver as administrator"
}

Write-Output "== Connected devices (advisory) =="
if (Test-Path -LiteralPath $cfg.Adb) {
    $devs = Get-AdbDeviceStates -Adb $cfg.Adb
    if ($devs.Count -eq 0) {
        Write-Output "[INFO] no adb devices connected"
    } else {
        foreach ($d in $devs) { Write-Output ("[INFO] device {0} state={1}" -f $d.Serial, $d.State) }
    }
}

if ($failed) { Write-Output "RESULT=FAIL"; exit 1 }
Write-Output "RESULT=PASS"
exit 0

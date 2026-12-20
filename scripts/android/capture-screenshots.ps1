<#
capture-screenshots.ps1 - Capture a PNG screenshot from the target device (binary-safe, no shell redirection).
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/capture-screenshots.ps1 -Name <label>
Exits:  0 = screenshot saved, 1 = failed, 2 = BLOCKED (device offline).
#>
param(
    [string]$SdkRoot = "",
    [string]$Serial = "emulator-5554",
    [string]$ShotDir = "",
    [string]$Name = "shot",
    [string]$ProjectRoot = ""
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot
if ([string]::IsNullOrWhiteSpace($ShotDir)) { $ShotDir = Join-Path $cfg.ProjectRoot "artifacts\screenshots" }

if (-not (Test-Path -LiteralPath $cfg.Adb)) { Write-Output ("[FAIL] adb missing: {0}" -f $cfg.Adb); exit 1 }
if (-not (Test-AdbDeviceOnline -Adb $cfg.Adb -Serial $Serial)) {
    Write-Output ("[BLOCKED] device '{0}' is not online (adb get-state != device)" -f $Serial)
    exit 2
}

if (-not (Test-Path -LiteralPath $ShotDir)) { New-Item -ItemType Directory -Force -Path $ShotDir | Out-Null }
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$out = Join-Path $ShotDir ("{0}-{1}.png" -f $Name, $stamp)

$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = $cfg.Adb
$psi.Arguments = "-s $Serial exec-out screencap -p"
$psi.UseShellExecute = $false
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true
$psi.CreateNoWindow = $true

$proc = New-Object System.Diagnostics.Process
$proc.StartInfo = $psi
try {
    [void]$proc.Start()
} catch {
    Write-Output ("[FAIL] could not start adb: {0}" -f $_.Exception.Message)
    exit 1
}
$errTask = $proc.StandardError.ReadToEndAsync()
$fs = [System.IO.File]::Open($out, [System.IO.FileMode]::Create, [System.IO.FileAccess]::Write)
try {
    $proc.StandardOutput.BaseStream.CopyTo($fs)
} catch {
    Write-Output ("[FAIL] screenshot stream error: {0}" -f $_.Exception.Message)
} finally {
    $fs.Close()
}
if (-not $proc.WaitForExit(15000)) {
    try { $proc.Kill() } catch { }
    Write-Output "[FAIL] screencap timed out"
    if (Test-Path -LiteralPath $out) { Remove-Item -LiteralPath $out -Force -ErrorAction SilentlyContinue }
    exit 1
}
$errText = ""
try { $errText = $errTask.Result } catch { }
$adbExit = 1
try { $adbExit = $proc.ExitCode } catch { }
try { $proc.Dispose() } catch { }

$valid = $false
if (Test-Path -LiteralPath $out) {
    $info = Get-Item -LiteralPath $out
    if ($info.Length -ge 8) {
        $bytes = [System.IO.File]::ReadAllBytes($out)
        # PNG signature: 89 50 4E 47 0D 0A 1A 0A
        if ($bytes[0] -eq 0x89 -and $bytes[1] -eq 0x50 -and $bytes[2] -eq 0x4E -and $bytes[3] -eq 0x47) {
            $valid = $true
        }
    }
    if (-not $valid) { Remove-Item -LiteralPath $out -Force -ErrorAction SilentlyContinue }
}
if ($valid) {
    Write-Output ("[OK] screenshot saved: {0} ({1} bytes)" -f $out, (Get-Item -LiteralPath $out).Length)
    exit 0
}
Write-Output ("[FAIL] screenshot failed or invalid PNG (adb exit {0}) {1}" -f $adbExit, $errText.Trim())
exit 1

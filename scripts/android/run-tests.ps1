<#
run-tests.ps1 - Emulator smoke test orchestrator:
  1. start-emulator (wait for boot) -> 2. install-app -> 3. launch-app -> 4. screenshot -> 5. logcat
Each step runs in a child powershell so exit codes are isolated.
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/run-tests.ps1 [-Headless]
Exits:  0 = all steps passed, 1 = any step failed, 2 = BLOCKED (emulator unavailable).
#>
param(
    [string]$SdkRoot = "",
    [string]$ProjectRoot = "",
    [string]$Serial = "emulator-5554",
    [string]$AvdName = "CloudPivot_Dev_API35",
    [string]$ApkPath = "",
    [string]$Package = "com.quanlian.office.debug",
    [string]$Activity = "com.quanlian.office.SplashActivity",
    [int]$TimeoutSec = 420,
    [switch]$Headless
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot
if ([string]::IsNullOrWhiteSpace($ApkPath)) { $ApkPath = Join-Path $cfg.ProjectRoot "app\build\outputs\apk\debug\app-debug.apk" }

$results = New-Object System.Collections.Generic.List[object]
function Add-Result {
    param([string]$Step, [int]$Code)
    $status = "FAIL"
    if ($Code -eq 0) { $status = "PASS" } elseif ($Code -eq 2) { $status = "BLOCKED" }
    $results.Add([pscustomobject]@{ Step = $Step; Code = $Code; Status = $status })
    Write-Output ("[STEP] {0} -> {1} (exit {2})" -f $Step, $status, $Code)
}

$steps = @(
    @{ Name = "start-emulator"; Script = "start-emulator.ps1"; Params = @{ SdkRoot = $cfg.SdkRoot; AvdName = $AvdName; Serial = $Serial; TimeoutSec = $TimeoutSec; Headless = $Headless } },
    @{ Name = "install-app"; Script = "install-app.ps1"; Params = @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; ApkPath = $ApkPath } },
    @{ Name = "launch-app"; Script = "launch-app.ps1"; Params = @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; Package = $Package; Activity = $Activity } },
    @{ Name = "screenshot"; Script = "capture-screenshots.ps1"; Params = @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; Name = "smoke-main" } },
    @{ Name = "collect-logs"; Script = "collect-logs.ps1"; Params = @{ SdkRoot = $cfg.SdkRoot; Serial = $Serial; Tag = "smoke" } }
)

$abort = $false
foreach ($s in $steps) {
    if ($abort) {
        $results.Add([pscustomobject]@{ Step = $s.Name; Code = -1; Status = "NOT_RUN" })
        continue
    }
    Write-Output ""
    Write-Output ("==> {0}" -f $s.Name)
    $code = Invoke-AndroidChildScript -ScriptDirectory $PSScriptRoot -ScriptName $s.Script -Parameters $s.Params
    Add-Result -Step $s.Name -Code $code
    if ($code -ne 0) { $abort = $true }
}

Write-Output ""
Write-Output "== Summary =="
foreach ($r in $results) { Write-Output ("  {0,-16} {1}" -f $r.Step, $r.Status) }

$blocked = @($results | Where-Object { $_.Status -eq "BLOCKED" })
$failed = @($results | Where-Object { $_.Status -eq "FAIL" })
if ($failed.Count -gt 0) { Write-Output "RESULT=FAIL"; exit 1 }
if ($blocked.Count -gt 0) { Write-Output "RESULT=BLOCKED"; exit 2 }
Write-Output "RESULT=PASS"
exit 0

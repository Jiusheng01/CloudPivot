<#
perf-baseline.ps1 - ADB-side performance baseline for the original (unmodified) v0.3.x APK.
Measures cold/warm launch (am start -W), memory (dumpsys meminfo), frame stats (dumpsys gfxinfo),
and CPU (dumpsys cpuinfo). Repeats >= 10, reports min/median/p90/max, saves raw JSON.

Usage:
  powershell -ExecutionPolicy Bypass -File scripts/testing/perf-baseline.ps1 -Repeats 10
Exit codes: 0 = done, 1 = failed, 2 = BLOCKED (device offline).
Note: emulator numbers are only comparable within the same emulator/image/network/method; they are
      NOT equivalent to real-phone performance. WebView-level timing (TTFB/DNS/TLS/JS, long tasks)
      is collected separately by scripts/testing/perf-webview.mjs via CDP + Web Performance API.
#>
param(
    [string]$SdkRoot = "",
    [string]$ProjectRoot = "",
    [string]$Serial = "emulator-5554",
    [string]$Package = "com.quanlian.office",
    [string]$Activity = "com.quanlian.office.SplashActivity",
    [int]$Repeats = 10,
    [int]$SettleSec = 3,
    [string]$OutDir = "",
    [string]$Label = "v0.3.0-original",
    [switch]$AllowPhysicalDevice,
    [switch]$SkipCold,
    [switch]$SkipWarm
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "..\android\lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot
if ([string]::IsNullOrWhiteSpace($OutDir)) { $OutDir = Join-Path $cfg.ProjectRoot "artifacts\perf" }

if (-not (Test-Path -LiteralPath $cfg.Adb)) { Write-Output ("[FAIL] adb missing: {0}" -f $cfg.Adb); exit 1 }
if (-not (Test-AdbDeviceOnline -Adb $cfg.Adb -Serial $Serial)) {
    Write-Output ("[BLOCKED] device '{0}' is not online (adb get-state != device)" -f $Serial)
    exit 2
}
if (-not (Test-IsEmulatorSerial -Serial $Serial) -and -not $AllowPhysicalDevice) {
    Write-Output ("[FAIL] serial '{0}' is not an emulator; pass -AllowPhysicalDevice to measure a phone (not comparable with emulator baseline)" -f $Serial)
    exit 1
}

function Invoke-Adb {
    param([string[]]$AdbArgs, [int]$TimeoutSec = 60)
    return Invoke-ProcessCapture -FilePath $cfg.Adb -ArgumentList (@("-s", $Serial) + $AdbArgs) -TimeoutSec $TimeoutSec
}

$pm = Invoke-Adb -AdbArgs @("shell", "pm", "path", $Package) -TimeoutSec 20
if ($pm.ExitCode -ne 0 -or $pm.StdOut -notmatch '^package:') {
    Write-Output ("[FAIL] package '{0}' is not installed on {1}" -f $Package, $Serial)
    exit 1
}

$androidRelease = (Invoke-Adb -AdbArgs @("shell", "getprop", "ro.build.version.release")).StdOut.Trim()
$androidSdk = (Invoke-Adb -AdbArgs @("shell", "getprop", "ro.build.version.sdk")).StdOut.Trim()
$deviceModel = (Invoke-Adb -AdbArgs @("shell", "getprop", "ro.product.model")).StdOut.Trim()
$webviewLine = ((Invoke-Adb -AdbArgs @("shell", "dumpsys", "webviewupdate")).StdOut -split "`n" | Where-Object { $_ -match 'Current WebView package' } | Select-Object -First 1)
$webviewLine = if ($webviewLine) { $webviewLine.Trim() } else { "unknown" }

$meta = [pscustomobject]@{
    label           = $Label
    timestamp       = (Get-Date -Format "yyyy-MM-ddTHH:mm:ss")
    serial          = $Serial
    isEmulator      = (Test-IsEmulatorSerial -Serial $Serial)
    package         = $Package
    activity        = $Activity
    androidRelease  = $androidRelease
    androidSdk      = $androidSdk
    deviceModel     = $deviceModel
    webview         = $webviewLine
    repeats         = $Repeats
    settleSec       = $SettleSec
    note            = "am start -W reflects activity startup only, not WebView page interactive time"
}
Write-Output ("[INFO] {0} | Android {1} (API {2}) | {3} | {4}" -f $Serial, $androidRelease, $androidSdk, $deviceModel, $webviewLine)

function Get-IntMatch {
    param([string]$Text, [string]$Pattern)
    if ($Text -match $Pattern) { return [int]$Matches[1] }
    return $null
}
function Get-DoubleMatch {
    param([string]$Text, [string]$Pattern)
    if ($Text -match $Pattern) { return [double]$Matches[1] }
    return $null
}

$records = New-Object System.Collections.Generic.List[object]
$component = "{0}/{1}" -f $Package, $Activity

function Measure-AfterLaunch {
    param([string]$Phase, [int]$Run)
    $mem = Invoke-Adb -AdbArgs @("shell", "dumpsys", "meminfo", $Package) -TimeoutSec 30
    $pss = Get-IntMatch -Text $mem.StdOut -Pattern 'TOTAL PSS:\s+(\d+)'
    $gfx = Invoke-Adb -AdbArgs @("shell", "dumpsys", "gfxinfo", $Package) -TimeoutSec 30
    $frames = Get-IntMatch -Text $gfx.StdOut -Pattern 'Total frames rendered:\s+(\d+)'
    $janky = Get-IntMatch -Text $gfx.StdOut -Pattern 'Janky frames:\s+(\d+)'
    $cpu = Invoke-Adb -AdbArgs @("shell", "dumpsys", "cpuinfo") -TimeoutSec 30
    $cpuPct = $null
    $escaped = [regex]::Escape($Package)
    if ($cpu.StdOut -match ("(?m)^\s*([0-9.]+)%\s+\d+/" + $escaped + "/")) { $cpuPct = [double]$Matches[1] }
    return [pscustomobject]@{
        phase            = $Phase
        run              = $Run
        memPssKb         = $pss
        gfxTotalFrames   = $frames
        gfxJankyFrames   = $janky
        cpuPct           = $cpuPct
    }
}

if (-not $SkipCold) {
    Write-Output ("[RUN] cold start x{0}" -f $Repeats)
    for ($i = 1; $i -le $Repeats; $i++) {
        [void](Invoke-Adb -AdbArgs @("shell", "am", "force-stop", $Package) -TimeoutSec 20)
        Start-Sleep -Seconds $SettleSec
        $r = Invoke-Adb -AdbArgs @("shell", "am", "start", "-W", "-S", "-n", $component) -TimeoutSec 40
        $total = Get-IntMatch -Text ($r.StdOut + "`n" + $r.StdErr) -Pattern 'TotalTime:\s*(\d+)'
        $wait = Get-IntMatch -Text ($r.StdOut + "`n" + $r.StdErr) -Pattern 'WaitTime:\s*(\d+)'
        $rec = Measure-AfterLaunch -Phase "cold" -Run $i
        $rec | Add-Member -NotePropertyName amStartTotalTimeMs -NotePropertyValue $total -Force
        $rec | Add-Member -NotePropertyName amStartWaitTimeMs -NotePropertyValue $wait -Force
        $records.Add($rec)
        Write-Output ("  cold #{0}: TotalTime={1}ms WaitTime={2}ms PSS={3}KB janky={4}/{5}" -f $i, $total, $wait, $rec.memPssKb, $rec.gfxJankyFrames, $rec.gfxTotalFrames)
        Start-Sleep -Milliseconds 500
    }
}

if (-not $SkipWarm) {
    Write-Output ("[RUN] warm(start from background/home) x{0}" -f $Repeats)
    for ($i = 1; $i -le $Repeats; $i++) {
        [void](Invoke-Adb -AdbArgs @("shell", "input", "keyevent", "KEYCODE_HOME") -TimeoutSec 15)
        Start-Sleep -Seconds 1
        $r = Invoke-Adb -AdbArgs @("shell", "am", "start", "-W", "-n", $component) -TimeoutSec 40
        $total = Get-IntMatch -Text ($r.StdOut + "`n" + $r.StdErr) -Pattern 'TotalTime:\s*(\d+)'
        $wait = Get-IntMatch -Text ($r.StdOut + "`n" + $r.StdErr) -Pattern 'WaitTime:\s*(\d+)'
        $rec = Measure-AfterLaunch -Phase "warm" -Run $i
        $rec | Add-Member -NotePropertyName amStartTotalTimeMs -NotePropertyValue $total -Force
        $rec | Add-Member -NotePropertyName amStartWaitTimeMs -NotePropertyValue $wait -Force
        $records.Add($rec)
        Write-Output ("  warm #{0}: TotalTime={1}ms WaitTime={2}ms PSS={3}KB janky={4}/{5}" -f $i, $total, $wait, $rec.memPssKb, $rec.gfxJankyFrames, $rec.gfxTotalFrames)
        Start-Sleep -Milliseconds 500
    }
}

function Get-Stats {
    param([double[]]$Values)
    $vals = @($Values | Where-Object { $null -ne $_ } | Sort-Object)
    if ($vals.Count -eq 0) { return $null }
    $n = $vals.Count
    $median = if ($n % 2 -eq 1) { $vals[($n - 1) / 2] } else { ($vals[$n / 2 - 1] + $vals[$n / 2]) / 2.0 }
    $p90Index = [int][math]::Ceiling(0.9 * $n) - 1
    if ($p90Index -lt 0) { $p90Index = 0 }
    if ($p90Index -ge $n) { $p90Index = $n - 1 }
    return [pscustomobject]@{
        n      = $n
        min    = [math]::Round($vals[0], 1)
        median = [math]::Round($median, 1)
        p90    = [math]::Round($vals[$p90Index], 1)
        max    = [math]::Round($vals[$n - 1], 1)
    }
}

$summary = @()
foreach ($phase in @("cold", "warm")) {
    $rows = @($records | Where-Object { $_.phase -eq $phase })
    if ($rows.Count -eq 0) { continue }
    foreach ($metric in @("amStartTotalTimeMs", "amStartWaitTimeMs", "memPssKb", "cpuPct")) {
        $vals = [double[]]@($rows | ForEach-Object { $_.$metric } | Where-Object { $null -ne $_ })
        if ($vals.Count -eq 0) { continue }
        $s = Get-Stats -Values $vals
        $summary += [pscustomobject]@{ phase = $phase; metric = $metric; n = $s.n; min = $s.min; median = $s.median; p90 = $s.p90; max = $s.max }
    }
    $jankyVals = [double[]]@($rows | ForEach-Object { $_.gfxJankyFrames } | Where-Object { $null -ne $_ })
    if ($jankyVals.Count -gt 0) {
        $s = Get-Stats -Values $jankyVals
        $summary += [pscustomobject]@{ phase = $phase; metric = "gfxJankyFrames"; n = $s.n; min = $s.min; median = $s.median; p90 = $s.p90; max = $s.max }
    }
}

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$jsonPath = Join-Path $OutDir ("perf-baseline-{0}-{1}.json" -f $Label, $stamp)
$result = [pscustomobject]@{ meta = $meta; records = $records; summary = $summary }
$result | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $jsonPath -Encoding UTF8

Write-Output ""
Write-Output "== Summary =="
foreach ($s in $summary) {
    if ($s.metric -eq "amStartTotalTimeMs" -or $s.metric -eq "amStartWaitTimeMs") { $unit = "ms" } elseif ($s.metric -eq "memPssKb") { $unit = "KB" } elseif ($s.metric -eq "cpuPct") { $unit = "%" } else { $unit = "" }
    Write-Output ("  {0,-5} {1,-22} n={2} min={3}{6} median={4}{6} p90={5}{6} max={7}{6}" -f $s.phase, $s.metric, $s.n, $s.min, $s.median, $s.p90, $unit, $s.max)
}
Write-Output ("[OK] raw data: {0}" -f $jsonPath)
exit 0

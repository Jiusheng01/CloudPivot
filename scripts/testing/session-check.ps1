# session-check.ps1 — 自动识别模拟器/App/登录态（阶段二十七 §4.3）
# 输出 JSON 摘要；不输出任何 Token/Cookie/密码明文。
# 用法: powershell -File scripts/testing/session-check.ps1 [-Serial emulator-5554]
param(
    [string]$Serial = "",
    [string]$OutFile = ""
)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\..\android\lib\AndroidEnv.ps1"

$result = [ordered]@{
    time          = (Get-Date).ToString('o')
    serial        = $null
    emulatorOk    = $false
    bootCompleted = $false
    appInstalledDebug   = $false
    appInstalledRelease = $false
    mainActivityAlive   = $false
    loginPageDetected   = $false
    portalDetected      = $false
    sessionState  = 'UNKNOWN'   # UNKNOWN|LOGIN_PAGE|PORTAL(需要接口判定)|ERROR
    note          = ''
}

try {
    $adb = Get-Command adb.exe -ErrorAction SilentlyContinue
    if (-not $adb) { $adb = "D:\android-dev\sdk\platform-tools\adb.exe" }
    if (-not $Serial) { $Serial = (& $adb devices | Select-String 'emulator-\d+' | Select-Object -First 1).ToString().Split("`t")[0].Trim() }
    $result.serial = $Serial
    if (-not $Serial) { $result.note = 'no emulator connected'; throw 'no-device' }
    $result.emulatorOk = $true

    $boot = (& $adb -s $Serial shell getprop sys.boot_completed 2>$null).Trim()
    $result.bootCompleted = ($boot -eq '1')

    $debugPkg = 'com.quanlian.office.debug'
    $relPkg = 'com.quanlian.office'
    if (& $adb -s $Serial shell pm list packages $debugPkg 2>$null) { $result.appInstalledDebug = $true }
    if (& $adb -s $Serial shell pm list packages $relPkg 2>$null) { $result.appInstalledRelease = $true }

    $top = (& $adb -s $Serial shell dumpsys activity activities 2>$null) -join "`n"
    if ($top -match 'com\.quanlian\.office[^ ]*\.MainActivity') { $result.mainActivityAlive = $true }

    if ($result.appInstalledDebug) {
        # 通过 WebView CDP 探测当前 URL（只读）：区分登录页/门户
        # CDP 探测需 app 进程存活；这里用 uiautomator dump 做轻量探测，失败不影响整体
        $dump = (& $adb -s $Serial shell uiautomator dump /dev/tty 2>$null) -join "`n"
        if ($dump -match '登录|安全登录|login') { $result.loginPageDetected = $true; $result.sessionState = 'LOGIN_PAGE' }
        elseif ($top -match 'com\.quanlian\.office[^ ]*\.MainActivity') { $result.sessionState = 'PORTAL_OR_BUSINESS' }
    }
} catch {
    if ($_.Exception.Message -ne 'no-device') { $result.note = $_.Exception.Message }
}

$json = $result | ConvertTo-Json -Depth 3
if ($OutFile) { $json | Out-File -FilePath $OutFile -Encoding utf8 }
Write-Output $json
if ($result.emulatorOk -and $result.bootCompleted) { exit 0 } else { exit 2 }

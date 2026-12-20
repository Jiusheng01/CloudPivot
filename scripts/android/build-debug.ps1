<#
build-debug.ps1 - Build the debug APK (applicationId com.quanlian.office.debug, label "云枢·验证").
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/build-debug.ps1
Exits:  0 = build ok and APK exists, 1 = build failed.
#>
param(
    [string]$SdkRoot = "",
    [string]$ProjectRoot = "",
    [string]$Gradle = "",
    [string]$JdkHome = ""
)

$ErrorActionPreference = "Continue"
. (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
$cfg = Resolve-AndroidEnv -SdkRoot $SdkRoot -ProjectRoot $ProjectRoot -Gradle $Gradle -JdkHome $JdkHome
Set-AndroidProcessEnvironment $cfg

if (-not (Test-Path -LiteralPath $cfg.Gradle)) { Write-Output ("[FAIL] Gradle not found: {0}" -f $cfg.Gradle); exit 1 }
if (-not (Test-Path -LiteralPath $cfg.JavaExe)) { Write-Output ("[FAIL] JDK not found: {0}" -f $cfg.JavaExe); exit 1 }
if (-not (Test-Path -LiteralPath (Join-Path $cfg.SdkRoot "platforms\android-34\android.jar"))) {
    Write-Output ("[FAIL] Android platform 34 missing under {0}" -f $cfg.SdkRoot); exit 1
}

Push-Location $cfg.ProjectRoot
try {
    & $cfg.Gradle --no-daemon assembleDebug -x lint 2>&1 | ForEach-Object { Write-Output $_ }
    $code = $LASTEXITCODE
} finally {
    Pop-Location
}
if ($code -ne 0) { Write-Output ("[FAIL] assembleDebug failed (exit {0})" -f $code); exit 1 }

$apk = Join-Path $cfg.ProjectRoot "app\build\outputs\apk\debug\app-debug.apk"
if (-not (Test-Path -LiteralPath $apk)) { Write-Output ("[FAIL] debug APK not produced: {0}" -f $apk); exit 1 }
$info = Get-Item -LiteralPath $apk
$hash = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLower()
Write-Output ("[OK] debug APK: {0}" -f $apk)
Write-Output ("[INFO] size={0} bytes sha256={1}" -f $info.Length, $hash)
exit 0

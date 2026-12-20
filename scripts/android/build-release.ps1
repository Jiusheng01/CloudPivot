<#
build-release.ps1 - Build the release APK; with -Publish copy it to release/ and print version/sha256.
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/build-release.ps1 [-Publish]
Exits:  0 = build ok, 1 = build failed.
#>
param(
    [string]$SdkRoot = "",
    [string]$ProjectRoot = "",
    [string]$Gradle = "",
    [string]$JdkHome = "",
    [switch]$Publish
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
    & $cfg.Gradle --no-daemon assembleRelease -x lint 2>&1 | ForEach-Object { Write-Output $_ }
    $code = $LASTEXITCODE
} finally {
    Pop-Location
}
if ($code -ne 0) { Write-Output ("[FAIL] assembleRelease failed (exit {0})" -f $code); exit 1 }

$apk = Join-Path $cfg.ProjectRoot "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path -LiteralPath $apk)) { Write-Output ("[FAIL] release APK not produced: {0}" -f $apk); exit 1 }
$info = Get-Item -LiteralPath $apk
$hash = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLower()
Write-Output ("[OK] release APK: {0}" -f $apk)
Write-Output ("[INFO] size={0} bytes sha256={1}" -f $info.Length, $hash)

if ($Publish) {
    $ver = "0.3.0"
    $propsFile = Join-Path $cfg.ProjectRoot "gradle.properties"
    if (Test-Path -LiteralPath $propsFile) {
        foreach ($l in (Get-Content -LiteralPath $propsFile)) {
            if ($l -match '^APP_VERSION_NAME=(.+)$') { $ver = $Matches[1].Trim() }
        }
    }
    $relDir = Join-Path $cfg.ProjectRoot "release"
    New-Item -ItemType Directory -Force -Path $relDir | Out-Null
    $dst = Join-Path $relDir ("cloudpivot-mobile-v{0}.apk" -f $ver)
    Copy-Item -LiteralPath $apk -Destination $dst -Force
    $dstHash = (Get-FileHash -LiteralPath $dst -Algorithm SHA256).Hash.ToLower()
    Write-Output ("[OK] published: {0}" -f $dst)
    Write-Output ("[OK] sha256: {0}" -f $dstHash)
}
exit 0

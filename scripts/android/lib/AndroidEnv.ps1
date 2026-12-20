# AndroidEnv.ps1 - shared Android toolchain resolution for cloudpivot-mobile-app scripts.
# Dot-source from scripts under scripts/android:
#   . (Join-Path $PSScriptRoot "lib\AndroidEnv.ps1")
# Single source of truth for SDK / JDK / Gradle / AVD paths and process helpers.
# Compatible with Windows PowerShell 5.1.

$script:AndroidEnvDefaults = @{
    ProjectRoot = "D:\AndroidProjects\cloudpivot-mobile-app"
    SdkRoot     = "D:\android-dev\sdk"
    JdkHome     = "D:\android-dev\jdk\jdk17.0.21_1"
    Gradle      = "D:\android-dev\gradle\gradle-8.7\bin\gradle.bat"
    AvdName     = "CloudPivot_Dev_API35"
    Serial      = "emulator-5554"
    Package     = "com.quanlian.office.debug"
    Activity    = "com.quanlian.office.SplashActivity"
}

function Get-AndroidDefaultConfig {
    return $script:AndroidEnvDefaults
}

function Test-AndroidSdkRoot {
    param([string]$Path)
    if ([string]::IsNullOrWhiteSpace($Path)) { return $false }
    return (Test-Path -LiteralPath (Join-Path $Path "platform-tools\adb.exe"))
}

function Read-LocalPropertiesSdkDir {
    param([string]$ProjectRoot)
    $props = Join-Path $ProjectRoot "local.properties"
    if (-not (Test-Path -LiteralPath $props)) { return $null }
    foreach ($line in (Get-Content -LiteralPath $props -ErrorAction SilentlyContinue)) {
        if ($line -match '^\s*sdk\.dir\s*=\s*(.+?)\s*$') {
            $value = $Matches[1].Trim()
            if ($value -match '^[A-Za-z]:') { return $value }
            $value = $value -replace '\\\\', '\' -replace '\\:', ':'
            return $value
        }
    }
    return $null
}

function Resolve-AndroidSdkRoot {
    param(
        [string]$Override = "",
        [string]$ProjectRoot = ""
    )
    $candidates = New-Object System.Collections.Generic.List[string]
    $sources = New-Object System.Collections.Generic.List[string]
    if (-not [string]::IsNullOrWhiteSpace($Override)) { $candidates.Add($Override); $sources.Add("parameter") }
    if (-not [string]::IsNullOrWhiteSpace($env:ANDROID_SDK_ROOT)) { $candidates.Add($env:ANDROID_SDK_ROOT); $sources.Add("ANDROID_SDK_ROOT") }
    if (-not [string]::IsNullOrWhiteSpace($env:ANDROID_HOME)) { $candidates.Add($env:ANDROID_HOME); $sources.Add("ANDROID_HOME") }
    if (-not [string]::IsNullOrWhiteSpace($ProjectRoot)) {
        $lp = Read-LocalPropertiesSdkDir -ProjectRoot $ProjectRoot
        if (-not [string]::IsNullOrWhiteSpace($lp)) { $candidates.Add($lp); $sources.Add("local.properties") }
    }
    $candidates.Add($script:AndroidEnvDefaults.SdkRoot); $sources.Add("default")

    $valid = New-Object System.Collections.Generic.List[string]
    $chosen = $null
    $chosenSource = $null
    for ($i = 0; $i -lt $candidates.Count; $i++) {
        $candidate = $candidates[$i]
        if (Test-AndroidSdkRoot -Path $candidate) {
            $full = $candidate
            try { $full = (Resolve-Path -LiteralPath $candidate).Path } catch { }
            if (-not $valid.Contains($full)) { $valid.Add($full) }
            if ($null -eq $chosen) { $chosen = $full; $chosenSource = $sources[$i] }
        }
    }
    return [pscustomobject]@{
        SdkRoot        = $chosen
        Source         = $chosenSource
        ValidRoots     = $valid
        RequestedRoots = ($sources -join ",")
    }
}

function Resolve-AndroidEnv {
    param(
        [string]$SdkRoot = "",
        [string]$ProjectRoot = "",
        [string]$JdkHome = "",
        [string]$Gradle = ""
    )
    $defaults = $script:AndroidEnvDefaults
    if ([string]::IsNullOrWhiteSpace($ProjectRoot)) {
        $candidateRoot = Join-Path $PSScriptRoot "..\..\.."
        try { $ProjectRoot = (Resolve-Path -LiteralPath $candidateRoot).Path } catch { $ProjectRoot = $defaults.ProjectRoot }
    }
    if ([string]::IsNullOrWhiteSpace($JdkHome)) {
        if (-not [string]::IsNullOrWhiteSpace($env:JAVA_HOME)) { $JdkHome = $env:JAVA_HOME } else { $JdkHome = $defaults.JdkHome }
    }
    if ([string]::IsNullOrWhiteSpace($Gradle)) { $Gradle = $defaults.Gradle }

    $sdk = Resolve-AndroidSdkRoot -Override $SdkRoot -ProjectRoot $ProjectRoot
    $sdkPath = $sdk.SdkRoot
    if ([string]::IsNullOrWhiteSpace($sdkPath)) { $sdkPath = $defaults.SdkRoot }

    $envObj = [pscustomobject]@{
        ProjectRoot    = $ProjectRoot
        SdkRoot        = $sdkPath
        SdkSource      = $sdk.Source
        SdkValidRoots  = $sdk.ValidRoots
        Adb            = Join-Path $sdkPath "platform-tools\adb.exe"
        Emulator       = Join-Path $sdkPath "emulator\emulator.exe"
        AvdManager     = Join-Path $sdkPath "cmdline-tools\latest\bin\avdmanager.bat"
        SdkManager     = Join-Path $sdkPath "cmdline-tools\latest\bin\sdkmanager.bat"
        BuildTools     = Join-Path $sdkPath "build-tools\34.0.0"
        JdkHome        = $JdkHome
        JavaExe        = Join-Path $JdkHome "bin\java.exe"
        Gradle         = $Gradle
        AvdName        = $defaults.AvdName
        Serial         = $defaults.Serial
        Package        = $defaults.Package
        Activity       = $defaults.Activity
    }
    return $envObj
}

# Apply discovered paths to the current process environment (for child gradle/adb/emulator tools).
function Set-AndroidProcessEnvironment {
    param($EnvConfig)
    if ($null -eq $EnvConfig) { return }
    if (-not [string]::IsNullOrWhiteSpace($EnvConfig.SdkRoot)) {
        $env:ANDROID_HOME = $EnvConfig.SdkRoot
        $env:ANDROID_SDK_ROOT = $EnvConfig.SdkRoot
    }
    if (-not [string]::IsNullOrWhiteSpace($EnvConfig.JdkHome)) {
        $env:JAVA_HOME = $EnvConfig.JdkHome
    }
}

function ConvertTo-ProcessArgument {
    param([string]$Value)
    if ($null -eq $Value) { return '""' }
    if ($Value.Length -eq 0) { return '""' }
    if ($Value -match '[\s"]') {
        $escaped = $Value -replace '"', '\"'
        return '"' + $escaped + '"'
    }
    return $Value
}

# Run an executable with argument array, capture stdout/stderr, enforce timeout (seconds; <=0 = no timeout).
function Invoke-ProcessCapture {
    param(
        [Parameter(Mandatory = $true)][string]$FilePath,
        [string[]]$ArgumentList = @(),
        [int]$TimeoutSec = 120,
        [string]$WorkingDirectory = ""
    )
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = $FilePath
    if ($ArgumentList -and $ArgumentList.Count -gt 0) {
        $quoted = @()
        foreach ($a in $ArgumentList) { $quoted += (ConvertTo-ProcessArgument $a) }
        $psi.Arguments = ($quoted -join ' ')
    }
    if (-not [string]::IsNullOrWhiteSpace($WorkingDirectory)) { $psi.WorkingDirectory = $WorkingDirectory }
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true

    $proc = New-Object System.Diagnostics.Process
    $proc.StartInfo = $psi
    try {
        [void]$proc.Start()
    } catch {
        return [pscustomobject]@{
            ExitCode = 127
            TimedOut = $false
            StdOut   = ""
            StdErr   = ("failed to start '{0}': {1}" -f $FilePath, $_.Exception.Message)
        }
    }
    $outTask = $proc.StandardOutput.ReadToEndAsync()
    $errTask = $proc.StandardError.ReadToEndAsync()

    $timedOut = $false
    if ($TimeoutSec -gt 0) {
        if (-not $proc.WaitForExit($TimeoutSec * 1000)) {
            $timedOut = $true
            try { $proc.Kill() } catch { }
        }
    } else {
        $proc.WaitForExit()
    }
    # Ensure async readers finish after exit/kill.
    try { [void]$outTask.Wait(5000) } catch { }
    try { [void]$errTask.Wait(5000) } catch { }
    $stdout = ""
    $stderr = ""
    try { if ($outTask.IsCompleted) { $stdout = $outTask.Result } } catch { }
    try { if ($errTask.IsCompleted) { $stderr = $errTask.Result } } catch { }
    $exitCode = 1
    if (-not $timedOut) {
        try { $exitCode = $proc.ExitCode } catch { $exitCode = 1 }
    } else {
        $exitCode = 124
    }
    try { $proc.Dispose() } catch { }
    return [pscustomobject]@{
        ExitCode = $exitCode
        TimedOut = $timedOut
        StdOut   = $stdout
        StdErr   = $stderr
    }
}

function Test-IsEmulatorSerial {
    param([string]$Serial)
    if ([string]::IsNullOrWhiteSpace($Serial)) { return $false }
    return ($Serial -match '^emulator-\d+$')
}

function Get-AdbDeviceStates {
    param([string]$Adb)
    $list = @()
    if (-not (Test-Path -LiteralPath $Adb)) { return $list }
    $r = Invoke-ProcessCapture -FilePath $Adb -ArgumentList @("devices") -TimeoutSec 15
    if ($r.ExitCode -ne 0) { return $list }
    foreach ($line in ($r.StdOut -split "`r?`n")) {
        if ($line -match '^(\S+)\s+(\S+)\s*$') {
            $list += [pscustomobject]@{ Serial = $Matches[1]; State = $Matches[2] }
        }
    }
    return $list
}

function Test-AdbDeviceOnline {
    param([string]$Adb, [string]$Serial)
    if (-not (Test-Path -LiteralPath $Adb)) { return $false }
    $r = Invoke-ProcessCapture -FilePath $Adb -ArgumentList @("-s", $Serial, "get-state") -TimeoutSec 15
    if ($r.ExitCode -ne 0) { return $false }
    return ($r.StdOut.Trim() -eq "device")
}

function Get-EmulatorAccelStatus {
    param([string]$Emulator)
    if (-not (Test-Path -LiteralPath $Emulator)) {
        return [pscustomobject]@{ Ok = $false; ExitCode = 127; Detail = "emulator binary missing" }
    }
    # emulator -accel-check: exit code 0 = usable hypervisor, non-zero (e.g. 11) = unavailable.
    $r = Invoke-ProcessCapture -FilePath $Emulator -ArgumentList @("-accel-check") -TimeoutSec 30
    $raw = ($r.StdOut + " " + $r.StdErr)
    $detail = (($raw -replace '[^\x20-\x7E]+', ' ') -replace '\s+', ' ').Trim()
    return [pscustomobject]@{ Ok = ($r.ExitCode -eq 0); ExitCode = $r.ExitCode; Detail = $detail }
}

function Get-AvdIniPath {
    param([string]$AvdName)
    $roots = @()
    if (-not [string]::IsNullOrWhiteSpace($env:ANDROID_AVD_HOME)) { $roots += $env:ANDROID_AVD_HOME }
    if (-not [string]::IsNullOrWhiteSpace($env:ANDROID_USER_HOME)) { $roots += (Join-Path $env:ANDROID_USER_HOME "avd") }
    $roots += (Join-Path $env:USERPROFILE ".android\avd")
    foreach ($root in $roots) {
        $ini = Join-Path $root ($AvdName + ".ini")
        if (Test-Path -LiteralPath $ini) { return $ini }
    }
    return $null
}

function Invoke-AndroidChildScript {
    param(
        [Parameter(Mandatory = $true)][string]$ScriptDirectory,
        [Parameter(Mandatory = $true)][string]$ScriptName,
        [hashtable]$Parameters = @{}
    )
    $scriptPath = Join-Path $ScriptDirectory $ScriptName
    if (-not (Test-Path -LiteralPath $scriptPath)) {
        Write-Output ("[FAIL] script not found: {0}" -f $scriptPath)
        return 1
    }
    $argList = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", $scriptPath)
    foreach ($key in ($Parameters.Keys | Sort-Object)) {
        $value = $Parameters[$key]
        if ($value -is [switch]) {
            if ($value.IsPresent) { $argList += ("-" + $key) }
        } elseif ($null -ne $value -and ([string]$value).Length -gt 0) {
            $argList += ("-" + $key)
            $argList += [string]$value
        }
    }
    & powershell.exe @argList 2>&1 | Out-Host
    $code = $LASTEXITCODE
    if ($null -eq $code) { $code = 0 }
    return $code
}

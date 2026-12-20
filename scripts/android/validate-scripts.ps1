<#
validate-scripts.ps1 - Static validation for all PowerShell scripts under scripts/android:
  - PowerShell AST parse (syntax errors)
  - UTF-8 encoding check (strict decode + BOM presence)
  - non-empty file check
Usage:  powershell -ExecutionPolicy Bypass -File scripts/android/validate-scripts.ps1
Exits:  0 = all scripts valid, 1 = at least one script failed validation.
#>
param()

$ErrorActionPreference = "Continue"
$failed = $false
$root = Split-Path -Parent $PSScriptRoot
$files = Get-ChildItem -LiteralPath $root -Recurse -Filter "*.ps1" -File | Sort-Object FullName
if ($files.Count -eq 0) { Write-Output "[FAIL] no .ps1 files found"; exit 1 }

$strictUtf8 = New-Object System.Text.UTF8Encoding($false, $true)

foreach ($f in $files) {
    $rel = $f.FullName.Substring($root.Length + 1)
    $fileOk = $true
    $issues = @()

    if ($f.Length -le 0) {
        $issues += "empty file"
        $fileOk = $false
    }

    $bytes = [System.IO.File]::ReadAllBytes($f.FullName)
    $hasBom = ($bytes.Length -ge 3 -and $bytes[0] -eq 0xEF -and $bytes[1] -eq 0xBB -and $bytes[2] -eq 0xBF)
    if (-not $hasBom) {
        $issues += "missing UTF-8 BOM (PowerShell 5.1 may misread non-ASCII text)"
        $fileOk = $false
    }
    try {
        [void]$strictUtf8.GetString($bytes)
    } catch {
        $issues += "invalid UTF-8 byte sequence"
        $fileOk = $false
    }

    $tokens = $null
    $parseErrors = $null
    try {
        [void][System.Management.Automation.Language.Parser]::ParseFile($f.FullName, [ref]$tokens, [ref]$parseErrors)
        if ($parseErrors -and $parseErrors.Count -gt 0) {
            foreach ($e in $parseErrors) {
                $issues += ("syntax error line {0}: {1}" -f $e.Extent.StartLineNumber, $e.Message)
            }
            $fileOk = $false
        }
    } catch {
        $issues += ("AST parse threw: " + $_.Exception.Message)
        $fileOk = $false
    }

    if ($fileOk) {
        Write-Output ("[OK] {0} ({1} bytes, UTF-8 BOM, AST clean, {2} tokens)" -f $rel, $f.Length, $tokens.Count)
    } else {
        $failed = $true
        Write-Output ("[FAIL] {0}" -f $rel)
        foreach ($i in $issues) { Write-Output ("       - {0}" -f $i) }
    }
}

if ($failed) { Write-Output "RESULT=FAIL"; exit 1 }
Write-Output ("RESULT=PASS ({0} scripts validated)" -f $files.Count)
exit 0

[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$BundleDir,
    [Parameter(Mandatory = $true)]
    [string]$ZipPath
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$BundleDir = (Resolve-Path $BundleDir).Path
$ZipPath = (Resolve-Path $ZipPath).Path

$required = @(
    'cadence.exe',
    'flutter_windows.dll',
    'cadence_backend.dll',
    'libmpv-2.dll',
    'vcruntime140.dll',
    'vcruntime140_1.dll',
    'msvcp140.dll',
    'data\app.so',
    'licenses\NOTICE',
    'licenses\GPL-3.0.txt',
    'licenses\LGPL-3.0.txt',
    'licenses\LGPL-2.1.txt',
    'licenses\MORNYE_NOTICE.txt',
    'licenses\media_kit_libs_windows_audio\LICENSE',
    'licenses\media_kit_libs_windows_audio\SOURCE.txt'
)

foreach ($rel in $required) {
    $full = Join-Path $BundleDir $rel
    if (-not (Test-Path $full -PathType Leaf)) {
        throw "Missing required bundle file: $full"
    }
}

# Verify PE x86_64 headers on every .exe and .dll
$binaries = Get-ChildItem $BundleDir -Recurse -File | Where-Object {
    $_.Extension -in '.exe', '.dll'
}
foreach ($bin in $binaries) {
    $reader = [IO.BinaryReader]::new([IO.File]::OpenRead($bin.FullName))
    try {
        if ($reader.ReadUInt16() -ne 0x5A4D) { throw "Invalid PE header: $($bin.FullName)" }
        $reader.BaseStream.Position = 0x3C
        $peOffset = $reader.ReadInt32()
        $reader.BaseStream.Position = $peOffset
        if ($reader.ReadUInt32() -ne 0x00004550) { throw "Invalid PE signature: $($bin.FullName)" }
        $machine = $reader.ReadUInt16()
        if ($machine -ne 0x8664) {
            throw "Unexpected machine architecture in $($bin.FullName): 0x$($machine.ToString('X4'))"
        }
    }
    finally {
        $reader.Dispose()
    }
}

Write-Host "Verified $($binaries.Count) x64 PE binaries and all required license notices."

# Extract the portable ZIP into a clean temp folder OUTSIDE the workspace and run --smoke-test
$TempRoot = Join-Path ([IO.Path]::GetTempPath()) ("cadence_standalone_" + [Guid]::NewGuid().ToString('N'))
$ExtractDir = Join-Path $TempRoot 'app'
$TestMediaDir = Join-Path $TempRoot 'media'
New-Item -ItemType Directory -Force $ExtractDir, $TestMediaDir | Out-Null

try {
    Expand-Archive -Path $ZipPath -DestinationPath $ExtractDir -Force

    # Verify both native DLLs load cleanly with exact Win32 error codes if missing dependencies occur.
    Add-Type -TypeDefinition @"
using System;
using System.Runtime.InteropServices;
public static class CadenceDllProbe {
    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    public static extern IntPtr LoadLibraryExW(string path, IntPtr file, uint flags);
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool FreeLibrary(IntPtr handle);
}
"@
    $LOAD_WITH_ALTERED_SEARCH_PATH = 0x00000008
    foreach ($dll in @('cadence_backend.dll', 'libmpv-2.dll')) {
        $dllFull = Join-Path $ExtractDir $dll
        $h = [CadenceDllProbe]::LoadLibraryExW($dllFull, [IntPtr]::Zero, $LOAD_WITH_ALTERED_SEARCH_PATH)
        if ($h -eq [IntPtr]::Zero) {
            $err = [Runtime.InteropServices.Marshal]::GetLastWin32Error()
            throw "LoadLibraryExW failed for $dllFull with Win32 error $err"
        }
        [void][CadenceDllProbe]::FreeLibrary($h)
        Write-Host "LoadLibraryExW OK: $dll"
    }

    # Generate a real 1-second 44.1kHz stereo 16-bit PCM WAV file for smoke testing
    $WavPath = Join-Path $TestMediaDir 'smoke_tone.wav'
    $sampleRate = 44100
    $channels = 2
    $bitsPerSample = 16
    $numSamples = $sampleRate
    $dataSize = $numSamples * $channels * ($bitsPerSample / 8)
    $fs = [IO.File]::Create($WavPath)
    $bw = [IO.BinaryWriter]::new($fs)
    try {
        $bw.Write([Text.Encoding]::ASCII.GetBytes('RIFF'))
        $bw.Write([int](36 + $dataSize))
        $bw.Write([Text.Encoding]::ASCII.GetBytes('WAVEfmt '))
        $bw.Write([int]16)
        $bw.Write([int16]1)
        $bw.Write([int16]$channels)
        $bw.Write([int]$sampleRate)
        $bw.Write([int]($sampleRate * $channels * ($bitsPerSample / 8)))
        $bw.Write([int16]($channels * ($bitsPerSample / 8)))
        $bw.Write([int16]$bitsPerSample)
        $bw.Write([Text.Encoding]::ASCII.GetBytes('data'))
        $bw.Write([int]$dataSize)
        for ($i = 0; $i -lt $numSamples; $i++) {
            $sample = [int16]([Math]::Sin(2.0 * [Math]::PI * 440.0 * $i / $sampleRate) * 10000)
            $bw.Write($sample)
            $bw.Write($sample)
        }
    }
    finally {
        $bw.Dispose()
        $fs.Dispose()
    }

    $Exe = Join-Path $ExtractDir 'cadence.exe'
    Write-Host "Running standalone smoke test: $Exe --smoke-test=$WavPath"
    $proc = Start-Process -FilePath $Exe -ArgumentList "--smoke-test=$WavPath" -PassThru -NoNewWindow
    $finished = $proc.WaitForExit(60000)
    if (-not $finished) {
        $proc.Kill()
        throw "Standalone smoke test timed out after 60s."
    }

    $ReportPath = Join-Path $TestMediaDir 'smoke_report.json'
    if (Test-Path $ReportPath) {
        $reportText = Get-Content $ReportPath -Raw
        Write-Host "=== Smoke Test Report ==="
        Write-Host $reportText
        $report = $reportText | ConvertFrom-Json
        if (-not $report.ok) {
            throw "Smoke test reported failure: $($report.error)"
        }
    } else {
        throw "Smoke test did not produce $ReportPath (exit code $($proc.ExitCode))."
    }

    if ($proc.ExitCode -ne 0) {
        throw "Smoke test exited with code $($proc.ExitCode)."
    }

    Start-Sleep -Seconds 1
    $leftover = Get-Process -Name 'cadence' -ErrorAction SilentlyContinue
    if ($leftover) {
        throw "Leftover cadence.exe process detected after clean shutdown!"
    }
    Write-Host "Standalone extracted Windows bundle PASSED smoke test cleanly."
}
finally {
    if (Test-Path $TempRoot) {
        Remove-Item $TempRoot -Recurse -Force -ErrorAction SilentlyContinue
    }
}

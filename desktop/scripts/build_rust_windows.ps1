[CmdletBinding()]
param(
    [string]$Target = 'x86_64-pc-windows-msvc'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$RepoRoot = Resolve-Path (Join-Path $PSScriptRoot '..\..')
$CrateDir = Join-Path $RepoRoot 'desktop\rust\cadence_backend'

Push-Location $CrateDir
try {
    Write-Host "Building cadence_backend ($Target) in release mode..."
    cargo build --release --target $Target
    if ($LASTEXITCODE -ne 0) {
        throw "cargo build failed with exit code $LASTEXITCODE"
    }
    $DllPath = Join-Path $CrateDir "target\$Target\release\cadence_backend.dll"
    if (-not (Test-Path $DllPath -PathType Leaf)) {
        throw "Expected DLL missing: $DllPath"
    }
    $SizeMB = [Math]::Round((Get-Item $DllPath).Length / 1MB, 2)
    Write-Host "Built $DllPath ($SizeMB MB)"
}
finally {
    Pop-Location
}

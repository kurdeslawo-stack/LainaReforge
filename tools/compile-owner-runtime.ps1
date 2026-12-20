[CmdletBinding()]
param(
    [string]$DecisionsPath,
    [string]$OutputPath
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$decisions = if ($DecisionsPath) { [System.IO.Path]::GetFullPath($DecisionsPath) } else { Join-Path $root 'recycling-decisions.yml' }
$output = if ($OutputPath) { [System.IO.Path]::GetFullPath($OutputPath) } else { Join-Path $root 'recycling-runtime.yml' }
$queue = Join-Path $root 'data\recycling-decision-queue.yml'
$jar = Join-Path $root 'LainaReforge.jar'
$work = Join-Path $root 'target\runtime-compile'
$temporaryRuntime = Join-Path $work 'recycling-runtime.yml'
$temporaryReport = Join-Path $work 'report.txt'

try {
    foreach ($required in @($decisions, $queue, $jar)) {
        if (-not (Test-Path -LiteralPath $required -PathType Leaf)) { throw "Brak wymaganego pliku: $required" }
    }
    if (-not (Get-Command 'java' -ErrorAction SilentlyContinue)) {
        throw 'Nie znaleziono Java. Do kompilacji runtime uzyj Java zgodnej z serwerem Paper.'
    }
    New-Item -ItemType Directory -Path $work -Force | Out-Null
    Remove-Item -LiteralPath $temporaryRuntime, $temporaryReport -Force -ErrorAction SilentlyContinue
    Push-Location $root
    try {
        & java -cp $jar 'pl.laina.reforge.catalog.RecyclingRuntimeCompiler' `
            --queue $queue --decisions $decisions --output $temporaryRuntime --report $temporaryReport
    } finally { Pop-Location }
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $temporaryRuntime -PathType Leaf)) {
        throw 'Decyzje zostaly odrzucone. Poprzedni runtime nie zostal zmieniony.'
    }
    $outputDirectory = Split-Path -Parent $output
    if ($outputDirectory) { New-Item -ItemType Directory -Path $outputDirectory -Force | Out-Null }
    Copy-Item -LiteralPath $temporaryRuntime -Destination $output -Force
    Copy-Item -LiteralPath $temporaryReport -Destination (Join-Path $root 'recycling-runtime-report.txt') -Force
    $hash = (Get-FileHash -LiteralPath $output -Algorithm SHA256).Hash
    [System.IO.File]::WriteAllText($output + '.validated.sha256', $hash + [Environment]::NewLine,
        [System.Text.UTF8Encoding]::new($false))
    Write-Host '[OK] Decisions validation'
    Write-Host '[OK] Runtime compilation'
    Write-Host "[OK] Validation receipt: $($output).validated.sha256"
    Write-Host 'RUNTIME_READY' -ForegroundColor Green
    exit 0
} catch {
    Write-Host 'RUNTIME_NOT_CREATED' -ForegroundColor Red
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}

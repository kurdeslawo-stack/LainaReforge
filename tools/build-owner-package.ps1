[CmdletBinding()]
param(
    [string]$RepositoryRoot,
    [string]$OutputPath,
    [string]$JarPath,
    [string]$Maven,
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$root = if ($RepositoryRoot) { [System.IO.Path]::GetFullPath($RepositoryRoot) } else { Split-Path -Parent $PSScriptRoot }
$targetRoot = [System.IO.Path]::GetFullPath((Join-Path $root 'target'))
$output = if ($OutputPath) { [System.IO.Path]::GetFullPath($OutputPath) } else { Join-Path $targetRoot 'LainaReforge-Owner' }

function Resolve-Maven {
    if ($Maven) { return [System.IO.Path]::GetFullPath($Maven) }
    $command = Get-Command 'mvn.cmd' -ErrorAction SilentlyContinue
    if (-not $command) { $command = Get-Command 'mvn' -ErrorAction SilentlyContinue }
    if (-not $command) { throw 'Nie znaleziono Mavena. Podaj -Maven lub uzyj -SkipBuild z gotowym JAR-em.' }
    $command.Source
}

function Resolve-Jar {
    if ($JarPath) {
        $resolved = [System.IO.Path]::GetFullPath($JarPath)
        if (-not (Test-Path -LiteralPath $resolved -PathType Leaf)) { throw "Brak JAR: $resolved" }
        return $resolved
    }
    $candidates = @(Get-ChildItem -LiteralPath $targetRoot -Filter 'LainaReforge-*.jar' -File -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notmatch '(?i)(sources|javadoc|original)' } | Sort-Object Name)
    if ($candidates.Count -ne 1) { throw 'Nie znaleziono jednoznacznego JAR LainaReforge w target/.' }
    $candidates[0].FullName
}

function Write-Utf8NoBom {
    param([string]$Path, [string]$Value)
    [System.IO.File]::WriteAllText($Path, $Value.Replace("`n", [Environment]::NewLine),
        [System.Text.UTF8Encoding]::new($false))
}

try {
    if (-not $SkipBuild) {
        $mavenPath = Resolve-Maven
        Push-Location $root
        try { & $mavenPath -B package } finally { Pop-Location }
        if ($LASTEXITCODE -ne 0) { throw 'Build LainaReforge nie powiodl sie.' }
    }
    $panel = Join-Path $root 'generated\recycling-review-panel\index.html'
    $queue = Join-Path $root 'generated\recycling-decision-queue.yml'
    foreach ($required in @($panel, $queue, (Join-Path $root 'tools\deploy-to-server.ps1'),
            (Join-Path $root 'tools\compile-owner-runtime.ps1'),
            (Join-Path $root 'tools\owner-package-README.txt'))) {
        if (-not (Test-Path -LiteralPath $required -PathType Leaf)) { throw "Brak pliku pakietu: $required" }
    }
    & powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $root 'tools\start-review.ps1') `
        -RepositoryRoot $root -PreflightOnly
    if ($LASTEXITCODE -ne 0) { throw 'Panel nie przeszedl kontroli spojnosci z kolejka.' }
    $jar = Resolve-Jar

    $outputFull = [System.IO.Path]::GetFullPath($output)
    $targetPrefix = $targetRoot.TrimEnd('\') + '\'
    if (-not $outputFull.StartsWith($targetPrefix, [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Output owner package musi znajdowac sie wewnatrz target/: $outputFull"
    }
    if (Test-Path -LiteralPath $outputFull) { Remove-Item -LiteralPath $outputFull -Recurse -Force }
    New-Item -ItemType Directory -Path (Join-Path $outputFull 'reviewer'),
        (Join-Path $outputFull 'tools'), (Join-Path $outputFull 'data') -Force | Out-Null
    Copy-Item -LiteralPath $panel -Destination (Join-Path $outputFull 'reviewer\index.html')
    Copy-Item -LiteralPath $jar -Destination (Join-Path $outputFull 'LainaReforge.jar')
    Copy-Item -LiteralPath $queue -Destination (Join-Path $outputFull 'data\recycling-decision-queue.yml')
    Copy-Item -LiteralPath (Join-Path $root 'tools\deploy-to-server.ps1') -Destination (Join-Path $outputFull 'tools\deploy-to-server.ps1')
    Copy-Item -LiteralPath (Join-Path $root 'tools\compile-owner-runtime.ps1') -Destination (Join-Path $outputFull 'tools\compile-owner-runtime.ps1')

    Write-Utf8NoBom (Join-Path $outputFull 'START-REVIEW.cmd') @'
@echo off
start "" "%~dp0reviewer\index.html"
exit /b 0
'@
    Write-Utf8NoBom (Join-Path $outputFull 'COMPILE-RUNTIME.cmd') @'
@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\compile-owner-runtime.ps1" %*
exit /b %ERRORLEVEL%
'@
    Write-Utf8NoBom (Join-Path $outputFull 'DEPLOY-TO-SERVER.cmd') @'
@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\deploy-to-server.ps1" %*
exit /b %ERRORLEVEL%
'@
    Copy-Item -LiteralPath (Join-Path $root 'tools\owner-package-README.txt') -Destination (Join-Path $outputFull 'README.txt')

    $forbiddenNames = Get-ChildItem -LiteralPath $outputFull -Recurse -File |
        Where-Object { $_.Name -eq 'items.zip' -or $_.FullName -match '(?i)(fixture|player-acceptance)' }
    if ($forbiddenNames) { throw 'Owner package zawiera niedozwolone pliki.' }
    $textFiles = Get-ChildItem -LiteralPath $outputFull -Recurse -File |
        Where-Object { $_.Extension -in @('.cmd', '.ps1', '.txt', '.html', '.yml', '.yaml') }
    foreach ($file in $textFiles) {
        $text = [System.IO.File]::ReadAllText($file.FullName)
        if ($text -match '(?i)([A-Z]:\\(?:Users|UserData|[^\\\s]+Projects)\\|minecraftTest)') {
            throw "Owner package zawiera lokalna sciezke: $($file.FullName)"
        }
    }
    Write-Host "[OK] Owner package: $outputFull"
    Write-Host '[OK] Hygiene scan'
    Write-Host 'OWNER_PACKAGE_READY' -ForegroundColor Green
    exit 0
} catch {
    Write-Host 'OWNER_PACKAGE_FAILED' -ForegroundColor Red
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}

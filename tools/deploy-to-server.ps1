[CmdletBinding()]
param(
    [string]$ServerRoot,
    [string]$RuntimePath,
    [string]$JarPath,
    [string]$RepositoryRoot,
    [string]$BackupRoot
)

$ErrorActionPreference = 'Stop'
$root = if ($RepositoryRoot) {
    [System.IO.Path]::GetFullPath($RepositoryRoot)
} else {
    Split-Path -Parent $PSScriptRoot
}

function Resolve-ServerPath {
    param([string]$RequestedPath)
    $value = $RequestedPath
    if ([string]::IsNullOrWhiteSpace($value)) {
        $value = Read-Host 'Podaj pelna sciezke katalogu serwera Paper'
    }
    if ([string]::IsNullOrWhiteSpace($value)) {
        throw 'Nie podano katalogu serwera. Deployment nie zostal wykonany.'
    }
    [System.IO.Path]::GetFullPath($value.Trim().Trim('"'))
}

function Resolve-PluginJar {
    param([string]$RequestedPath)
    if (-not [string]::IsNullOrWhiteSpace($RequestedPath)) {
        $resolved = [System.IO.Path]::GetFullPath($RequestedPath)
        if (-not (Test-Path -LiteralPath $resolved -PathType Leaf)) {
            throw "Nie znaleziono JAR: $resolved"
        }
        return $resolved
    }
    $packaged = Join-Path $root 'LainaReforge.jar'
    if (Test-Path -LiteralPath $packaged -PathType Leaf) { return $packaged }
    $target = Join-Path $root 'target'
    $candidates = @(Get-ChildItem -LiteralPath $target -Filter 'LainaReforge-*.jar' -File -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notmatch '(?i)(sources|javadoc|original)' } |
        Sort-Object Name)
    if ($candidates.Count -ne 1) {
        throw "Nie znaleziono jednoznacznego artefaktu LainaReforge w: $target. Najpierw wykonaj build."
    }
    $candidates[0].FullName
}

function Test-RuntimeReceipt {
    param([string]$Candidate)
    if (-not (Test-Path -LiteralPath $Candidate -PathType Leaf)) { return $false }
    $receipt = $Candidate + '.validated.sha256'
    if (-not (Test-Path -LiteralPath $receipt -PathType Leaf)) { return $false }
    $expected = ([System.IO.File]::ReadAllText($receipt)).Trim()
    if ($expected -notmatch '^[0-9A-Fa-f]{64}$') { return $false }
    $actual = (Get-FileHash -LiteralPath $Candidate -Algorithm SHA256).Hash
    $expected.Equals($actual, [System.StringComparison]::OrdinalIgnoreCase)
}

function Resolve-ValidatedRuntime {
    param([string]$RequestedPath)
    if (-not [string]::IsNullOrWhiteSpace($RequestedPath)) {
        $resolved = [System.IO.Path]::GetFullPath($RequestedPath)
        if (-not (Test-RuntimeReceipt $resolved)) {
            throw "Runtime nie ma poprawnego potwierdzenia walidacji SHA-256: $resolved"
        }
        return $resolved
    }
    $candidate = Join-Path $root 'recycling-runtime.yml'
    if (Test-RuntimeReceipt $candidate) { return $candidate }
    return $null
}

function Assert-ServerStopped {
    param([string]$Server)
    $port = 25565
    $properties = Join-Path $Server 'server.properties'
    $match = Select-String -LiteralPath $properties -Pattern '^server-port=(\d+)$' | Select-Object -First 1
    if ($match) { $port = [int]$match.Matches[0].Groups[1].Value }
    if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) {
        throw "Serwer prawdopodobnie dziala na porcie $port. Zatrzymaj go samodzielnie i uruchom deploy ponownie."
    }
}

$server = $null
$jarSource = $null
$runtimeSource = $null
$backup = $null
$jarTarget = $null
$runtimeTarget = $null
$jarExisted = $false
$runtimeExisted = $false
$deploymentStarted = $false
$jarStage = $null
$runtimeStage = $null

try {
    $server = Resolve-ServerPath $ServerRoot
    $properties = Join-Path $server 'server.properties'
    $plugins = Join-Path $server 'plugins'
    if (-not (Test-Path -LiteralPath $properties -PathType Leaf) -or
            -not (Test-Path -LiteralPath $plugins -PathType Container)) {
        throw "Wskazany katalog nie wyglada jak serwer Paper (wymagane server.properties i plugins): $server"
    }
    Assert-ServerStopped $server
    Write-Host '[OK] Server path'

    $jarSource = Resolve-PluginJar $JarPath
    $runtimeSource = Resolve-ValidatedRuntime $RuntimePath
    $jarTarget = Join-Path $plugins 'LainaReforge.jar'
    $runtimeTarget = Join-Path $plugins 'LainaReforge\recycling-runtime.yml'
    $jarExisted = Test-Path -LiteralPath $jarTarget -PathType Leaf
    $runtimeExisted = Test-Path -LiteralPath $runtimeTarget -PathType Leaf

    $backupBase = if ($BackupRoot) {
        [System.IO.Path]::GetFullPath($BackupRoot)
    } else {
        Join-Path $root 'target\owner-deploy-backup'
    }
    $backup = Join-Path $backupBase ([DateTime]::UtcNow.ToString('yyyyMMdd-HHmmssfffZ'))
    New-Item -ItemType Directory -Path $backup -Force | Out-Null
    if ($jarExisted) { Copy-Item -LiteralPath $jarTarget -Destination (Join-Path $backup 'LainaReforge.jar') }
    if ($runtimeExisted) { Copy-Item -LiteralPath $runtimeTarget -Destination (Join-Path $backup 'recycling-runtime.yml') }
    $manifestLines = @(
        "server_root=$server"
        "created_utc=$([DateTime]::UtcNow.ToString('o'))"
        "jar_existed=$jarExisted"
        "runtime_existed=$runtimeExisted"
        "runtime_deployed=$($null -ne $runtimeSource)"
    )
    if ($jarExisted) { $manifestLines += "jar_sha256=$((Get-FileHash -LiteralPath $jarTarget -Algorithm SHA256).Hash)" }
    if ($runtimeExisted) { $manifestLines += "runtime_sha256=$((Get-FileHash -LiteralPath $runtimeTarget -Algorithm SHA256).Hash)" }
    $manifest = $manifestLines -join [Environment]::NewLine
    [System.IO.File]::WriteAllText((Join-Path $backup 'manifest.txt'), $manifest + [Environment]::NewLine,
        [System.Text.UTF8Encoding]::new($false))
    Write-Host "[OK] Backup: $backup"

    $jarStage = Join-Path $plugins ('.LainaReforge-' + [Guid]::NewGuid().ToString('N') + '.jar.tmp')
    Copy-Item -LiteralPath $jarSource -Destination $jarStage
    if ($runtimeSource) {
        $pluginData = Split-Path -Parent $runtimeTarget
        New-Item -ItemType Directory -Path $pluginData -Force | Out-Null
        $runtimeStage = Join-Path $pluginData ('.recycling-runtime-' + [Guid]::NewGuid().ToString('N') + '.yml.tmp')
        Copy-Item -LiteralPath $runtimeSource -Destination $runtimeStage
    }

    $deploymentStarted = $true
    Copy-Item -LiteralPath $jarStage -Destination $jarTarget -Force
    if ((Get-FileHash -LiteralPath $jarSource -Algorithm SHA256).Hash -ne
            (Get-FileHash -LiteralPath $jarTarget -Algorithm SHA256).Hash) {
        throw 'Kontrola integralnosci wdrozonego JAR nie powiodla sie.'
    }
    Write-Host '[OK] LainaReforge.jar'
    if ($runtimeSource) {
        Copy-Item -LiteralPath $runtimeStage -Destination $runtimeTarget -Force
        if ((Get-FileHash -LiteralPath $runtimeSource -Algorithm SHA256).Hash -ne
                (Get-FileHash -LiteralPath $runtimeTarget -Algorithm SHA256).Hash) {
            throw 'Kontrola integralnosci wdrozonego runtime nie powiodla sie.'
        }
        Write-Host '[OK] Runtime'
    } else {
        Write-Host '[OK] Runtime: SKIPPED (brak zwalidowanego runtime)'
    }

    Write-Host 'DEPLOYMENT_READY' -ForegroundColor Green
    Write-Host 'Serwer nie zostal uruchomiony. Uruchom go wlasnym sposobem.'
    exit 0
} catch {
    if ($deploymentStarted -and $backup) {
        try {
            $jarBackup = Join-Path $backup 'LainaReforge.jar'
            if ($jarExisted -and (Test-Path -LiteralPath $jarBackup -PathType Leaf)) {
                Copy-Item -LiteralPath $jarBackup -Destination $jarTarget -Force
            } elseif (-not $jarExisted -and $jarTarget) {
                Remove-Item -LiteralPath $jarTarget -Force -ErrorAction SilentlyContinue
            }
            $runtimeBackup = Join-Path $backup 'recycling-runtime.yml'
            if ($runtimeExisted -and (Test-Path -LiteralPath $runtimeBackup -PathType Leaf)) {
                Copy-Item -LiteralPath $runtimeBackup -Destination $runtimeTarget -Force
            } elseif (-not $runtimeExisted -and $runtimeTarget) {
                Remove-Item -LiteralPath $runtimeTarget -Force -ErrorAction SilentlyContinue
            }
        } catch {
            Write-Host 'UWAGA: automatyczne przywrocenie backupu nie powiodlo sie.' -ForegroundColor Red
        }
    }
    Write-Host 'DEPLOYMENT_ABORTED' -ForegroundColor Red
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
} finally {
    if ($jarStage) { Remove-Item -LiteralPath $jarStage -Force -ErrorAction SilentlyContinue }
    if ($runtimeStage) { Remove-Item -LiteralPath $runtimeStage -Force -ErrorAction SilentlyContinue }
}

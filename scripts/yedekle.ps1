$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$timestamp = Get-Date -Format "yyyy-MM-dd_HHmmss"
$backupRoot = Join-Path $root "backups"
$backupDir = Join-Path $backupRoot $timestamp
New-Item -ItemType Directory -Force -Path $backupDir | Out-Null

$envPath = Join-Path $root ".env"
if (-not (Test-Path -LiteralPath $envPath)) { throw "Eksik dosya: .env" }

$envValues = @{}
foreach ($line in [System.IO.File]::ReadLines($envPath)) {
    if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') {
        $envValues[$Matches[1]] = $Matches[2]
    }
}

if (-not $envValues.ContainsKey("MYSQL_ROOT_PASSWORD") -or [string]::IsNullOrEmpty($envValues["MYSQL_ROOT_PASSWORD"])) {
    throw "Eksik env anahtari: MYSQL_ROOT_PASSWORD"
}

$dumpContainerPath = "/tmp/musfar-$timestamp.sql"
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -u root --single-transaction --routines --triggers --default-character-set=utf8mb4 --result-file="$1" "$2"' sh "$dumpContainerPath" musfar
if ($LASTEXITCODE -ne 0) { throw "mysqldump basarisiz" }

$dumpFile = Join-Path $backupDir "musfar.sql"
docker compose cp "mysql:$dumpContainerPath" "$dumpFile"
if ($LASTEXITCODE -ne 0) { throw "dump kopyalama basarisiz" }
docker compose exec -T mysql rm -f "$dumpContainerPath"

$uploadsArchive = Join-Path $backupDir "uploads.tar.gz"
$uploadsContainerPath = "/tmp/uploads-$timestamp.tar.gz"
docker compose exec -T backend tar -czf "$uploadsContainerPath" -C /app uploads
if ($LASTEXITCODE -ne 0) { throw "uploads arsivleme basarisiz" }
docker compose cp "backend:$uploadsContainerPath" "$uploadsArchive"
if ($LASTEXITCODE -ne 0) { throw "uploads kopyalama basarisiz" }
docker compose exec -T backend rm -f "$uploadsContainerPath"

$dirs = Get-ChildItem -Path $backupRoot -Directory | Sort-Object LastWriteTime
if ($dirs.Count -gt 7) {
    $toRemove = $dirs | Select-Object -First ($dirs.Count - 7)
    foreach ($d in $toRemove) {
        Remove-Item -Recurse -Force $d.FullName
    }
}

Write-Host "Yedek tamamlandi: $backupDir"
exit 0

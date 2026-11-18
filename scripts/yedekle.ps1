$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$timestamp = Get-Date -Format "yyyy-MM-dd_HHmmss"
$backupRoot = Join-Path $root "backups"
$backupDir = Join-Path $backupRoot $timestamp
New-Item -ItemType Directory -Force -Path $backupDir | Out-Null

$dbRootPassword = if ($env:MYSQL_ROOT_PASSWORD) { $env:MYSQL_ROOT_PASSWORD } else { "root123" }

$env:MYSQL_PWD = $dbRootPassword

$dumpContainerPath = "/tmp/musfar-$timestamp.sql"
docker compose exec -T -e "MYSQL_PWD=$dbRootPassword" mysql mysqldump -u root --single-transaction --routines --triggers --default-character-set=utf8mb4 --result-file="$dumpContainerPath" musfar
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

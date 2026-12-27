# Daily PostgreSQL 16 backup script for G8 Internal WMS (Windows Task Scheduler 02:00 AM)
param(
    [string]$ContainerName = "g8-wms-postgres",
    [string]$DbName = "warehouse_db",
    [string]$DbUser = "wms_admin",
    [string]$DbHost = "localhost",
    [int]$DbPort = 5432,
    [int]$RetentionDays = 14
)

$ErrorActionPreference = "Stop"

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$BackupDir = Join-Path (Split-Path -Parent $ScriptDir) "backups"
if (-not (Test-Path $BackupDir)) {
    New-Item -ItemType Directory -Path $BackupDir -Force | Out-Null
}

$Timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
$DumpFile = Join-Path $BackupDir "${DbName}_${Timestamp}.dump"
$SqlFile = Join-Path $BackupDir "${DbName}_${Timestamp}.sql"

$dockerRunning = $false
if (Get-Command docker -ErrorAction SilentlyContinue) {
    $runningContainers = docker ps --format "{{.Names}}" 2>$null
    if ($runningContainers -contains $ContainerName) {
        $dockerRunning = $true
    }
}

if ($dockerRunning) {
    Write-Host "[$(Get-Date)] Running pg_dump in Docker container $ContainerName..."
    $RemoteDump = "/tmp/wms_${Timestamp}.dump"
    $RemoteSql = "/tmp/wms_${Timestamp}.sql"
    try {
        docker exec $ContainerName pg_dump -U $DbUser -d $DbName -Fc -f $RemoteDump
        if ($LASTEXITCODE -ne 0) { throw "pg_dump (-Fc) failed inside container $ContainerName with exit code $LASTEXITCODE" }
        docker cp "${ContainerName}:${RemoteDump}" $DumpFile
        if ($LASTEXITCODE -ne 0) { throw "docker cp dump failed with exit code $LASTEXITCODE" }

        docker exec $ContainerName pg_dump -U $DbUser -d $DbName -f $RemoteSql
        if ($LASTEXITCODE -ne 0) { throw "pg_dump (.sql) failed inside container $ContainerName with exit code $LASTEXITCODE" }
        docker cp "${ContainerName}:${RemoteSql}" $SqlFile
        if ($LASTEXITCODE -ne 0) { throw "docker cp sql failed with exit code $LASTEXITCODE" }
    } finally {
        docker exec $ContainerName rm -f $RemoteDump $RemoteSql 2>$null | Out-Null
    }
} else {
    Write-Host "[$(Get-Date)] Running local pg_dump..."
    pg_dump -h $DbHost -p $DbPort -U $DbUser -d $DbName -Fc -f $DumpFile
    if ($LASTEXITCODE -ne 0) { throw "Local pg_dump (-Fc) failed with exit code $LASTEXITCODE" }
    pg_dump -h $DbHost -p $DbPort -U $DbUser -d $DbName -f $SqlFile
    if ($LASTEXITCODE -ne 0) { throw "Local pg_dump (.sql) failed with exit code $LASTEXITCODE" }
}

Write-Host "[$(Get-Date)] Backup created: $DumpFile and $SqlFile"

$Cutoff = (Get-Date).AddDays(-$RetentionDays)
Get-ChildItem -Path $BackupDir -Include *.dump, *.sql, *.sql.gz -File |
    Where-Object { $_.LastWriteTime -lt $Cutoff } |
    Remove-Item -Force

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
    docker exec $ContainerName pg_dump -U $DbUser -d $DbName -Fc | Set-Content -Path $DumpFile -AsByteStream
    docker exec $ContainerName pg_dump -U $DbUser -d $DbName | Out-File -FilePath $SqlFile -Encoding utf8
} else {
    Write-Host "[$(Get-Date)] Running local pg_dump..."
    pg_dump -h $DbHost -p $DbPort -U $DbUser -d $DbName -Fc -f $DumpFile
    pg_dump -h $DbHost -p $DbPort -U $DbUser -d $DbName -f $SqlFile
}

Write-Host "[$(Get-Date)] Backup created: $DumpFile and $SqlFile"

$Cutoff = (Get-Date).AddDays(-$RetentionDays)
Get-ChildItem -Path $BackupDir -Include *.dump, *.sql, *.sql.gz -File |
    Where-Object { $_.LastWriteTime -lt $Cutoff } |
    Remove-Item -Force

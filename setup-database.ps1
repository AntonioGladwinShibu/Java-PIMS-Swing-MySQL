# Import the PIMS schema into an existing MySQL installation.
# Does not reset the root password or stop the MySQL server.
$ErrorActionPreference = 'Stop'
$user = if ($env:PIMS_DB_USER) { $env:PIMS_DB_USER } else { 'root' }
$mysql = Get-Command mysql -ErrorAction SilentlyContinue
if (-not $mysql) { throw 'Add the MySQL bin directory to PATH before running this script.' }
$schema = (Join-Path $PSScriptRoot 'schema.sql').Replace('\', '/')
& $mysql.Source --user=$user --password --execute="source $schema"
if ($LASTEXITCODE -ne 0) { throw 'Schema import failed.' }
Write-Host 'PIMS schema imported. Set PIMS_DB_PASSWORD separately before launching PIMS.'

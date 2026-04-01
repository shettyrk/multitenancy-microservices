param(
    [int]$Port = 4173
)

$serverScript = Join-Path $PSScriptRoot "server.js"

if (-not (Test-Path $serverScript)) {
    Write-Error "Missing server.js in $PSScriptRoot"
    exit 1
}

node $serverScript $Port

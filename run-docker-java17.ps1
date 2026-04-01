$buildScript = Join-Path $PSScriptRoot "build-java17.ps1"

& $buildScript clean package -DskipTests
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

docker compose up -d --build
exit $LASTEXITCODE

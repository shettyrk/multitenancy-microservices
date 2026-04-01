param(
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$MavenArgs
)

function Test-Java17Home {
    param([string]$PathValue)

    if ([string]::IsNullOrWhiteSpace($PathValue) -or -not (Test-Path $PathValue)) {
        return $false
    }

    $releaseFile = Join-Path $PathValue "release"
    if (-not (Test-Path $releaseFile)) {
        return $false
    }

    return Select-String -Path $releaseFile -Pattern 'JAVA_VERSION="17' -Quiet
}

if (-not $MavenArgs -or $MavenArgs.Count -eq 0) {
    $MavenArgs = @("clean", "package", "-DskipTests")
}

$javaHomeCandidates = @(
    $env:JAVA_HOME,
    "C:\Program Files\Java\jdk-17"
) | Where-Object { $_ }

$javaHome = $javaHomeCandidates | Where-Object { Test-Java17Home $_ } | Select-Object -First 1
if ($javaHome) {
    $env:JAVA_HOME = $javaHome
    $env:Path = "$javaHome\bin;$env:Path"
} else {
    $javaVersion = & java -version 2>&1
    if ($LASTEXITCODE -ne 0 -or ($javaVersion -join "`n") -notmatch 'version "17\.') {
        Write-Error "Java 17 was not found. Set JAVA_HOME to a Java 17 installation or install Java 17 on PATH."
        exit 1
    }
}

$maven = Get-Command mvn -ErrorAction SilentlyContinue
if (-not $maven) {
    Write-Error "Maven was not found on PATH."
    exit 1
}

& $maven.Source @MavenArgs
exit $LASTEXITCODE

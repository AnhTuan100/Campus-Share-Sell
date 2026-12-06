# Only creates a disposable loopback database. Does not pull images or start Docker Desktop.
param([switch]$AllTests)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$composeFile = Join-Path $PSScriptRoot 'compose.integration.yml'
$previousEnvironment = @{}
$databaseStarted = $false

& docker info --format '{{.ServerVersion}}' | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Docker Engine must already be running.' }
& docker image inspect postgres:16 *> $null
if ($LASTEXITCODE -ne 0) {
    throw 'postgres:16 is not cached. Obtain approval and pull the image separately before running this script.'
}

$random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 24
$random.GetBytes($bytes)
$random.Dispose()
$testPassword = ([System.BitConverter]::ToString($bytes)).Replace('-', '').ToLowerInvariant()

try {
    $isolatedEnvironment = @{
        POSTGRES_TEST_PASSWORD = $testPassword
        SPRING_DATASOURCE_PASSWORD = $testPassword
        SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5432/campus_share_ci'
        SPRING_DATASOURCE_USERNAME = 'campus_share_ci'
        SPRING_JPA_HIBERNATE_DDL_AUTO = 'create-drop'
        SPRING_CONFIG_IMPORT = ''
        SPRING_PROFILES_ACTIVE = 'default'
        SPRING_APPLICATION_JSON = ''
        JWT_SECRET = $testPassword
        CLOUDINARY_CLOUD_NAME = ''
        CLOUDINARY_API_KEY = ''
        CLOUDINARY_API_SECRET = ''
        RUN_EPHEMERAL_DB_TESTS = 'true'
    }
    foreach ($name in $isolatedEnvironment.Keys) {
        $previousEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
        [Environment]::SetEnvironmentVariable($name, $isolatedEnvironment[$name], 'Process')
    }
    $databaseStarted = $true
    & docker compose -f $composeFile up --detach --wait --pull never
    if ($LASTEXITCODE -ne 0) { throw 'Disposable database could not start; check whether port 5432 is already occupied.' }
    Push-Location (Join-Path $repoRoot 'backend')
    try {
        $mavenArguments = @('-o', '-Duser.timezone=Asia/Ho_Chi_Minh', '-Dspring.config.import=')
        if (-not $AllTests) { $mavenArguments += '-Dtest=PostgresIntegrityIntegrationTest' }
        $mavenArguments += 'verify'
        & .\mvnw.cmd @mavenArguments
        if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL integrity tests failed.' }
    } finally { Pop-Location }
} finally {
    try {
        if ($databaseStarted) {
            & docker compose -f $composeFile down
            if ($LASTEXITCODE -ne 0) { Write-Warning 'Disposable container cleanup failed; inspect campus-share-integration.' }
        }
    } finally {
        foreach ($name in $previousEnvironment.Keys) {
            [Environment]::SetEnvironmentVariable($name, $previousEnvironment[$name], 'Process')
        }
    }
}

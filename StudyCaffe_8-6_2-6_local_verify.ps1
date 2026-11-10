param(
    [string]$LogDirectory = (Join-Path $PSScriptRoot ('exports/frontend-2-6-' + (Get-Date -Format 'yyyyMMdd-HHmmss'))),
    [switch]$NoAudit
)

$ErrorActionPreference = 'Stop'
$frontendDirectory = Join-Path $PSScriptRoot 'frontend'
$npmCommand = (Get-Command npm.cmd -ErrorAction Stop).Source
$LogDirectory = [System.IO.Path]::GetFullPath($LogDirectory)
New-Item -ItemType Directory -Path $LogDirectory -Force | Out-Null
$results = @()
Push-Location $frontendDirectory
try {
    @(
        "Recorded at: $([DateTimeOffset]::Now.ToString('o'))"
        "Node: $(& node --version)"
        "npm: $(& $npmCommand --version)"
        "Lockfile SHA256: $((Get-FileHash package-lock.json -Algorithm SHA256).Hash)"
        "npm audit disabled: $NoAudit"
        'Scope: dependency installation and local regression; real OAuth/browser E2E is separate.'
    ) | Set-Content (Join-Path $LogDirectory 'environment.txt') -Encoding utf8

    $installArguments = @('ci')
    if ($NoAudit) { $installArguments += '--no-audit' }
    $stages = @(
        @{ Name = '01-npm-ci'; Arguments = $installArguments },
        @{ Name = '02-npm-test'; Arguments = @('test') },
        @{ Name = '03-npm-lint'; Arguments = @('run', 'lint') },
        @{ Name = '04-npm-build'; Arguments = @('run', 'build') }
    )
    foreach ($stage in $stages) {
        $stageArguments = $stage.Arguments
        $started = [DateTimeOffset]::Now
        Write-Output "Starting $($stage.Name)"
        # Keep native stderr in the full log without treating warnings as exceptions.
        $ErrorActionPreference = 'Continue'
        & $npmCommand @stageArguments 2>&1 | Tee-Object -FilePath (Join-Path $LogDirectory "$($stage.Name).log")
        $stageExitCode = $LASTEXITCODE
        $ErrorActionPreference = 'Stop'
        $results += [pscustomobject]@{
            stage = $stage.Name
            exitCode = $stageExitCode
            startedAt = $started.ToString('o')
            finishedAt = [DateTimeOffset]::Now.ToString('o')
        }
        ConvertTo-Json -InputObject @($results) | Set-Content (Join-Path $LogDirectory 'results.json') -Encoding utf8
        if ($stageExitCode -ne 0) {
            throw "$($stage.Name) failed (exit $stageExitCode). Logs: $LogDirectory"
        }
    }
    Write-Output "Local regression passed. Real OAuth/browser E2E remains separate. Logs: $LogDirectory"
} finally {
    Pop-Location
}

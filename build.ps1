$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$Backend = Join-Path $Root 'backend'
$Frontend = Join-Path $Root 'frontend'
$BackendOnly = $args -contains '--backend-only'

Write-Host '=== CUBEVERSE build ==='
$Javac = Get-Command javac -ErrorAction SilentlyContinue
if (-not $Javac) { throw 'javac not found. Install JDK 21+ and add its bin directory to PATH.' }

Write-Host '[1/3] Compiling backend...'
if (-not (Test-Path -LiteralPath (Join-Path $Backend 'src/main/java'))) { throw "Backend source folder not found: $Backend" }
$BuildDir = Join-Path $Backend 'build'
if (Test-Path -LiteralPath $BuildDir) { Remove-Item -LiteralPath $BuildDir -Recurse -Force }
$Classes = Join-Path $BuildDir 'classes'
New-Item -ItemType Directory -Path $Classes -Force | Out-Null
$Sources = @(Get-ChildItem -LiteralPath (Join-Path $Backend 'src/main/java') -Recurse -File -Filter '*.java' | ForEach-Object { $_.FullName })
if ($Sources.Count -eq 0) { throw 'No backend Java source files were found.' }
Write-Host ("      Found {0} Java source files." -f $Sources.Count)
& javac -encoding UTF-8 -Xlint:all -d $Classes @Sources
if ($LASTEXITCODE -ne 0) { throw "Backend compilation failed (javac exit code $LASTEXITCODE)." }
Write-Host '      Backend compilation successful.'

if ($BackendOnly) { Write-Host 'Build finished successfully.'; exit 0 }

Write-Host '[2/3] Checking frontend dependencies...'
if (-not (Get-Command npm -ErrorAction SilentlyContinue)) { throw 'npm not found. Install Node.js 20.19+.' }
if (-not (Test-Path -LiteralPath (Join-Path $Frontend 'node_modules'))) {
    Push-Location $Frontend
    try { & npm install; if ($LASTEXITCODE -ne 0) { throw "npm install failed (exit code $LASTEXITCODE)." } }
    finally { Pop-Location }
}

Write-Host '[3/3] Building frontend...'
Push-Location $Frontend
try { & npm run build; if ($LASTEXITCODE -ne 0) { throw "Frontend build failed (exit code $LASTEXITCODE)." } }
finally { Pop-Location }
Write-Host 'Build finished successfully.'

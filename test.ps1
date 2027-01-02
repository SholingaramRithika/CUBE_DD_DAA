$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$Backend = Join-Path $Root 'backend'
$Frontend = Join-Path $Root 'frontend'
if (-not (Get-Command javac -ErrorAction SilentlyContinue)) { throw 'javac not found. Install JDK 21+.' }

Write-Host '[1/3] Compiling backend and tests...'
$BuildDir = Join-Path $Backend 'build'
if (Test-Path -LiteralPath $BuildDir) { Remove-Item -LiteralPath $BuildDir -Recurse -Force }
$Classes = Join-Path $BuildDir 'classes'
$TestClasses = Join-Path $BuildDir 'test-classes'
New-Item -ItemType Directory -Path $Classes,$TestClasses -Force | Out-Null
$MainSources = @(Get-ChildItem -LiteralPath (Join-Path $Backend 'src/main/java') -Recurse -File -Filter '*.java' | ForEach-Object { $_.FullName })
$TestSources = @(Get-ChildItem -LiteralPath (Join-Path $Backend 'src/test/java') -Recurse -File -Filter '*.java' | ForEach-Object { $_.FullName })
if ($MainSources.Count -eq 0 -or $TestSources.Count -eq 0) { throw 'Backend main or test Java sources are missing.' }
& javac -encoding UTF-8 -d $Classes @MainSources
if ($LASTEXITCODE -ne 0) { throw "Backend compile failed (exit code $LASTEXITCODE)." }
$JUnit = Join-Path $Backend 'lib/junit-platform-console-standalone.jar'
if (-not (Test-Path -LiteralPath $JUnit)) { throw "JUnit launcher not found: $JUnit" }
$TestCp = "$Classes;$JUnit"
& javac -encoding UTF-8 -cp $TestCp -d $TestClasses @TestSources
if ($LASTEXITCODE -ne 0) { throw "Backend test compilation failed (exit code $LASTEXITCODE)." }

Write-Host '[2/3] Running JUnit tests...'
$RuntimeCp = "$Classes;$TestClasses"
& java -jar $JUnit -cp $RuntimeCp --scan-class-path $TestClasses --disable-banner --details=summary
if ($LASTEXITCODE -ne 0) { throw "Backend tests failed (exit code $LASTEXITCODE)." }

Write-Host '[3/3] Running frontend tests...'
if (-not (Get-Command npm -ErrorAction SilentlyContinue)) { throw 'npm not found. Install Node.js 20.19+.' }
Push-Location $Frontend
try {
    if (-not (Test-Path -LiteralPath 'node_modules')) { & npm install; if ($LASTEXITCODE -ne 0) { throw 'npm install failed.' } }
    & npm test
    if ($LASTEXITCODE -ne 0) { throw "Frontend tests failed (exit code $LASTEXITCODE)." }
}
finally { Pop-Location }
Write-Host 'All tests passed.'

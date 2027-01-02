$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$Backend = Join-Path $Root 'backend'
$Frontend = Join-Path $Root 'frontend'
$BuildScript = Join-Path $PSScriptRoot 'build.ps1'
$BackendUrl = 'http://127.0.0.1:8080/api/health'
$FrontendUrl = 'http://127.0.0.1:5173/'

function Test-HttpReady([string]$Url) {
    try {
        $request = [System.Net.WebRequest]::Create($Url)
        $request.Timeout = 1500
        $request.ReadWriteTimeout = 1500
        $response = $request.GetResponse()
        $response.Close()
        return $true
    }
    catch { return $false }
}

function Wait-ForHttp([string]$Url, [string]$Label, [int]$TimeoutSeconds, $Process) {
    Write-Host "Waiting for $Label at $Url ..."
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-HttpReady $Url) {
            Write-Host "$Label is responding."
            return $true
        }
        if ($Process -and $Process.HasExited) {
            Write-Host "ERROR: The $Label launcher process exited with code $($Process.ExitCode)."
            return $false
        }
        Start-Sleep -Seconds 1
    }
    Write-Host "ERROR: $Label did not respond within $TimeoutSeconds seconds."
    return $false
}

Write-Host '=============================================='
Write-Host '  CUBEVERSE  ROLL - COLLECT - CONQUER'
Write-Host '=============================================='
Write-Host "Project: $Root"
Write-Host ''

foreach ($tool in @('java', 'javac', 'node', 'npm')) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        throw "$tool was not found on PATH. Install the required JDK 21+ and Node.js 20.19+ and reopen this window."
    }
}

Write-Host '[1/4] Runtime versions'
java -version
node -v
npm -v

Write-Host '[2/4] Building backend and frontend'
& powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File $BuildScript
if ($LASTEXITCODE -ne 0) {
    throw "Build failed with exit code $LASTEXITCODE. Review the build output above."
}

$MainClass = Join-Path $Backend 'build/classes/com/cubeverse/Main.class'
if (-not (Test-Path -LiteralPath $MainClass)) {
    throw "Backend main class was not generated: $MainClass"
}

Write-Host '[3/4] Starting backend and frontend in separate windows'
$BackendProcess = Start-Process -FilePath $env:ComSpec `
    -ArgumentList @('/k', 'java -cp build/classes com.cubeverse.Main 8080') `
    -WorkingDirectory $Backend -PassThru

$FrontendProcess = Start-Process -FilePath $env:ComSpec `
    -ArgumentList @('/k', 'npm run dev -- --host 127.0.0.1 --port 5173 --strictPort') `
    -WorkingDirectory $Frontend -PassThru

Write-Host "Backend console PID: $($BackendProcess.Id)"
Write-Host "Frontend console PID: $($FrontendProcess.Id)"

Write-Host '[4/4] Verifying both servers before opening the browser'
$backendReady = Wait-ForHttp $BackendUrl 'Backend API' 60 $BackendProcess
if (-not $backendReady) {
    throw 'Backend did not start. Keep the CUBEVERSE Backend window open and inspect its error message.'
}
$frontendReady = Wait-ForHttp $FrontendUrl 'Frontend website' 90 $FrontendProcess
if (-not $frontendReady) {
    throw 'Frontend did not start. Keep the CUBEVERSE Frontend window open and inspect its error message.'
}

Write-Host ''
Write-Host 'CUBEVERSE is ready.'
Write-Host "Game: $FrontendUrl"
Write-Host "API:  $BackendUrl"
Write-Host 'Both server windows must remain open while you play.'
Start-Process $FrontendUrl

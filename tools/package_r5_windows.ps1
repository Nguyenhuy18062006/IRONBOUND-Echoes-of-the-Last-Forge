param(
    [string] $Destination = 'build/r5-windows'
)

$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$jpackage = (Get-Command jpackage.exe -ErrorAction Stop).Source
$handoff = Join-Path $project 'frontend/art-source/release-r5/IRONBOUND_R5_1_0_HANDOFF'
$manifest = Get-Content -Raw -Encoding UTF8 (Join-Path $handoff 'R5_Art_Manifest.json') | ConvertFrom-Json
$icon = Join-Path $handoff $manifest.appIdentity.icoPath
if (-not (Test-Path -LiteralPath $icon -PathType Leaf)) {
    throw "Thiếu biểu tượng ICO trong bộ bàn giao R5: $icon"
}

Push-Location $project
try {
    & .\gradlew.bat --offline :lwjgl3:stageWindowsPlayer
    if ($LASTEXITCODE -ne 0) { throw 'Gradle không tạo được bộ thư viện người chơi.' }
    $inputPath = (Resolve-Path 'frontend/lwjgl3/build/windows-player/input').Path
    $destinationPath = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Destination)
    & $jpackage --type app-image --input $inputPath --dest $destinationPath --name IRONBOUND `
        --app-version 5.1.0 --main-jar ironbound-player.jar --main-class gearsmith.desktop.PlayerLauncher `
        --java-options '--enable-native-access=ALL-UNNAMED' --icon $icon
    if ($LASTEXITCODE -ne 0) { throw 'jpackage không tạo được ứng dụng Windows.' }
    Get-Item -LiteralPath (Join-Path $destinationPath 'IRONBOUND/IRONBOUND.exe')
} finally {
    Pop-Location
}

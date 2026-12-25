param(
    [string] $Destination = 'build/windows-release',
    [string] $RuntimeImage
)

$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$jpackage = (Get-Command jpackage.exe -ErrorAction Stop).Source
$icon = Join-Path $project 'frontend/lwjgl3/src/main/resources/icons/IRONBOUND.ico'
if (-not (Test-Path -LiteralPath $icon -PathType Leaf)) {
    throw "Thiếu biểu tượng ICO trong bộ bàn giao R5: $icon"
}

Push-Location $project
try {
    $destinationPath = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Destination)
    $name = 'IRONBOUND-R521'
    $existingImage = Join-Path $destinationPath $name
    if (Test-Path -LiteralPath $existingImage) {
        throw "Đã có bản IRONBOUND tại $existingImage. Chọn -Destination khác để giữ bản hiện tại."
    }
    & .\gradlew.bat --offline :lwjgl3:stagePlatformerPreview
    if ($LASTEXITCODE -ne 0) { throw 'Gradle không tạo được bộ thư viện platformer.' }
    $inputPath = (Resolve-Path 'frontend/lwjgl3/build/windows-platformer/input').Path
    $runtime = @()
    if ($RuntimeImage) { $runtime = @('--runtime-image', (Resolve-Path -LiteralPath $RuntimeImage).Path) }
    & $jpackage --type app-image --input $inputPath --dest $destinationPath --name $name `
        --app-version 5.2.1 --main-jar ironbound-r521-preview.jar --main-class gearsmith.desktop.DesktopLauncher `
        --arguments '--platformer-preview' --java-options '--enable-native-access=ALL-UNNAMED' --icon $icon @runtime
    if ($LASTEXITCODE -ne 0) { throw 'jpackage không tạo được ứng dụng Windows.' }
    Get-Item -LiteralPath (Join-Path $existingImage "$name.exe")
} finally {
    Pop-Location
}

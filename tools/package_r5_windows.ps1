param(
    [string] $Destination = 'build/windows-release',
    [string] $RuntimeImage
)

$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$jpackage = (Get-Command jpackage.exe -ErrorAction Stop).Source
$python = (Get-Command python.exe -ErrorAction Stop).Source
$icon = Join-Path $project 'frontend/lwjgl3/src/main/resources/icons/IRONBOUND.ico'
if (-not (Test-Path -LiteralPath $icon -PathType Leaf)) {
    throw "Thiếu biểu tượng ICO trong bộ bàn giao R5: $icon"
}

Push-Location $project
try {
    $name = 'IRONBOUND-R53'
    $destinationPath = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Destination)
    [void][IO.Directory]::CreateDirectory($destinationPath)
    $existingImage = Join-Path $destinationPath $name
    $staging = Join-Path $destinationPath ('.ironbound-stage-' + [Guid]::NewGuid().ToString('N'))
    New-Item -Path $staging -ItemType Directory | Out-Null
    $previousImage = Join-Path $staging 'previous'
    $stagedImage = Join-Path $staging $name
    $published = $false
    & .\gradlew.bat --offline :lwjgl3:installDist
    if ($LASTEXITCODE -ne 0) { throw 'Gradle không tạo được bộ thư viện platformer.' }
    $inputPath = (Resolve-Path 'frontend/lwjgl3/build/install/lwjgl3/lib').Path
    $runtime = @()
    if ($RuntimeImage) { $runtime = @('--runtime-image', (Resolve-Path -LiteralPath $RuntimeImage).Path) }
    & $jpackage --type app-image --input $inputPath --dest $staging --name $name `
        --app-version 5.3.2 --main-jar lwjgl3.jar --main-class gearsmith.desktop.DesktopLauncher `
        --java-options '--enable-native-access=ALL-UNNAMED' --icon $icon @runtime
    if ($LASTEXITCODE -ne 0) { throw 'jpackage không tạo được ứng dụng Windows.' }
    & $python -X utf8 tools/qa/check_windows_exe.py --exe (Join-Path $stagedImage "$name.exe") --output 'build/qa/windows-package'
    if ($LASTEXITCODE -ne 0) { throw 'App-image mới không qua smoke test.' }

    if (Test-Path -LiteralPath $existingImage) {
        $existing = Get-Item -LiteralPath $existingImage -Force
        if (!$existing.PSIsContainer -or ($existing.Attributes -band [IO.FileAttributes]::ReparsePoint) -or
            !(Test-Path -LiteralPath (Join-Path $existingImage "$name.exe") -PathType Leaf) -or
            !(Test-Path -LiteralPath (Join-Path $existingImage "app/$name.cfg") -PathType Leaf) -or
            (Get-ChildItem -LiteralPath $existingImage -Recurse -Force -Attributes ReparsePoint)) {
            throw "Đích app-image không hợp lệ: $existingImage"
        }
        $liveExe = Join-Path $existingImage "$name.exe"
        if (Get-Process -Name $name -ErrorAction SilentlyContinue | Where-Object { $_.Path -eq $liveExe }) {
            throw 'Đóng IRONBOUND trước khi thay bản Windows đang dùng.'
        }
        Move-Item -LiteralPath $existingImage -Destination $previousImage
    }
    try {
        Move-Item -LiteralPath $stagedImage -Destination $existingImage
        $published = $true
    } catch {
        if ((Test-Path -LiteralPath $previousImage) -and !(Test-Path -LiteralPath $existingImage)) {
            Move-Item -LiteralPath $previousImage -Destination $existingImage
        }
        throw
    }
    Get-Item -LiteralPath (Join-Path $existingImage "$name.exe")
} finally {
    if ($staging -and (Test-Path -LiteralPath $staging) -and ($published -or !(Test-Path -LiteralPath $previousImage))) {
        $stagingPath = (Resolve-Path -LiteralPath $staging).Path
        if ([IO.Path]::GetDirectoryName($stagingPath) -eq $destinationPath -and
            [IO.Path]::GetFileName($stagingPath) -like '.ironbound-stage-*' -and
            !((Get-Item -LiteralPath $stagingPath -Force).Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            try {
                Remove-Item -LiteralPath $stagingPath -Recurse -Force
            } catch {
                Write-Warning "Còn tệp trong thư mục tạm $stagingPath. $($_.Exception.Message)"
                if ($published) { throw }
            }
        }
    }
    Pop-Location
}

param(
    [string]$SetupPath
)

$ErrorActionPreference = "Stop"
$repo = Split-Path -Parent $PSScriptRoot
if (-not $SetupPath) {
    $SetupPath = Join-Path $repo "desktopApp/build/compose/binaries/main/exe/QUANTBIT-0.2.0.exe"
}
$setup = (Resolve-Path $SetupPath).Path
$shortcut = Join-Path $env:APPDATA "Microsoft/Windows/Start Menu/Programs/QUANTBIT/QUANTBIT.lnk"
$appProcess = $null
$windowProcess = $null
$target = $null

function Wait-QuantbitWindow([int]$ProcessId) {
    $deadline = [DateTime]::UtcNow.AddSeconds(15)
    do {
        $root = Get-CimInstance Win32_Process -Filter "ProcessId = $ProcessId"
        $children = Get-CimInstance Win32_Process |
            Where-Object { $_.ParentProcessId -eq $ProcessId -and $_.Name -eq "QUANTBIT.exe" }
        $ids = @($ProcessId, $root.ParentProcessId) + @($children.ProcessId) | Select-Object -Unique
        $window = Get-Process -Id $ids -ErrorAction SilentlyContinue |
            Where-Object { $_.MainWindowHandle -ne 0 -and $_.MainWindowTitle -eq "QUANTBIT" } |
            Select-Object -First 1
        if ($window) {
            return $window
        }
        Start-Sleep -Milliseconds 200
    } while ([DateTime]::UtcNow -lt $deadline)
    throw "Installed application window was not found"
}

try {
    $installer = Start-Process -FilePath $setup -ArgumentList "/quiet" -Wait -PassThru
    if ($installer.ExitCode -ne 0) {
        throw "Installer exited with code $($installer.ExitCode)"
    }
    if (-not (Test-Path $shortcut)) {
        throw "Start Menu shortcut is missing"
    }
    $target = (New-Object -ComObject WScript.Shell).CreateShortcut($shortcut).TargetPath
    $directory = Split-Path $target -Parent
    $required = @(
        $target,
        (Join-Path $directory "runtime"),
        (Join-Path $directory "app/resources/READ_ME.txt"),
        (Join-Path $directory "app/resources/LICENSE.md"),
        (Join-Path $directory "app/resources/docs/runtime-licences.md"),
        (Join-Path $directory "app/resources/licenses/bouncycastle-LICENSE.md"),
        (Join-Path $directory "app/resources/licenses/protobuf-LICENSE.txt")
    )
    $missing = $required | Where-Object { -not (Test-Path $_) }
    if ($missing) {
        throw "Installed resources are missing"
    }
    $readme = Get-Content (Join-Path $directory "app/resources/READ_ME.txt") -Raw
    if (-not $readme.Contains("/quiet")) {
        throw "Installed instructions are stale"
    }

    $appProcess = Start-Process -FilePath $target -PassThru
    $windowProcess = Wait-QuantbitWindow -ProcessId $appProcess.Id
    $launched = $true
    if (-not $windowProcess.CloseMainWindow()) {
        throw "Could not close the installed application window"
    }
    if (-not $appProcess.WaitForExit(15000)) {
        throw "Installed application did not close"
    }
}
finally {
    if ($windowProcess -and -not $windowProcess.HasExited) {
        $windowProcess.CloseMainWindow() | Out-Null
        if (-not $windowProcess.WaitForExit(5000)) {
            $windowProcess.Kill()
        }
    }
    if ($appProcess -and -not $appProcess.HasExited) {
        if (-not $appProcess.WaitForExit(5000)) {
            $appProcess.Kill()
        }
    }
    $paths = @(
        "HKCU:/Software/Microsoft/Windows/CurrentVersion/Uninstall/*",
        "HKLM:/Software/Microsoft/Windows/CurrentVersion/Uninstall/*",
        "HKLM:/Software/WOW6432Node/Microsoft/Windows/CurrentVersion/Uninstall/*"
    )
    $entry = Get-ItemProperty $paths -ErrorAction SilentlyContinue |
        Where-Object { $_.DisplayName -eq "QUANTBIT" } |
        Select-Object -First 1
    if ($entry) {
        $argument = $entry.UninstallString -replace "^MsiExec.exe\s+", ""
        $uninstall = Start-Process -FilePath "msiexec.exe" -ArgumentList $argument, "/qn" -Wait -PassThru
        if ($uninstall.ExitCode -ne 0) {
            throw "Uninstall exited with code $($uninstall.ExitCode)"
        }
    }
}

if (-not $target) {
    throw "Installation target was not created"
}

$uninstalled = -not (Test-Path $target) -and -not (Test-Path $shortcut)
if (-not $uninstalled) {
    throw "Uninstall left the test application or shortcut behind"
}

[PSCustomObject]@{
    Installed = $true
    RuntimeLicencesIncluded = $true
    ReadMeUpdated = $true
    Launched = $launched
    Uninstalled = $uninstalled
}

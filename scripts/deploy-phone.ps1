<#
.SYNOPSIS
    One-click lossless update script for GoodsCollecting over Wireless ADB or USB.
    Preserves all Room SQLite data and custom card icons via `adb install -r`.

.EXAMPLES
    # 1) Build Release APK (with unit tests) and update the connected phone
    .\scripts\deploy-phone.ps1

    # 2) Connect to phone over Wi-Fi (Wireless Debugging) and update
    .\scripts\deploy-phone.ps1 -Connect 192.168.1.25:38421

    # 3) First-time Wireless Debugging pairing, then connect & install
    .\scripts\deploy-phone.ps1 -Pair 192.168.1.25:41235 -PairCode 123456 -Connect 192.168.1.25:38421

    # 4) Ultra-fast UI tweak iteration (skip unit tests)
    .\scripts\deploy-phone.ps1 -SkipTests

    # 5) Install already-built APK without recompiling
    .\scripts\deploy-phone.ps1 -SkipBuild
#>
[CmdletBinding()]
param(
    [string]$Device = "",
    [string]$Connect = "",
    [string]$Pair = "",
    [string]$PairCode = "",
    [switch]$SkipTests,
    [switch]$SkipBuild,
    [switch]$DebugBuild
)

$ErrorActionPreference = "Continue"
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location $repoRoot

function Resolve-AdbPath {
    if (Get-Command adb -ErrorAction SilentlyContinue) {
        return (Get-Command adb).Source
    }
    $candidates = @()
    if ($env:ANDROID_HOME) { $candidates += (Join-Path $env:ANDROID_HOME "platform-tools\adb.exe") }
    if ($env:ANDROID_SDK_ROOT) { $candidates += (Join-Path $env:ANDROID_SDK_ROOT "platform-tools\adb.exe") }

    $localProps = Join-Path $repoRoot "local.properties"
    if (Test-Path $localProps) {
        $sdkLine = Get-Content $localProps | Where-Object { $_ -match "^\s*sdk\.dir\s*=" } | Select-Object -First 1
        if ($sdkLine) {
            $rawDir = ($sdkLine -split "=", 2)[1].Trim()
            $unescaped = $rawDir -replace "\\:", ":" -replace "\\\\", "\"
            $candidates += (Join-Path $unescaped "platform-tools\adb.exe")
        }
    }

    foreach ($p in $candidates) {
        if ($p -and (Test-Path $p)) { return $p }
    }
    return $null
}

try {
    $adb = Resolve-AdbPath
    if (-not $adb) {
        Write-Host "[ERROR] adb.exe not found. Set ANDROID_HOME or local.properties (sdk.dir)." -ForegroundColor Red
        exit 1
    }

    # Step 1: Build APK (clearing local proxy vars so Aliyun mirrors avoid TLS drops)
    if (-not $SkipBuild) {
        $tasks = @()
        if (-not $SkipTests) { $tasks += "testDebugUnitTest" }
        $tasks += $(if ($DebugBuild) { "assembleDebug" } else { "assembleRelease" })

        Write-Host "`n==> [1/3] Running Gradle: $($tasks -join ' ')" -ForegroundColor Cyan
        $oldHttp = $env:HTTP_PROXY
        $oldHttps = $env:HTTPS_PROXY
        $env:HTTP_PROXY = ""
        $env:HTTPS_PROXY = ""
        try {
            & .\gradlew.bat @tasks --no-daemon --console=plain
            $gradleExit = $LASTEXITCODE
        } finally {
            $env:HTTP_PROXY = $oldHttp
            $env:HTTPS_PROXY = $oldHttps
        }
        if ($gradleExit -ne 0) {
            Write-Host "[ERROR] Gradle build/test failed (exit $gradleExit). Aborting install." -ForegroundColor Red
            exit $gradleExit
        }
    }

    $apkRelPath = if ($DebugBuild) {
        "app\build\outputs\apk\debug\app-debug.apk"
    } else {
        "app\build\outputs\apk\release\app-release.apk"
    }
    $apkPath = Join-Path $repoRoot $apkRelPath
    if (-not (Test-Path $apkPath)) {
        Write-Host "[ERROR] APK not found: $apkPath" -ForegroundColor Red
        exit 1
    }
    $sizeMb = [math]::Round((Get-Item $apkPath).Length / 1MB, 2)
    Write-Host "    APK ready: $apkRelPath ($sizeMb MB)" -ForegroundColor Green

    # Step 2: Optional Wireless Debugging pairing / connect
    if ($Pair) {
        Write-Host "`n==> Pairing wireless device $Pair ..." -ForegroundColor Cyan
        if ($PairCode) {
            & $adb pair $Pair $PairCode
        } else {
            & $adb pair $Pair
        }
        if ($LASTEXITCODE -ne 0) {
            Write-Host "[ERROR] Wireless pairing failed." -ForegroundColor Red
            exit $LASTEXITCODE
        }
    }

    if ($Connect) {
        Write-Host "`n==> Connecting wireless device $Connect ..." -ForegroundColor Cyan
        & $adb connect $Connect
        if ($LASTEXITCODE -ne 0) {
            Write-Host "[ERROR] Wireless connect failed." -ForegroundColor Red
            exit $LASTEXITCODE
        }
        if (-not $Device) { $Device = $Connect }
    }

    # Resolve target ADB device
    $rawDevices = & $adb devices
    $online = @()
    foreach ($line in $rawDevices) {
        if ($line -match "^(\S+)\s+device$") {
            $online += $Matches[1]
        }
    }

    $target = $Device
    if (-not $target) {
        if ($online.Count -eq 0) {
            Write-Host "`n[WARN] No ADB device connected. APK is built and ready at:" -ForegroundColor Yellow
            Write-Host "       $apkPath"
            Write-Host "`nQuick Wireless Debugging setup (same Wi-Fi):" -ForegroundColor Cyan
            Write-Host "  1. Phone: Settings -> Developer options -> Wireless debugging -> ON"
            Write-Host "  2. First time only: .\scripts\deploy-phone.ps1 -SkipBuild -Pair <IP:PairPort> -PairCode <6Digits> -Connect <IP:Port>"
            Write-Host "  3. Subsequent updates: .\scripts\deploy-phone.ps1 -Connect <IP:Port>"
            exit 2
        } elseif ($online.Count -eq 1) {
            $target = $online[0]
        } else {
            # Prefer a single attached physical device over emulators
            $physical = @($online | Where-Object { $_ -notmatch "^emulator-" })
            if ($physical.Count -eq 1) {
                $target = $physical[0]
                Write-Host "    Multiple devices found; auto-selected physical device: $target" -ForegroundColor Yellow
            } else {
                Write-Host "`n[ERROR] Multiple ADB devices connected. Please pass -Device <serial>:" -ForegroundColor Red
                $online | ForEach-Object { Write-Host "  - $_" }
                exit 3
            }
        }
    }

    # Step 3: Lossless replace-install (-r keeps SQLite DB & custom circular card icons)
    Write-Host "`n==> [2/3] Installing onto [$target] with data preservation (adb install -r)..." -ForegroundColor Cyan
    $installOut = (& $adb -s $target install -r $apkPath 2>&1) | Out-String
    $installExit = $LASTEXITCODE
    Write-Host $installOut.Trim()

    if ($installExit -ne 0) {
        if ($installOut -match "INSTALL_FAILED_UPDATE_INCOMPATIBLE") {
            Write-Host "`n[ACTION REQUIRED] Signature mismatch detected (one-time migration from old debug signing to fixed Release keystore):" -ForegroundColor Yellow
            Write-Host "  1. Open the existing GoodsCollecting app on your phone -> tap top-right Backup -> Export JSON."
            Write-Host "  2. Uninstall the old app on your phone."
            Write-Host "  3. Re-run: .\scripts\deploy-phone.ps1 -SkipBuild -Device $target"
            Write-Host "  4. Open the newly installed app -> Backup -> Import JSON (Replace)."
            Write-Host "  All future updates will overwrite seamlessly with 100% data preserved!" -ForegroundColor Green
        }
        exit $installExit
    }

    Write-Host "`n==> [3/3] Launching GoodsCollecting on [$target]..." -ForegroundColor Cyan
    & $adb -s $target shell am force-stop com.goodscollecting.app
    & $adb -s $target shell am start -W -n com.goodscollecting.app/.MainActivity
    if ($LASTEXITCODE -eq 0) {
        Write-Host "`n[OK] Updated and launched on [$target] with all local data preserved." -ForegroundColor Green
    }
} finally {
    Pop-Location
}

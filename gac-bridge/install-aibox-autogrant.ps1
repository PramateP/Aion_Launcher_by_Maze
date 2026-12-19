param(
    [string]$WirelessIpPort = ""
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$LatestApk = Get-ChildItem -Path $ProjectRoot -Filter "AION-V-Cockpit-Launcher-v*.apk" -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$ApkPath = if ($LatestApk) { $LatestApk.FullName } else { Join-Path $ProjectRoot "AION-V-Cockpit-Launcher-v1.6.0.apk" }
$Pkg = "com.gacaion.vlauncher"
$MainAct = "$Pkg/.MainActivity"

$AdbCandidates = @(
    "C:\Users\prama\.gemini\antigravity\scratch\.build-tools\android-sdk\platform-tools\adb.exe",
    (Get-Command adb -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -ErrorAction SilentlyContinue)
) | Where-Object { $_ -and (Test-Path $_) }

$Adb = $AdbCandidates | Select-Object -First 1
if (-not $Adb) {
    Write-Host "[ERROR] ไม่พบ adb.exe กรุณาตรวจสอบเครื่องมือ Android SDK" -ForegroundColor Red
    exit 1
}

if (-not (Test-Path $ApkPath)) {
    Write-Host "[ERROR] ไม่พบไฟล์ APK ที่ $ApkPath" -ForegroundColor Red
    exit 1
}

if (-not [string]::IsNullOrWhiteSpace($WirelessIpPort)) {
    Write-Host "กำลังเชื่อมต่อ Wireless ADB ไปที่ $WirelessIpPort ..." -ForegroundColor Cyan
    & $Adb connect $WirelessIpPort
}

$rawDevices = & $Adb devices
$deviceLines = $rawDevices | Select-String -Pattern "^\S+\s+(device|unauthorized|offline)$"

if (-not $deviceLines) {
    Write-Host ""
    Write-Host "=====================================================================" -ForegroundColor Yellow
    Write-Host "  ไม่พบอุปกรณ์ในโหมด ADB (adb devices ว่างเปล่า)" -ForegroundColor Yellow
    Write-Host "=====================================================================" -ForegroundColor Yellow

    $usbBox = Get-PnpDevice -PresentOnly -ErrorAction SilentlyContinue | Where-Object {
        $_.InstanceId -match 'VID_18D1&PID_4EE1'
    }
    if ($usbBox) {
        Write-Host "ตรวจพบกล่อง AI Box เสียบสาย USB อยู่แล้ว ($($usbBox.InstanceId))" -ForegroundColor Cyan
        Write-Host "แต่กล่องยังอยู่ในโหมด USB ปกติ (PID_4EE1) ซึ่งปิด USB Debugging ไว้" -ForegroundColor White
        Write-Host ""
        Write-Host "วิธีเปิดเพื่อให้คอมสั่งติดตั้งและให้สิทธิ์อัตโนมัติได้:" -ForegroundColor Green
        Write-Host "  1. เสียบกล่องเข้าจอรถ/จอ HDMI -> เข้า Settings -> System -> About" -ForegroundColor White
        Write-Host "  2. แตะ Build number 7 ครั้ง -> เข้า Developer options" -ForegroundColor White
        Write-Host "  3. เปิดสวิตช์ 'USB debugging' (หรือ 'Wireless debugging' แล้วดู IP:Port)" -ForegroundColor White
        Write-Host "  4. เสียบกลับเข้าคอมแล้วดับเบิลคลิก Install_To_AIBox_AutoGrant.bat อีกครั้ง" -ForegroundColor White
    } else {
        Write-Host "กรุณาเสียบสาย USB ของกล่อง AI Box (ที่เปิด USB Debugging แล้ว) หรือระบุ -WirelessIpPort <IP:PORT>" -ForegroundColor White
    }
    exit 2
}

$unauthorized = $deviceLines | Where-Object { $_.Line -match "\sunauthorized$" }
if ($unauthorized) {
    Write-Host ""
    Write-Host "[ACTION REQUIRED] พบกล่อง AI Box แล้ว แต่รอการกดยืนยันบนหน้าจอกล่อง:" -ForegroundColor Yellow
    Write-Host "กรุณากด 'Allow USB debugging (อนุญาตการแก้ไขข้อบกพร่อง USB)' บนหน้าจอกล่อง แล้วรันใหม่อีกครั้ง" -ForegroundColor White
    exit 3
}

Write-Host "=== 1/6: กำลังติดตั้ง APK พร้อมให้สิทธิ์ Runtime อัตโนมัติ (-r -g) ===" -ForegroundColor Cyan
& $Adb install -r -g $ApkPath
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] ติดตั้ง APK ไม่สำเร็จ (Exit Code $LASTEXITCODE)" -ForegroundColor Red
    exit $LASTEXITCODE
}

Write-Host "=== 2/6: ย้ำสิทธิ์ Location & Notifications (pm grant) ===" -ForegroundColor Cyan
& $Adb shell pm grant $Pkg android.permission.ACCESS_FINE_LOCATION 2>$null
& $Adb shell pm grant $Pkg android.permission.ACCESS_COARSE_LOCATION 2>$null
& $Adb shell pm grant $Pkg android.permission.POST_NOTIFICATIONS 2>$null
& $Adb shell pm grant $Pkg android.permission.READ_PHONE_STATE 2>$null

Write-Host "=== 3/6: อนุญาตสิทธิ์แสดงผลทับแอปอื่น / Split-Screen (SYSTEM_ALERT_WINDOW) ===" -ForegroundColor Cyan
& $Adb shell appops set $Pkg SYSTEM_ALERT_WINDOW allow
& $Adb shell settings put global force_resizable_activities 1 2>$null
$existingA11y = (& $Adb shell settings get secure enabled_accessibility_services 2>$null) -join ""
$splitSvc = "$Pkg/$Pkg.SplitScreenAccessibilityService"
if ($existingA11y -and $existingA11y -ne "null" -and $existingA11y -notmatch [regex]::Escape($splitSvc)) {
    & $Adb shell settings put secure enabled_accessibility_services "$existingA11y`:$splitSvc" 2>$null
} elseif (-not $existingA11y -or $existingA11y -eq "null") {
    & $Adb shell settings put secure enabled_accessibility_services $splitSvc 2>$null
}
& $Adb shell settings put secure accessibility_enabled 1 2>$null

Write-Host "=== 4/6: ยกเว้นการประหยัดแบตเตอรี่เบื้องหลัง ===" -ForegroundColor Cyan
& $Adb shell dumpsys deviceidle whitelist "+$Pkg"
& $Adb shell appops set $Pkg RUN_IN_BACKGROUND allow
& $Adb shell appops set $Pkg RUN_ANY_IN_BACKGROUND allow

Write-Host "=== 5/6: ตั้งค่าเป็นหน้าโฮมหลักของกล่อง AI Box (ROLE_HOME) ===" -ForegroundColor Cyan
& $Adb shell cmd role add-role-holder --user 0 android.app.role.HOME $Pkg 2>$null
& $Adb shell cmd package set-home-activity $MainAct 2>$null

Write-Host "=== 6/6: เปิดแอป AION V Cockpit Launcher บนกล่อง AI Box ===" -ForegroundColor Cyan
& $Adb shell am start -n $MainAct

Write-Host ""
Write-Host "[SUCCESS] ติดตั้งและเปิดสิทธิ์ทั้งหมดให้ AION V Cockpit Launcher เรียบร้อยแล้ว!" -ForegroundColor Green
exit 0

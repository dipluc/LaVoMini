# run.ps1 — build, cài và mở app lên máy ảo bằng một lệnh.
# Cách dùng:  .\run.ps1            (mở Trang chủ)
#             .\run.ps1 AUTH01     (mở thẳng một màn bất kỳ theo mã)
param([string]$Screen = "")

$ErrorActionPreference = "Stop"
$sdk  = "$env:LOCALAPPDATA\Android\Sdk"
$adb  = "$sdk\platform-tools\adb.exe"
$emu  = "$sdk\emulator\emulator.exe"
$pkg  = "com.example.myapplication"
$proj = "D:\Áo Sạch"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# 1) Bật máy ảo nếu chưa có thiết bị nào
$devices = & $adb devices | Select-String "device$"
if (-not $devices) {
    Write-Host "Đang bật máy ảo paynote_test..." -ForegroundColor Cyan
    Start-Process $emu -ArgumentList '-avd','paynote_test','-no-boot-anim'
    & $adb wait-for-device
    # chờ Android boot xong
    while ((& $adb shell getprop sys.boot_completed).Trim() -ne "1") { Start-Sleep 2 }
}

# 2) Build (incremental, nhanh)
Write-Host "Đang build..." -ForegroundColor Cyan
& "$proj\gradlew.bat" assembleDebug --console=plain
if ($LASTEXITCODE -ne 0) { Write-Host "BUILD LỖI" -ForegroundColor Red; exit 1 }

# 3) Stage APK sang đường dẫn ASCII (vì "D:\Áo Sạch" có dấu, adb install không nhận)
New-Item -ItemType Directory -Force "D:\build_tmp" | Out-Null
Copy-Item "$proj\app\build\outputs\apk\debug\app-debug.apk" "D:\build_tmp\app.apk" -Force

# 4) Cài đè
& $adb install -r "D:\build_tmp\app.apk"

# 5) Mở app (hoặc một màn cụ thể nếu truyền mã màn)
if ($Screen) {
    # map mã màn -> package con
    $feat = switch -Regex ($Screen) {
        "^AUTH" { "auth" }      "^KH" { "customer" }  "^SP" { "shipper" }
        "^SHOP" { "shop" }      "^NV" { "staff" }     "^AD" { "admin" }
        "^ECO" { "ecosystem" }  default { "home" }
    }
    $cls = ($Screen.Substring(0,1).ToUpper() + $Screen.Substring(1).ToLower()) + "Activity"
    & $adb shell am start -n "$pkg/.feature.$feat.$cls" --ez debug_bypass_role true
} else {
    & $adb shell am start -n "$pkg/.feature.home.HomeActivity"
}
Write-Host "Xong." -ForegroundColor Green

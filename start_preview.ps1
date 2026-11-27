# start_preview.ps1 — Bật máy chủ phát màn hình máy ảo sang iPhone
$ErrorActionPreference = "Stop"

# 1. Kiểm tra ADB và máy ảo
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$adb = "$sdk\platform-tools\adb.exe"
$emu = "$sdk\emulator\emulator.exe"

$devices = & $adb devices | Select-String "device$"
if (-not $devices) {
    Write-Host "Đang khởi động máy ảo paynote_test..." -ForegroundColor Cyan
    Start-Process $emu -ArgumentList '-avd','paynote_test','-no-boot-anim'
    & $adb wait-for-device
    while ((& $adb shell getprop sys.boot_completed).Trim() -ne "1") { Start-Sleep 2 }
}

# 2. Lấy địa chỉ IP mạng WiFi của máy tính
$ip = (Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -like "192.168.0.*" } | Select-Object -First 1).IPAddress
if (-not $ip) {
    $ip = (Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -like "192.168.*" } | Select-Object -First 1).IPAddress
}

Write-Host "==========================================================" -ForegroundColor Green
Write-Host "   MÁY CHỦ PREVIEW CHO IPHONE ĐANG CHẠY TRÊN PORT 8000" -ForegroundColor Yellow
Write-Host "==========================================================" -ForegroundColor Green
Write-Host ">> Trên iPhone của bạn (kết nối cùng mạng WiFi), mở Safari:" -ForegroundColor White
Write-Host "   http://$($ip):8000" -ForegroundColor Cyan
Write-Host ">> Sau đó bấm nút Chia sẻ -> chọn 'Thêm vào MH chính'" -ForegroundColor Yellow
Write-Host "==========================================================" -ForegroundColor Green

# 3. Chạy Web Scrcpy
Set-Location "D:\WsScrcpyWeb\current"
node "dist\index.js"

$Host.UI.RawUI.WindowTitle = 'Lavo Mini - OTP live'
$adbPath = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
Write-Host 'OTP LIVE - emulator-5554' -ForegroundColor Cyan
Write-Host 'Recent OTP events, then live updates. Press Ctrl+C to stop.'
& $adbPath -s emulator-5554 logcat -d -v time | Select-String -Pattern '/Lavo MiniOTP\s*\(' | Select-Object -Last 10 | ForEach-Object { Write-Host $_.Line }
Write-Host '--- Waiting for new OTP events ---' -ForegroundColor Cyan
& $adbPath -s emulator-5554 logcat -v time -T 1 | ForEach-Object {
    if ($_ -match '/Lavo MiniOTP\s*\(') { Write-Host $_ }
}

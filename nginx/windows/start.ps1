# 启动 nginx（Windows 原生）
# 用法： .\start.ps1        （先检查配置再启动）
$ErrorActionPreference = 'Stop'
$nginx = 'D:\DevTools\nginx\nginx.exe'
if (-not (Test-Path $nginx)) { throw "未找到 $nginx" }

Push-Location 'D:\DevTools\nginx'
try {
    & $nginx -t
    if ($LASTEXITCODE -ne 0) { throw '配置有误，已中止启动' }

    $running = Get-Process -Name nginx -ErrorAction SilentlyContinue
    if ($running) {
        "nginx 已在运行（PID: $($running.Id -join ',')），执行重载"
        & $nginx -s reload
    } else {
        Start-Process -FilePath $nginx -WorkingDirectory 'D:\DevTools\nginx' -WindowStyle Hidden
        Start-Sleep -Milliseconds 800
        "nginx 已启动"
    }
    Start-Sleep -Milliseconds 300
    Get-Process -Name nginx -ErrorAction SilentlyContinue |
        Select-Object Id, ProcessName, StartTime | Format-Table -AutoSize
    "`n访问：http://127.0.0.1/login.html"
} finally {
    Pop-Location
}

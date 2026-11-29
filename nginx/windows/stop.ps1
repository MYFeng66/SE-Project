# 停止 nginx（Windows 原生）
# 用法： .\stop.ps1
$ErrorActionPreference = 'Continue'
$nginx = 'D:\DevTools\nginx\nginx.exe'
if (-not (Test-Path $nginx)) { throw "未找到 $nginx" }

Push-Location 'D:\DevTools\nginx'
try {
    $running = Get-Process -Name nginx -ErrorAction SilentlyContinue
    if (-not $running) { 'nginx 未在运行'; return }

    & $nginx -s quit          # 优雅退出：处理完当前请求再关
    Start-Sleep -Seconds 2

    Get-Process -Name nginx -ErrorAction SilentlyContinue | ForEach-Object {
        "强制结束残留进程 PID $($_.Id)"
        Stop-Process -Id $_.Id -Force
    }
    'nginx 已停止'
} finally {
    Pop-Location
}

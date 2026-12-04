# 释放后端端口（只杀 ResalePlatform 相关进程，不动 IDEA）
# 用法： .\free-port.ps1          # 默认清理 9178 / 8080 / 8099
#        .\free-port.ps1 -Port 9178
param(
    [int[]]$Port = @(9178, 8080, 8099)
)

$ErrorActionPreference = 'Continue'

Write-Output '=== 清理前 ==='
foreach ($p in $Port) {
    $c = Get-NetTCPConnection -LocalPort $p -State Listen -ErrorAction SilentlyContinue
    if ($c) {
        foreach ($x in $c) {
            $pr = Get-Process -Id $x.OwningProcess -ErrorAction SilentlyContinue
            "  $p 被占: PID $($x.OwningProcess) $($pr.ProcessName)"
        }
    } else { "  $p 空闲" }
}

# 1) 按端口杀（仅当占用者是 java，且命令行包含 ResalePlatform / spring-boot）
foreach ($p in $Port) {
    $conns = Get-NetTCPConnection -LocalPort $p -State Listen -ErrorAction SilentlyContinue
    foreach ($x in $conns) {
        $proc = Get-CimInstance Win32_Process -Filter "ProcessId=$($x.OwningProcess)" -ErrorAction SilentlyContinue
        if (-not $proc) { continue }
        if ($proc.Name -eq 'java.exe' -and
            ($proc.CommandLine -match 'ResalePlatformApplication' -or $proc.CommandLine -match 'spring-boot:run')) {
            Stop-Process -Id $x.OwningProcess -Force -ErrorAction SilentlyContinue
            "  已按端口停止 PID $($x.OwningProcess) ($p)"
        } else {
            "  跳过 $p 的 PID $($x.OwningProcess)（不是本项目进程：$($proc.Name)）"
        }
    }
}

# 2) 兜底：清理残留的 mvn spring-boot:run / 应用主类进程
Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object {
    $_.CommandLine -match 'spring-boot:run' -or $_.CommandLine -match 'ResalePlatformApplication'
} | ForEach-Object {
    Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
    "  已停止残留 PID $($_.ProcessId)"
}

Start-Sleep -Seconds 2

Write-Output '=== 清理后 ==='
foreach ($p in $Port) {
    $c = Get-NetTCPConnection -LocalPort $p -State Listen -ErrorAction SilentlyContinue
    if ($c) { foreach ($x in $c) { "  $p 仍被占: PID $($x.OwningProcess)" } } else { "  $p 空闲" }
}

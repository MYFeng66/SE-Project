# 截图脚本：把 prototype 下的页面截成 PNG（2x 高清，自动裁掉两侧空白）
# 用法：
#   powershell -File .\截图.ps1 -Page login.html -Name 界面1_登录注册
#   powershell -File .\截图.ps1 -Page admin.html -Name 界面9_后台工作台 -Width 1440 -Height 900
#   加 -Clean 会访问 #clean（隐藏页面上的演示辅助块）
param(
  [Parameter(Mandatory=$true)][string]$Page,
  [Parameter(Mandatory=$true)][string]$Name,
  [int]$Width = 390,
  [int]$Height = 844,
  [switch]$Clean,
  [string]$Hash = ""
)

$ErrorActionPreference = 'Continue'
Add-Type -AssemblyName System.Drawing

if ($Width -le 0)  { $Width = 390 }
if ($Height -le 0) { $Height = 844 }

$edge = "C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
if (-not (Test-Path $edge)) { $edge = "C:\Program Files\Microsoft\Edge\Application\msedge.exe" }
if (-not (Test-Path $edge)) { throw "未找到 Edge" }

$root  = Split-Path -Parent $MyInvocation.MyCommand.Path
$proto = Join-Path $root "prototype"
$shot  = Join-Path $root "screenshots"
New-Item -ItemType Directory -Force -Path $shot | Out-Null

$url = "file:///" + ($proto -replace '\\','/') + "/" + $Page
$frag = @()
if ($Clean) { $frag += "clean" }
if ($Hash)  { $frag += $Hash }
if ($frag.Count -gt 0) { $url = $url + "#" + ($frag -join ",") }
$url = [System.Uri]::EscapeUriString($url)

$scale = 2
$winW  = $Width + 160
$winH  = $Height
$raw   = Join-Path $env:TEMP ("shot_" + [guid]::NewGuid().ToString('N') + ".png")

$argList = @(
  "--headless=new",
  "--disable-gpu",
  "--hide-scrollbars",
  "--window-size=$winW,$winH",
  "--force-device-scale-factor=$scale",
  "--virtual-time-budget=2500",
  "--screenshot=$raw",
  $url
)
Start-Process -FilePath $edge -ArgumentList $argList -Wait -NoNewWindow | Out-Null
Start-Sleep -Milliseconds 500

if (-not (Test-Path $raw)) { throw "截图失败：$Page" }

$src   = [System.Drawing.Image]::FromFile($raw)
$cropW = [int]($Width * $scale)
$cropH = [Math]::Min($src.Height, [int]($Height * $scale))
$cropX = [int](($src.Width - $cropW) / 2)
if ($cropX -lt 0) { $cropX = 0 }

$dst = New-Object System.Drawing.Bitmap($cropW, $cropH)
$g   = [System.Drawing.Graphics]::FromImage($dst)
$g.DrawImage($src,
  (New-Object System.Drawing.Rectangle(0, 0, $cropW, $cropH)),
  (New-Object System.Drawing.Rectangle($cropX, 0, $cropW, $cropH)),
  [System.Drawing.GraphicsUnit]::Pixel)
$g.Dispose()

$out = Join-Path $shot ($Name + ".png")
$dst.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)
$dst.Dispose(); $src.Dispose()
Remove-Item $raw -Force

Write-Output ("OK  $out  ({0}x{1})" -f $cropW, $cropH)


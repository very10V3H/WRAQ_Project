# 把 mschxudp 词库写入微软拼音「用户定义的短语」，不经过设置界面。
#
# 原理：微软拼音的用户短语库就是 %APPDATA%\Microsoft\InputMethod\Chs\ChsPinyinEUDPv1.lex，
# 内容为 mschxudp 格式（与设置界面「导出」的 .dat 同构，已实测）。
# 写入前结束 ChsIME.exe（它 mmap 了该文件），写入后输入法会在下次输入时自动重载。
#
# 用法（在仓库根目录）：
#   pwsh tools/ime/import_ms_pinyin.ps1
#   pwsh tools/ime/import_ms_pinyin.ps1 -Dat build/ime/vmd_win10mspy.dat -NoBackup
#   pwsh tools/ime/import_ms_pinyin.ps1 -KeepIme      # 不结束输入法（可能因占用失败）
param(
    [string]$Dat = 'build/ime/vmd_win10mspy.dat',
    [switch]$NoBackup,
    [switch]$KeepIme
)
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)   # tools/ime -> 仓库根
$datPath = if ([System.IO.Path]::IsPathRooted($Dat)) { $Dat } else { Join-Path $root $Dat }
$lexDir = Join-Path $env:APPDATA 'Microsoft\InputMethod\Chs'
$lexPath = Join-Path $lexDir 'ChsPinyinEUDPv1.lex'

if (-not (Test-Path $datPath)) { throw "找不到导入文件：$datPath（先运行 gen_win10mspy.py）" }

$data = [System.IO.File]::ReadAllBytes($datPath)
if ($data.Length -lt 0x40 -or [System.Text.Encoding]::ASCII.GetString($data, 0, 8) -ne 'mschxudp') {
    throw "不是有效的 mschxudp 文件：$datPath"
}
$count = [BitConverter]::ToUInt32($data, 0x1C)
if ($count -eq 0) { throw "词条数为 0：$datPath" }

if ((Test-Path $lexPath) -and -not $NoBackup) {
    $stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
    $backup = "$lexPath.bak-$stamp"
    Copy-Item -LiteralPath $lexPath -Destination $backup -Force
    Write-Output ("已备份旧词库: " + $backup)
}

if (-not $KeepIme) {
    Get-Process ChsIME -ErrorAction SilentlyContinue | Stop-Process -Force
    Start-Sleep -Milliseconds 800
}

$tmp = "$lexPath.tmp"
[System.IO.File]::WriteAllBytes($tmp, $data)
Move-Item -LiteralPath $tmp -Destination $lexPath -Force

# 回读校验
$check = [System.IO.File]::ReadAllBytes($lexPath)
$checkCount = [BitConverter]::ToUInt32($check, 0x1C)
if ($checkCount -ne $count) { throw "写入后校验失败：期望 $count 条，实际 $checkCount 条" }

Write-Output ("已写入: " + $lexPath)
Write-Output ("词条数: " + $checkCount + "（" + $check.Length + " 字节）")
Write-Output "提示：切一下输入法（Win+Space）或让当前程序重新获得焦点，输入法会自动重载词库。"

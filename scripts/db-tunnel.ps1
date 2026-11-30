# 建立本地 13306 -> 云端 MySQL 3306 的 SSH 隧道（保持窗口开启）
param(
    [string]$HostAlias = $(if ($env:DEPLOY_HOST) { $env:DEPLOY_HOST } else { "your-server-ssh-alias" })
)
$ErrorActionPreference = "Stop"

$existing = Test-NetConnection 127.0.0.1 -Port 13306 -WarningAction SilentlyContinue
if ($existing.TcpTestSucceeded) {
    Write-Host "[db-tunnel] 127.0.0.1:13306 已在监听，无需重复建立。"
    exit 0
}

Write-Host "[db-tunnel] 正在建立隧道 127.0.0.1:13306 -> ${HostAlias}:127.0.0.1:3306 ..."
Write-Host "[db-tunnel] 使用期间请保持此窗口开启，Ctrl+C 结束。"
ssh -N -L 13306:127.0.0.1:3306 $HostAlias

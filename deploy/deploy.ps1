# 一键部署：打包 -> 上传 -> 重启 systemd -> 重载 Nginx -> 线上冒烟
# 前置：设置环境变量 $env:DEPLOY_HOST（或修改为你的 SSH 别名）；服务器已安装 openjdk-21-jre-headless 与 nginx
$ErrorActionPreference = "Continue"
$Server = if ($env:DEPLOY_HOST) { $env:DEPLOY_HOST } else { "your-server-ssh-alias" }
$Root = Split-Path $PSScriptRoot -Parent

function Assert-Exit([string]$Step) {
    if ($LASTEXITCODE -ne 0) {
        throw "$Step 失败（exit=$LASTEXITCODE）"
    }
    Write-Host "  ok: $Step"
}

Write-Host "== 1/5 打包后端 ==" -ForegroundColor Cyan
Push-Location (Join-Path $Root "backend")
mvn -B -q -DskipTests package
Assert-Exit "mvn package"
Pop-Location

Write-Host "== 2/5 构建前端 ==" -ForegroundColor Cyan
Push-Location (Join-Path $Root "frontend")
npm run build
Assert-Exit "npm run build"
Pop-Location

Write-Host "== 3/5 上传后端 jar ==" -ForegroundColor Cyan
ssh $Server "mkdir -p /home/ubuntu/booktalk/logs; sudo mkdir -p /var/www/booktalk/uploads /var/www/booktalk/dist; sudo chown -R ubuntu:www-data /var/www/booktalk/uploads; sudo chmod -R 775 /var/www/booktalk/uploads"
Assert-Exit "创建服务器目录"
scp (Join-Path $Root "backend\target\booktalk.jar") "${Server}:/home/ubuntu/booktalk/app.jar"
Assert-Exit "上传 jar"

Write-Host "== 4/5 上传前端 dist 与配置 ==" -ForegroundColor Cyan
ssh $Server "rm -rf /tmp/dist && mkdir -p /tmp/dist"
Assert-Exit "清理临时目录"
scp -r (Join-Path $Root "frontend\dist") "${Server}:/tmp/dist"
Assert-Exit "上传 dist"
scp (Join-Path $Root "deploy\booktalk.service") "${Server}:/tmp/booktalk.service"
Assert-Exit "上传 service"
scp (Join-Path $Root "deploy\nginx.conf") "${Server}:/tmp/booktalk-nginx.conf"
Assert-Exit "上传 nginx 配置"

# 远端：dist 需落到 /tmp/dist（scp -r 可能多套一层）
ssh $Server "if [ -d /tmp/dist/dist ]; then cp -a /tmp/dist/dist/. /tmp/dist/ && rm -rf /tmp/dist/dist; fi"
Assert-Exit "校正 dist 层级"

ssh $Server @"
set -e
sudo mkdir -p /var/www/booktalk/dist
sudo rsync -a --delete /tmp/dist/ /var/www/booktalk/dist/
sudo chown -R www-data:www-data /var/www/booktalk/dist
sudo find /var/www/booktalk/dist -type d -exec chmod 755 {} \;
sudo find /var/www/booktalk/dist -type f -exec chmod 644 {} \;
sudo mv /tmp/booktalk.service /etc/systemd/system/booktalk.service
sudo systemctl daemon-reload
sudo systemctl enable booktalk >/dev/null 2>&1 || true
sudo systemctl restart booktalk
sudo mv /tmp/booktalk-nginx.conf /etc/nginx/sites-available/booktalk
sudo ln -sf /etc/nginx/sites-available/booktalk /etc/nginx/sites-enabled/booktalk
sudo rm -f /etc/nginx/sites-enabled/default
sudo nginx -t
sudo systemctl reload nginx
"@
Assert-Exit "远端发布（systemd + nginx）"

Write-Host "== 5/5 线上验证 ==" -ForegroundColor Cyan
$ok = $false
for ($i = 0; $i -lt 12; $i++) {
    Start-Sleep -Seconds 3
    $code = (ssh $Server "curl -s -o /dev/null -w '%{http_code}' 'http://127.0.0.1:8080/api/books/hot?limit=1'")
    Write-Host "  等待后端就绪：$code"
    if ($code -eq "200") { $ok = $true; break }
}
if (-not $ok) { throw "后端未在预期时间内就绪，请查看 sudo journalctl -u booktalk" }

ssh $Server "curl -s -o /dev/null -w 'backend /api/books/hot -> %{http_code}\n' 'http://127.0.0.1:8080/api/books/hot?limit=1'; curl -s -o /dev/null -w 'nginx / -> %{http_code}\n' 'http://127.0.0.1/'; echo -n 'summary: '; curl -s 'http://127.0.0.1/api/stats/summary'; echo"

Write-Host "部署完成，请访问你的服务器地址（例如 http://<server-ip>/）" -ForegroundColor Green

# 接口冒烟测试：覆盖登录鉴权、书籍、标记、书评、书单、推荐、论坛、举报与后台
# 用法：powershell -ExecutionPolicy Bypass -File scripts\smoke.ps1
param(
    [string]$Base = "http://127.0.0.1:8080"
)

$ErrorActionPreference = "Stop"
$utf8 = New-Object System.Text.UTF8Encoding($false)
$tmp = Join-Path $env:TEMP ("booktalk-smoke-" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Force -Path $tmp | Out-Null
$script:seq = 0
$script:pass = 0
$script:fail = 0

function Invoke-Api {
    param([string]$Method, [string]$Path, [string]$Token, $Body)
    $script:seq++
    $out = Join-Path $tmp ("resp-$script:seq.json")
    $args = @("-s", "-X", $Method, "$Base$Path", "-o", $out, "-w", "%{http_code}")
    if ($Token) { $args += @("-H", "Authorization: $Token") }
    if ($null -ne $Body) {
        $bodyFile = Join-Path $tmp ("body-$script:seq.json")
        $json = if ($Body -is [string]) { $Body } else { $Body | ConvertTo-Json -Compress -Depth 6 }
        [System.IO.File]::WriteAllText($bodyFile, $json, $utf8)
        $args += @("-H", "Content-Type: application/json; charset=utf-8", "--data-binary", "@$bodyFile")
    }
    $http = & curl.exe @args
    $text = if (Test-Path $out) { Get-Content -Raw -Encoding UTF8 $out } else { "" }
    $obj = $null
    try { $obj = $text | ConvertFrom-Json } catch { }
    return [pscustomobject]@{
        Http    = $http
        Code    = if ($obj) { $obj.code } else { $null }
        Message = if ($obj) { $obj.message } else { "" }
        Data    = if ($obj) { $obj.data } else { $null }
    }
}

function Expect {
    param([string]$Name, $Res, [int]$Code = 200)
    if ($Res.Code -eq $Code) {
        $script:pass++
        Write-Host ("PASS  {0}" -f $Name) -ForegroundColor Green
    } else {
        $script:fail++
        Write-Host ("FAIL  {0}  (code={1}, message={2})" -f $Name, $Res.Code, $Res.Message) -ForegroundColor Red
    }
}

$stamp = Get-Date -Format "HHmmss"
$newUser = "smoke_$stamp"

Write-Host "== 账户 ==" -ForegroundColor Cyan
Expect "注册新书友" (Invoke-Api POST "/api/auth/register" $null @{ username = $newUser; password = "123456"; nickname = "冒烟测试"; email = "$newUser@test.local" })
$login = Invoke-Api POST "/api/auth/login" $null @{ username = $newUser; password = "123456" }
Expect "新用户登录" $login
$userToken = $login.Data
Expect "查询个人信息" (Invoke-Api GET "/api/auth/me" $userToken)
Expect "修改资料" (Invoke-Api PUT "/api/user/profile" $userToken @{ nickname = "冒烟测试二号"; bio = "临时账号" })
Expect "错误密码被拒" (Invoke-Api POST "/api/auth/login" $null @{ username = $newUser; password = "badpass" }) 400
Expect "未登录访问标记接口" (Invoke-Api PUT "/api/marks/1?status=1" $null $null) 401

Write-Host "== 书籍与标记 ==" -ForegroundColor Cyan
Expect "书籍列表" (Invoke-Api GET "/api/books?current=1&size=5" $null $null)
Expect "关键词检索" (Invoke-Api GET ("/api/books?keyword=" + [uri]::EscapeDataString("三体")) $null $null)
Expect "热门榜单" (Invoke-Api GET "/api/books/hot?limit=3" $null $null)
Expect "书籍详情" (Invoke-Api GET "/api/books/1" $null $null)
Expect "分类列表" (Invoke-Api GET "/api/categories" $null $null)
Expect "设置想读标记" (Invoke-Api PUT "/api/marks/2?status=1" $userToken)
Expect "我的标记" (Invoke-Api GET "/api/marks/me" $userToken)
Expect "取消标记" (Invoke-Api DELETE "/api/marks/2" $userToken)

Write-Host "== 书评 ==" -ForegroundColor Cyan
$review = Invoke-Api POST "/api/reviews" $userToken @{ bookId = 10; score = 5; content = "冒烟测试书评：长安十二时辰节奏紧凑，考据扎实。" }
Expect "发表书评" $review
$reviewId = $review.Data.reviewId
Expect "书评列表" (Invoke-Api GET "/api/reviews?bookId=10" $null $null)
Expect "点赞书评" (Invoke-Api POST "/api/reviews/$reviewId/like" $userToken)
Expect "回复书评" (Invoke-Api POST "/api/reviews/$reviewId/replies" $userToken @{ content = "冒烟测试回复" })
Expect "删除自己的书评" (Invoke-Api DELETE "/api/reviews/$reviewId" $userToken)

Write-Host "== 书单 ==" -ForegroundColor Cyan
$list = Invoke-Api POST "/api/booklists" $userToken @{ title = "冒烟测试书单"; description = "临时书单"; isPublic = 1 }
Expect "创建书单" $list
$listId = $list.Data
Expect "书单加入书籍" (Invoke-Api POST "/api/booklists/$listId/items" $userToken @{ bookId = 10; note = "测试" })
Expect "书单详情" (Invoke-Api GET "/api/booklists/$listId" $userToken)
Expect "订阅书单" (Invoke-Api POST "/api/booklists/$listId/subscribe" $userToken)
Expect "移除书籍" (Invoke-Api DELETE "/api/booklists/$listId/items/10" $userToken)
Expect "删除书单" (Invoke-Api DELETE "/api/booklists/$listId" $userToken)

Write-Host "== 论坛 ==" -ForegroundColor Cyan
Expect "板块列表" (Invoke-Api GET "/api/boards" $null $null)
$post = Invoke-Api POST "/api/posts" $userToken @{ boardId = 1; title = "冒烟测试帖子"; content = "这是一条用于验证发帖链路的测试内容。" }
Expect "发布帖子" $post
$postId = $post.Data
Expect "帖子详情" (Invoke-Api GET "/api/posts/$postId" $userToken)
Expect "帖子点赞" (Invoke-Api POST "/api/posts/$postId/like" $userToken)
$reply = Invoke-Api POST "/api/posts/$postId/replies" $userToken @{ content = "冒烟测试回帖" }
Expect "回复帖子" $reply
Expect "删除回复" (Invoke-Api DELETE ("/api/replies/" + $reply.Data.id) $userToken)
Expect "删除帖子" (Invoke-Api DELETE "/api/posts/$postId" $userToken)

Write-Host "== 推荐 ==" -ForegroundColor Cyan
Expect "去重检测（已存在）" (Invoke-Api GET ("/api/recommends/check?title=" + [uri]::EscapeDataString("三体") + "&author=" + [uri]::EscapeDataString("刘慈欣")) $userToken)
Expect "我的推荐" (Invoke-Api GET "/api/recommends/me" $userToken)

Write-Host "== 举报 ==" -ForegroundColor Cyan
Expect "举报帖子" (Invoke-Api POST "/api/reports" $userToken @{ targetType = "post"; targetId = 2; reason = "冒烟测试举报" })
Expect "越权删除他人书评" (Invoke-Api DELETE "/api/reviews/1" $userToken) 403

Write-Host "== 管理端 ==" -ForegroundColor Cyan
$adminLogin = Invoke-Api POST "/api/auth/login" $null @{ username = "admin"; password = "admin123" }
Expect "管理员登录" $adminLogin
$admin = $adminLogin.Data
Expect "普通用户访问后台" (Invoke-Api GET "/api/admin/stats" $userToken) 403
Expect "统计报表" (Invoke-Api GET "/api/admin/stats" $admin)
Expect "用户列表" (Invoke-Api GET "/api/admin/users" $admin)
Expect "推荐审核列表" (Invoke-Api GET "/api/admin/recommends?status=0" $admin)
Expect "举报列表" (Invoke-Api GET "/api/admin/reports" $admin)
Expect "后台书籍列表" (Invoke-Api GET "/api/admin/books" $admin)
Expect "新增分类" (Invoke-Api POST "/api/admin/categories" $admin @{ name = "冒烟分类$stamp"; sort = 99 })
Expect "新增板块" (Invoke-Api POST "/api/admin/boards" $admin @{ name = "冒烟板块$stamp"; description = "temp"; sort = 99 })
Expect "新增公告" (Invoke-Api POST "/api/admin/notices" $admin @{ title = "冒烟公告$stamp"; content = "temp"; type = 1; sort = 99 })

Write-Host ""
Write-Host ("结果：PASS={0}  FAIL={1}" -f $script:pass, $script:fail) -ForegroundColor Yellow
if ($script:fail -gt 0) { exit 1 }

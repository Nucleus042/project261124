# 书语 · 小说分享交流平台

> 网络应用程序开发课程设计。一个「只聊书、不收录正文」的书籍分享社区：书籍元数据、书评打分、书单分享、书籍推荐审核、论坛社区与后台管理。

- 前端：Vue 3 + TypeScript + Vite 5 + Element Plus + Pinia + Vue Router + Axios
- 后端：Spring Boot 3.3.5（JDK 17+）+ MyBatis-Plus 3.5.7 + Sa-Token 1.39.0 + MySQL 8.0
- 部署：Nginx 托管前端 `dist/`，`/api/**` 反代 Spring Boot 8080，`/images/**` 指向封面上传目录

设计文档见 `docs/`：需求分析与功能设计、数据库设计、后端设计、前端设计、技术方案设计、项目实施计划、项目运行环境信息、项目调研分析。

---

## 1. 目录结构

```
.
├── backend/                     Spring Boot 后端（Maven 单模块）
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/example/booktalk/
│       │   ├── common/              统一响应 Result、分页 PageResult/PageQuery、BizException、ContentGuard、RateLimiter
│       │   ├── config/              MyBatis-Plus、Sa-Token、CORS、Jackson
│       │   ├── exception/           全局异常处理
│       │   ├── security/            Sa-Token 角色数据源、越权校验工具
│       │   └── modules/             user / book / mark / review / booklist /
│       │                            recommend / forum / report / notice / admin / upload
│       └── test/                    单元测试（JUnit 5 + Mockito）
├── frontend/                    Vue 3 前端（Vite）
│   └── src/
│       ├── api/                 Axios 实例与各模块接口
│       ├── layouts/             前台布局、后台布局
│       ├── router/              路由表与权限守卫
│       ├── stores/              Pinia 用户状态
│       ├── views/               前台页面 + admin/ 后台页面
│       ├── components/          书封、书卡、书评卡、举报弹窗
│       └── styles/              全局主题
├── db/
│   ├── schema.sql               建库建表（21 张表）
│   ├── migration_p2.sql         P2 功能增量迁移脚本（已有库无损升级）
│   └── seed.sql                 演示数据（账号、16 本书、多级分类、书评、书单、帖子等）
├── deploy/
│   ├── booktalk.service         systemd 服务单元
│   ├── nginx.conf               Nginx 站点配置
│   └── deploy.ps1               一键打包 + 上传 + 重启（PowerShell）
├── scripts/
│   ├── db-tunnel.ps1            本地开发用 SSH 隧道（13306 → 云端 3306）
│   └── smoke.ps1                接口冒烟测试
└── docs/                        课程设计文档
```

---

## 2. 本地启动

### 2.1 准备数据库

开发期可使用本地 MySQL 或经 SSH 隧道连接云端 MySQL，库名 `novel_community`。

```powershell
# 1) 若通过 SSH 隧道连接远端库：设置 $env:DEPLOY_HOST 后建立本地 13306 隧道
.\scripts\db-tunnel.ps1

# 2) 初始化结构与演示数据（首次或需要重置时执行）
mysql --host=127.0.0.1 --port=13306 --user=novel --password=你的密码 --default-character-set=utf8mb4 < db\schema.sql
mysql --host=127.0.0.1 --port=13306 --user=novel --password=你的密码 --default-character-set=utf8mb4 < db\seed.sql
```

### 2.2 配置数据库凭据与启动后端（8080）

仓库不包含真实数据库密码。请复制模板并填写本地私密配置（已在 `.gitignore` 中忽略）：

```powershell
copy backend\src\main\resources\application-local.yml.example backend\application-local.yml
# 或通过环境变量注入：$env:DB_PASSWORD="你的密码"
```

启动后端：

```powershell
cd backend
mvn -DskipTests package
java -jar target\booktalk.jar
```

### 2.3 启动前端（5173）

```powershell
cd frontend
npm install
npm run dev
```

打开 `http://127.0.0.1:5173`，Vite 会把 `/api`、`/images` 代理到 8080。

### 2.4 演示账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 管理员 | `admin` | `admin123` |
| 书友 | `alice` / `bob` / `carol` | `123456` |

---

## 3. 功能与文档对应

| 模块 | 主要接口 | 需求编号 |
| --- | --- | --- |
| 注册登录 / 个人资料 / 修改密码 | `/api/auth/**`、`/api/user/**` | FR-101~105 |
| 书籍列表、检索、多维筛选、分类树、详情、榜单 | `/api/books/**`、`/api/categories/**` | FR-201~206 |
| 想读 / 在读 / 读过标记 | `/api/marks/**` | FR-301~303 |
| 书评、打分、点赞、楼中楼回复、删评、加精 | `/api/reviews/**` | FR-401~406 |
| 书单创建、收录书籍、订阅、我的订阅 | `/api/booklists/**` | FR-501~505 |
| 书籍推荐、去重、审核入库 | `/api/recommends/**`、`/api/admin/recommends/**` | FR-601~604 |
| 板块、发帖、编辑、回帖、点赞、加精置顶 | `/api/boards`、`/api/posts/**` | FR-701~705 |
| 书友主页、关注与动态 | `/api/users/**`、`/api/feed` | FR-706 |
| 私信与系统站内通知 | `/api/messages/**`、`/api/notifications/**` | FR-707 |
| 积分流水与等级体系 | `/api/points/**` | FR-708 |
| 举报与处理 | `/api/reports`、`/api/admin/reports/**` | FR-704 |
| 用户管理、内容治理、公告轮播、统计报表与操作日志 | `/api/admin/**` | FR-105/801~804 |
| 封面图片上传（含魔数校验） | `/api/upload/image` | NFR-04 |

P0、P1、P2 全部需求均已完成；已有数据库可执行 `db/migration_p2.sql` 无损追加 P2 表结构与二级子分类，或重新导入 `db/schema.sql` 与 `db/seed.sql`。

---

## 4. 关键实现说明

- **鉴权**：Sa-Token 注解鉴权（`@SaCheckLogin` / `@SaCheckRole("admin")`），拦截器实时校验账号状态；禁用账号立即踢下线，改密后清理旧登录会话。
- **内容与链接安全**：`ContentGuard` 校验外链 `source_url` 必须为 `http://` 或 `https://` 防 XSS，内置敏感词过滤；`UploadController` 校验图片魔数与大小；`RateLimiter` 对登录、发帖、书评、举报、上传等关键接口限流。
- **统一响应**：所有接口返回 `Result<T>{code,message,data,timestamp}`，HTTP 统一 200，业务码区分 400/401/403/404/429/500，兜底捕获唯一索引冲突。
- **分页与聚合**：MyBatis-Plus 分页插件统一 `PageResult<T>`；书评/标记变动后通过 SQL 聚合重算 `book.avg_score / review_count / mark_count`，热门榜单使用轻量内存缓存。
- **审核事务**：推荐通过时在同一个 `@Transactional` 内完成「推荐状态更新 + 书籍入库」。
- **物理/逻辑删除分离**：`book_mark`、`review_like`、`post_like`、`book_list_subscribe`、`book_list_item` 等关系表使用物理删除，便于取消或移除后再次操作；核心实体表保留 `deleted` 逻辑删除。
- **管理操作日志**：`operation_log` 记录管理员关键操作，便于追溯。
- **正文合规**：平台只存书籍元数据与 `source_url` 外链，不抓取、不缓存、不传播正文。

---

## 5. 生产部署

服务器信息与数据库密码请通过环境变量或未入库的 `.env` 注入（见 `deploy/booktalk.service`）：

```powershell
$env:DEPLOY_HOST = "<your-ssh-alias>"
.\deploy\deploy.ps1
```

访问 `http://<your-server-ip>/`（建议生产环境在 Nginx 前置或站点中配置 HTTPS）。

---

## 6. 测试与构建验证

```powershell
# 后端单元测试
cd backend
mvn test

# 前端类型检查与生产构建
cd frontend
npm run build
```

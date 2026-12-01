# 旅游景点智能推荐平台

基于 Spring Boot 3 + Vue 3 的旅游景点智能推荐平台，包含用户端、管理端与 AI 智能能力（AI 导游问答、智能行程规划、游记生成、协同过滤推荐、RAG 知识库问答）。

## 功能模块

- **景点 / 美食 / 文化体验**：浏览、筛选、详情、评论、点赞、收藏；详情页包含"故事 + 结构化详细介绍（看点/时间/交通/贴士等）"，管理端支持 AI 一键生成与批量补全
- **AI 能力**（DeepSeek）：AI 导游对话（SSE 流式）、智能行程生成与调整、AI 游记生成、意图搜索
- **推荐**：协同过滤推荐 + 行为数据推荐
- **用户体系**：注册登录（JWT）、会员等级与权益、积分、订阅计划
- **互动**：游记（发布/点赞/评论）、评价系统（含管理端回复）、关注
- **通知中心**：站内通知、通知任务/分组/日志、用户通知设置
- **管理端**（独立账号体系 `admin_users`）：用户/会员/景点/美食/文化/游记/评价/通知管理与数据看板
- **其他**：天气查询、预算与费用记录、行程打包清单、收藏夹、Elasticsearch 向量检索（可选）

## 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Java 21、Spring Boot 3.5（Web / WebFlux SSE / Security / Data Redis / MyBatis-Plus）、JWT（jjwt）、Knife4j 接口文档 |
| 前端 | Vue 3 + Vite + Pinia + Vue Router，npm workspaces monorepo（`apps/web` 用户端、`apps/admin` 管理端、`packages/shared-api` 共享 API 层） |
| 数据 | MySQL 8（`springboot/src/main/resources/db/all.sql`）、Redis 7 |
| 可选 | Elasticsearch 8（向量检索）、DeepSeek API、高德天气 API、Tavily 网络搜索 |
| 部署 | Docker Compose（nginx 单容器同时承载用户端与管理端） |

## 项目结构

```
tourist-attraction/
├── springboot/                  # 后端（8080）
│   ├── src/main/java/com/touristattraction/
│   │   ├── controller/ service/ mapper/ entity/   # 业务模块
│   │   └── system/              # 用户体系、JWT、安全、通知、管理端账号
│   └── src/main/resources/
│       ├── db/all.sql           # 数据库脚本汇总（唯一 SQL 入口）
│       └── mapper/              # MyBatis XML
├── vue/                         # 前端 monorepo（详见下方「前端开发约定」）
│   ├── apps/web/                # 用户端   dev: 5173
│   ├── apps/admin/              # 管理端   dev: 5174/admin/
│   └── packages/shared-api/     # 共享 API 封装
├── nginx/nginx.conf             # 生产 nginx 配置
├── docker-compose.yml           # 一键部署编排
└── .env.example                 # 环境变量模板
```

## 快速开始

### 方式一：Docker 一键部署（推荐）

```bash
cp .env.example .env
# 编辑 .env：必填 MYSQL_ROOT_PASSWORD、DB_PASSWORD、REDIS_PASSWORD、
#            JWT_SECRET 与 JWT_ADMIN_SECRET（均至少32位，不要提交到仓库）
#            以及 ADMIN_BOOTSTRAP_PASSWORD（首次启动的管理员密码）
# 生产环境请设置 CORS_ALLOWED_ORIGINS 为真实前端域名（逗号分隔）
docker compose up -d --build
```

**上线前必做（HTTPS）**：把证书 `fullchain.pem`、`privkey.pem` 放入 `nginx/ssl/`，
在 `.env` 设置 `NGINX_CONF=nginx-https.conf`，然后 `docker compose up -d --force-recreate frontend`。
80 端口会自动 301 跳转到 HTTPS；证书可由云负载均衡终结，此时在 LB 上终止 TLS 并让 nginx 保持 HTTP 配置即可。

| 服务 | 地址 |
| --- | --- |
| 用户端 | http://localhost/ （生产为 https://你的域名/） |
| 管理端 | http://localhost/admin/ |
| 后端 API | 仅 nginx 内网代理；调试可访问 127.0.0.1:8080（不对公网开放） |
| MySQL / Redis / ES | 仅 Docker 内网可达，不再映射宿主机端口；维护用 `docker compose exec mysql ...` |

MySQL 容器首次启动会自动执行 `springboot/src/main/resources/db/` 目录下的 SQL 脚本完成初始化。已有数据库需要补列时，重新执行 `all.sql` 即可（新增列均带幂等判断，不会破坏已有数据）；其中会为 spots/foods/cultures 增加 `detail` 列，用于结构化详细介绍。后端启动时也会自动检测并补齐这三个 `detail` 列（幂等，失败仅告警不阻断启动），但推荐仍用 `bash scripts/migrate.sh` 显式迁移。
空库没有 ADMIN 种子账号，后端首次启动时若 `admin_users` 为空会自动创建引导管理员：
优先使用 `ADMIN_BOOTSTRAP_PASSWORD`，未设置则随机生成并打印在启动日志中，登录后请立即修改。
用户上传图片持久化在命名卷 `backend_uploads`，容器重建不会丢失。

### 方式二：本地开发

```bash
# 1. 初始化数据库
mysql -u root -p --default-character-set=utf8mb4 -e "CREATE DATABASE tourist_attraction DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p --default-character-set=utf8mb4 tourist_attraction < springboot/src/main/resources/db/all.sql

# 2. 本地开发使用 local profile（application-local.yml 已被 git 忽略，需自行填写）
#    必须设置环境变量 JWT_SECRET / JWT_ADMIN_SECRET（各至少 32 位），否则启动失败并提示
cd springboot && mvn spring-boot:run

# 3. 启动前端（两个端一起起）
cd vue && npm install && npm run dev
#    用户端 http://localhost:5173  管理端 http://localhost:5174/admin/
#    需要 Swagger/Knife4j 时设置环境变量 API_DOCS_ENABLED=true（默认关闭）
```

## 前端开发约定

前端是 npm workspaces monorepo：`apps/web`（用户端）、`apps/admin`（管理端）、`packages/shared-api`（共享 API 层）。在 `vue/` 目录下常用命令：`npm install`（安装全部依赖）、`npm run dev` / `npm run dev:web`（用户端 5173）、`npm run dev:admin`（管理端 5174/admin/）、`npm run build`（构建两端）、`npm run type-check`（两端类型检查）。开发时两端都要启动，后端代理统一指向 `http://localhost:8080`。

修改前端时务必注意以下约定，这些是踩过坑的：

- **登录态隔离**：localStorage 键带命名空间 —— 用户端 `web.*`（`web.accessToken` …），管理端 `admin.*`（`admin.accessToken` …），同域名部署时互不覆盖。用户端首次加载会把旧的无前缀键迁移到 `web.*`。
- **shared-api 不感知应用**：`packages/shared-api/src/request.js` 通过 `configureAuth({ getToken, refresh, logout, onSessionExpired })` 由各端在 `main.js` 注入自己的 store / router；API 模块统一用 `import xxx from '@tourist/api/xxx'` 引用，不要反向 import 某一端的 store。
- **管理端路由**：`createWebHistory('/admin/')`，路由 `path` 不再带 `/admin` 前缀（如 `/dashboard`），页面 URL 仍是 `/admin/dashboard`；登录页为 `/admin/login`。跳转时用 `$router.push('/notifications')` 这类**不带 `/admin`** 的路径，写成 `/admin/notifications` 会被 base 拼成 `/admin/admin/...` 并被兜底路由重定向到仪表盘。
- **管理端登录权限**：`stores/adminAuth.js` 直接用 `/api/auth/login` 的返回落地 `admin.accessToken`，`role !== 'ADMIN'` 时提示"非管理员账号"并阻止进入；权限由后端 `SecurityConfig` 的 `ROLE_ADMIN` 与 `/admin/login` 路由守卫保证（已移除旧的 viewMode 切换）。

## 数据库说明

- **唯一入口**：`springboot/src/main/resources/db/all.sql`，由原 db/ 下全部 SQL 脚本合并而成，**幂等、可重复执行**，包含：
  1. 46 张表建表（`CREATE TABLE IF NOT EXISTS`）
  2. 全部初始数据（`INSERT IGNORE` / `ON DUPLICATE KEY UPDATE`）
  3. 历史补列（通过 `information_schema` 判存 + `PREPARE` 幂等加列）
  4. 全部索引（含覆盖索引、函数索引、冗余索引清理）
- 运行方式：`mysql -u root -p --default-character-set=utf8mb4 tourist_attraction < all.sql`
- **全新库 / 老库升级都用同一个文件**：`all.sql` 不删库、不重建，老库缺表缺列时直接重跑即可，已存在的表和列会自动跳过。
- 容器内升级用 `bash scripts/migrate.sh`（内部执行 `all.sql`）。
- 存量库清理冗余表：`springboot/src/main/resources/db/cleanup_unused_tables.sql`
  （幂等 `DROP TABLE IF EXISTS`，删除代码中零引用的 `rag_synonyms` /
  `notification_templates` / `settlement_records`；需显式执行，不会随 `all.sql` 自动运行）。

## 运维

上线后的数据库升级、备份恢复、监控告警与错误追踪见 [`docs/运维手册.md`](docs/运维手册.md)。
已有数据库升级用 `bash scripts/migrate.sh`（内部执行幂等的 `all.sql`），本机 MySQL 可直接 `mysql -u root -p tourist_attraction < springboot/src/main/resources/db/all.sql`。

## 环境变量

复制 `.env.example` 为 `.env` 后填写（`.env` 已被 `.gitignore` 忽略）：

| 变量 | 必填 | 说明 |
| --- | --- | --- |
| `MYSQL_ROOT_PASSWORD` / `DB_PASSWORD` | 是 | MySQL root 与业务账号密码 |
| `REDIS_PASSWORD` | 是 | Redis 访问密码 |
| `JWT_SECRET` | 是 | 用户端 JWT 签名密钥（至少 32 位随机串） |
| `JWT_ADMIN_SECRET` | 是 | 管理端 JWT 签名密钥（至少 32 位，与上面不同） |
| `CORS_ALLOWED_ORIGINS` | 否 | 允许的跨域来源，逗号分隔；默认仅 localhost |
| `DEEPSEEK_API_KEY` | 否 | 不填则 AI 功能不可用 |
| `WEATHER_API_KEY` | 否 | 高德天气 API |
| `SEARCH_ENABLED` / `SEARCH_API_KEY` | 否 | Tavily 网络搜索 |
| `VECTOR_ENABLED` | 否 | `true` 时启用 ES 向量检索（`production` profile） |
| `SPRING_PROFILES_ACTIVE` | 否 | 默认 `prod`；非敏感默认配置见 `application-prod.yml`，其余全部走环境变量 |
| `ADMIN_BOOTSTRAP_PASSWORD` | 否 | 空库首次启动时的管理员密码；强烈建议设置强密码 |
| `NGINX_CONF` | 否 | nginx 配置，`nginx.conf`（HTTP 开发）/ `nginx-https.conf`（生产），默认前者 |
| `API_DOCS_ENABLED` | 否 | 默认 `false`；开启后文档仍需管理员 JWT |
| `RATE_LIMIT_ENABLED` | 否 | 默认 `true`；限流阈值可用 `RATE_LIMIT_DEFAULT` / `RATE_LIMIT_AI` 调整 |

> 仓库中不存在任何明文密钥：`application-local.yml` 与 `.env` 均被 `.gitignore` 忽略，请勿提交。

## 前端设计规范

> 本章整合自原 `frontend-design.md`。适用于使用 AI 辅助构建本项目（或任何）网页组件、页面时的审美要求，避免千篇一律的 "AI 风格"，生成令人印象深刻的生产级代码。

### 设计思维流程（写代码前先明确）

1. **目的 (Purpose)**：这个界面解决什么问题？目标用户是谁？使用场景是什么？
2. **调性 (Tone)**：必须从以下方向中选定一个 —— 极简 brutal minimal、极繁 maximalist chaos、复古未来 retro-futuristic、有机自然 organic/natural、奢华精致 luxury/refined、趣味 playful/toy-like、编辑/杂志风 editorial/magazine、粗野主义 brutalist/raw、装饰艺术 art deco/geometric、柔和粉彩 soft/pastel、工业实用 industrial/utilitarian
3. **约束 (Constraints)**：技术栈（Vue / React / HTML+CSS+JS）、性能、无障碍、响应式
4. **差异化 (Differentiation)**：什么让这个设计令人难忘？用户离开后唯一记住的那个元素是什么？

**关键原则**：大胆极繁和精致极简都可行 —— 关键在于**意图明确**，而非强度。

### 美学规范

- **排版（第一优先级）**：禁止 Inter、Roboto、Arial、Space Grotesk、系统默认字体；必须配对一款有特色的**展示字体**（标题）与一款精致的**正文字体**（正文）；字号对比要大胆（标题间 3 倍以上跳跃，字重 100→800 跨越）。
- **色彩与主题**：使用 CSS 变量（`--primary`、`--accent`、`--bg`、`--text`）保持一致；主导色 + 鲜明强调色，而非均匀分布的怯懦调色板；大胆使用饱和度；**禁止紫色渐变配白色背景**。
- **动效**：HTML/CSS 优先纯 CSS 动画；Vue 用 `<Transition>` / `<TransitionGroup>`；React 用 Motion (framer-motion)；聚焦**一个高冲击力时刻**（精心编排的 staggered reveal 胜过散落各处的微交互），善用 `animation-delay` 创造节奏感。
- **空间构图**：非对称布局、元素重叠与层次、对角线视觉流动、打破网格的元素；极致留白 **或** 有控制的密度 —— 拒绝中庸。
- **背景与视觉细节**：创造氛围和深度，拒绝纯色背景 —— 渐变网格、噪点纹理、几何图案、分层透明度、戏剧性阴影、装饰性边框、颗粒叠加层、光效与柔和发光。

### 绝对禁止

- ❌ Inter、Roboto、Arial、Space Grotesk、system-ui 等通用字体
- ❌ 紫色到靛蓝的渐变背景
- ❌ 三列等宽卡片布局（"feature cards" 模式）
- ❌ 统一的 8px/16px 圆角应用于所有元素
- ❌ 白色背景 + 标准阴影的卡片
- ❌ 可预测的 Hero → Features → CTA 三段式布局
- ❌ 缺乏个性的"安全"设计

### 技术栈适配

- **Vue**：`<script setup>` + Composition API，`<Transition>` / `<TransitionGroup>` 做动效，`<style scoped>`；如需 UI 库优先用项目已有的（Element Plus）
- **React**：函数组件 + Hooks，动效用 motion (framer-motion)，CSS Modules 或 styled-components
- **纯 HTML/CSS/JS**：语义化 HTML5，CSS 自定义属性管理主题，纯 CSS 动画，可直接在浏览器打开运行

### 设计品质自查

- 每个设计不会重复相同的审美 —— 不同项目要有不同风格
- 浅色和深色主题交替使用；排版是第一优先级的设计决策
- 间距对比足够大胆；有一个精心编排的加载动画时刻

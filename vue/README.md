# 前端（npm workspaces monorepo）

用户端与管理端已拆分为两个独立应用，共用的 API 层抽成 workspace 包。

```
vue/
├── apps/
│   ├── web/                 # 用户端（@tourist/web）  dev: 5173
│   │   ├── src/             #   views / components / router / stores / utils / assets
│   │   └── public/          #   静态资源（images / foods / cultures）
│   └── admin/               # 管理端（@tourist/admin） dev: 5174，base: /admin/
│       └── src/             #   views(原 views/admin/*) / AdminLayout / router / stores/adminAuth
├── packages/
│   └── shared-api/          # @tourist/api：axios 实例(request.js) + 全部后端 API 封装
├── package.json             # workspaces: apps/*、packages/*
└── Dockerfile               # 一次构建两端，web → 根路径，admin → /admin/
```

## 常用命令（在 vue/ 目录下）

| 命令 | 说明 |
| --- | --- |
| `npm install` | 安装全部 workspace 依赖 |
| `npm run dev` / `npm run dev:web` | 启动用户端（5173） |
| `npm run dev:admin` | 启动管理端（5174/admin/） |
| `npm run build` | 构建两端（apps/web/dist、apps/admin/dist） |
| `npm run type-check` | 两端 vue-tsc 检查 |

开发时两端都要起：管理端页面地址是 `http://localhost:5174/admin/`，
用户端顶栏「管理后台」会跳过去（生产环境两端同源，路径就是 `/admin/`）。
后端代理统一指向 `http://localhost:8080`（见各端 vite.config.js）。

## 关键约定

- **登录态隔离**：localStorage 键带命名空间 —— 用户端 `web.*`（web.accessToken …），
  管理端 `admin.*`（admin.accessToken …），同域名部署时互不覆盖。
  用户端首次加载会把旧的无前缀键迁移到 `web.*`。
- **shared-api 不感知应用**：`packages/shared-api/src/request.js` 通过
  `configureAuth({ getToken, refresh, logout, onSessionExpired })` 由各端在 `main.js`
  注入自己的 store / router；API 模块统一用 `import xxx from '@tourist/api/xxx'` 引用。
- **管理端路由**：`createWebHistory('/admin/')`，路由 path 不再带 `/admin` 前缀
  （如 `/dashboard`），页面 URL 仍是 `/admin/dashboard`；登录页为 `/admin/login`。
- **管理端登录**：`stores/adminAuth.js` 直接用 `/api/auth/login` 的返回落地
  `admin.accessToken`，`role !== 'ADMIN'` 时提示「非管理员账号」并阻止进入；
  权限由后端 `SecurityConfig` 的 `ROLE_ADMIN` 与 `/admin/login` 路由守卫保证
  （后端已去 viewMode 化，不再有 `/auth/switch-view`）。

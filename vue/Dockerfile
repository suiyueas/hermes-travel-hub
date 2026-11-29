# 前端 Dockerfile - 多阶段构建（npm workspaces：apps/web + apps/admin + packages/shared-api）
# 阶段1: 构建
FROM node:18-alpine AS builder

WORKDIR /app

# 复制依赖清单（monorepo 各 workspace 的 package.json 必须齐全，才能 npm ci）
COPY package.json package-lock.json ./
COPY apps/web/package.json apps/web/package.json
COPY apps/admin/package.json apps/admin/package.json
COPY packages/shared-api/package.json packages/shared-api/package.json

# 安装依赖
RUN npm ci --no-audit --no-fund

# 复制源码
COPY . .

# 构建用户端 + 管理端
RUN npm run build

# 阶段2: 运行
FROM nginx:alpine

# 用户端部署在根路径，管理端部署在 /admin/ 子路径
COPY --from=builder /app/apps/web/dist /usr/share/nginx/html
COPY --from=builder /app/apps/admin/dist /usr/share/nginx/html/admin

# 复制nginx配置（与仓库根目录 nginx/nginx.conf 保持一致）
COPY nginx.conf /etc/nginx/conf.d/default.conf

# 暴露端口（HTTPS 配置由 docker-compose 挂载，证书放 nginx/ssl/）
EXPOSE 80 443

CMD ["nginx", "-g", "daemon off;"]

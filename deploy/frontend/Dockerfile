# syntax=docker/dockerfile:1
# ============================================================
# 前端镜像：Node 构建 + nginx 托管静态资源与 API 反向代理
# 构建上下文必须是项目根目录（dynamic-form/）：
#   docker build -f deploy/frontend/Dockerfile -t dynamic-form-frontend:latest .
# ============================================================

# ---------- 阶段 1：构建静态资源 ----------
FROM node:22-alpine AS builder

WORKDIR /app

# 固定 pnpm 版本；使用国内镜像 + 独立 store，下面的 cache mount 才能命中
RUN corepack enable \
    && corepack prepare pnpm@9 --activate \
    && pnpm config set registry https://registry.npmmirror.com \
    && pnpm config set store-dir /root/.local/share/pnpm/store

# 先拷 package 清单，利用层缓存（依赖不变时不重新 pnpm install）
COPY frontend/package.json frontend/pnpm-lock.yaml frontend/pnpm-workspace.yaml ./
RUN --mount=type=cache,target=/root/.local/share/pnpm/store \
    pnpm install --frozen-lockfile --prefer-offline

COPY frontend/ ./

# VITE_BASE_URL 留空 => 前端请求走相对路径 /admin-api，由 nginx 反代到后端容器
ENV VITE_BASE_URL="" \
    VITE_API_URL="/admin-api" \
    VITE_BASE_PATH="/" \
    VITE_OUT_DIR="dist"
RUN pnpm build:local

# ---------- 阶段 2：nginx 运行镜像 ----------
FROM nginx:1.27-alpine

ENV TZ=Asia/Shanghai
COPY --from=builder /app/dist /usr/share/nginx/html
COPY deploy/frontend/nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

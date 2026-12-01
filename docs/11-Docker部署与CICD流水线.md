# Docker 部署与 CI/CD 流水线（Docker Desktop / Jenkins）

## 一、文件清单

| 文件 | 作用 |
| --- | --- |
| `deploy/docker-compose.yml` | 编排 MySQL + Redis + 后端 + 前端（本地运行） |
| `deploy/backend/Dockerfile` | 后端多阶段构建：Maven/JDK25 编译 → JRE25 运行 |
| `deploy/frontend/Dockerfile` | 前端多阶段构建：Node22/pnpm 构建 → nginx 托管 |
| `deploy/frontend/nginx.conf` | 静态资源 + `/admin-api` 反向代理到 `backend:8088` |
| `backend/yudao-server/src/main/resources/application-docker.yaml` | 容器专用 profile，DB/Redis 地址走环境变量 |
| `backend/.dockerignore` / `.dockerignore` | 排除 target/node_modules 等，加速构建 |
| `deploy/jenkins/docker-compose.yml` | 启动 Jenkins（挂载 docker.sock + 项目目录） |
| `deploy/jenkins/Jenkinsfile` | 流水线：构建镜像 → compose 部署 → 健康检查 |

## 二、一键启动（本地运行，不含 CI）

```bash
cd D:/code/dynamic-form
docker compose -f deploy/docker-compose.yml up -d --build
```

访问：

- 前端：http://localhost （端口由 `FRONTEND_PORT` 控制，默认 80）
- 后端：http://localhost:8088 （`BACKEND_PORT` 控制）
- MySQL：`127.0.0.1:3308`，Redis：`127.0.0.1:6380`

> 注意：首次 `--build` 会下载 JDK25/Maven/Node 基础镜像并编译，耗时较长（10-20 分钟）。

关键设计：

1. **前后端容器互通**：前端 nginx 把 `/admin-api/**` 反代到 `backend:8088`，浏览器只访问 80 端口，无跨域问题。
2. **配置隔离**：容器用 `application-docker.yaml`，通过 `DB_HOST=mysql`、`REDIS_HOST=redis` 等服务名连接；本地 IDE 仍用 `application-local.yaml`（127.0.0.1:3308/6380），互不干扰。
3. **数据库初始化**：MySQL 首次启动按 `01~06` 顺序执行 SQL（含 BPM 建表），已有数据卷不会重复初始化。
4. **后端启用的 profile**：compose 里设置 `SPRING_PROFILES_ACTIVE: docker`，所以容器实际加载 `application.yaml` + `application-docker.yaml`；本地 IDEA 启动用的是 `application.yaml` + `application-local.yaml`（`application.yaml` 默认 `active: local`，会被容器环境变量覆盖）。
5. **前端启用的构建模式**：Dockerfile 执行 `pnpm build:local`，Vite 使用 `--mode env.local`，读取 `.env` + `.env.local`，再由 Dockerfile 的 `ENV VITE_*` 覆盖 API 地址等少数变量。`.env.local` 里 `VITE_APP_CAPTCHA_ENABLE=false`，登录页不展示验证码；因此 `application-docker.yaml` 和 compose 环境变量都同步设置了 `yudao.captcha.enable=false`，否则会报「验证码不能为空」。

## 三、Jenkins CI/CD 流水线

### 3.1 启动 Jenkins

```bash
docker compose -f deploy/jenkins/docker-compose.yml up -d
```

访问 http://localhost:8080 。由于 compose 里设置了 `runSetupWizard=false`，首次无需密码向导，直接进入（如提示解锁，执行 `docker exec dynamic-form-jenkins cat /var/jenkins_home/secrets/initialAdminPassword`）。

安装插件：`Docker`、`Docker Commons`、`Pipeline`（LTS 通常已自带）。

### 3.2 创建流水线任务

1. 新建任务 → Pipeline → 勾选 "Pipeline script from SCM"。
2. SCM 选 Git，填仓库地址（Jenkins 容器需能访问；本地挂载目录也可改用 `Pipeline script` 直接粘贴 Jenkinsfile 内容）。
3. Script path 填 `deploy/jenkins/Jenkinsfile`。
4. 保存后点击 "Build Now"。

### 3.3 流水线阶段

| 阶段 | 动作 |
| --- | --- |
| Build Backend Image | `docker build -f deploy/backend/Dockerfile -t dynamic-form-backend:<BUILD_NUMBER> .` |
| Build Frontend Image | `docker build -f deploy/frontend/Dockerfile -t dynamic-form-frontend:<BUILD_NUMBER> .` |
| Deploy | 用 `BACKEND_IMAGE_TAG/FRONTEND_IMAGE_TAG` 覆盖 compose 镜像 tag，`up -d --no-deps` 重建前后端 |
| Health Check | 轮询后端返回 401（说明服务已起）+ 前端首页 200 |

### 3.4 两种典型改法

- **希望推到镜像仓库**：把 Jenkinsfile 里 `REGISTRY` 填上，`docker tag` 后 `docker push`，compose 的 image 改为 `${REGISTRY}/dynamic-form-backend:${TAG}`。
- **希望 SCM 提交自动触发**：在 Git 仓库配 webhook 指向 `http://<jenkins-host>:8080/github-webhook/`（或 GitLab 对应路径），并在任务里勾选 "GitHub hook trigger for GITScm polling"。

## 四、与 Kubernetes 的关系（重要）

**结论：这套 Docker Compose + Jenkins 的方案与 K8s 是「同一类问题的不同层级解法」，不是依赖关系。**

### 4.1 各自解决什么

| | Docker Compose（当前方案） | Kubernetes |
| --- | --- | --- |
| 部署单元 | 容器（service） | Pod（一个或多个容器） |
| 调度 | 单机，固定端口 | 多机集群，自动调度到节点 |
| 扩缩容 | 手动改副本 | `kubectl scale` / HPA 自动扩缩 |
| 自愈 | `restart: unless-stopped`（单机进程级） | 节点宕机自动迁移 Pod |
| 服务发现 | compose 网络内服务名 | Service + DNS + ClusterIP |
| 配置/密钥 | 环境变量 / `.env` | ConfigMap / Secret |
| 滚动升级 | `up -d` 重建 | Deployment 原生滚动更新 + 回滚 |
| 适用规模 | 本地开发、单机小系统 | 生产集群、多副本、高可用 |

### 4.2 什么情况下需要 K8s

- 需要**多副本 + 负载均衡**（一个后端实例扛不住）；
- 需要**故障自愈**（机器挂了自动在别处拉起）；
- 需要**灰度/金丝雀发布**、自动扩缩容；
- 多个团队协作、统一资源配额与命名空间隔离。

如果只是本地开发或单机部署，Docker Compose 足够，上 K8s 反而增加运维成本。

### 4.3 CI/CD 在 K8s 场景怎么变

Jenkins 的角色不变（构建镜像 + 推送仓库），变的是**部署步骤**：

```
当前方案： Jenkins → docker build → docker compose up -d（本地单机）
K8s 方案：  Jenkins → docker build → docker push 镜像仓库 → kubectl set image / helm upgrade（集群）
```

对应 K8s 资源：Deployment（后端/前端）、Service（集群内访问）、Ingress（替代 nginx 的 `/admin-api` 反代与域名路由）、ConfigMap/Secret（替代环境变量）、StatefulSet + PVC（MySQL/Redis，生产更常用托管数据库）。

## 五、注意事项

1. **JDK25 镜像**：`eclipse-temurin:25-jre` 与 `maven:3.9.16-eclipse-temurin-25` 已验证可拉取。
2. **构建上下文**：前后端都必须是项目根 `.`。后端 Dockerfile 通过 `backend/` 前缀拷贝 Maven 模块，前端需要 COPY `deploy/frontend/nginx.conf`，命令不能写错。若误用 `./backend` 作为后端上下文，会出现 `yudao-module-form/pom.xml: not found`。
3. **数据库**：生产环境建议用托管 MySQL/Redis，K8s 里不建议把数据库当普通 Deployment 跑。
4. **安全**：Jenkins 挂了 `docker.sock` 等于给了宿主机 root 权限，仅建议本地/内网使用；生产用 K8s 应改用 ServiceAccount + RBAC。
5. **前端依赖安装**：Dockerfile 已使用 `registry.npmmirror.com` 和 BuildKit `cache mount` 缓存 pnpm store。首次构建仍需下载全部依赖（本次约 2 分钟），后续改代码重新构建会命中缓存、明显加快。若卡住超过 10 分钟，优先检查网络/代理或镜像源。
6. **pnpm workspace**：`frontend/pnpm-workspace.yaml` 必须包含 `packages: - '.'`，否则 pnpm 9 在执行 `pnpm build:local` 时会报 `packages field missing or empty`；Dockerfile 已在安装依赖前拷贝该文件，保证 install/build 环境一致。
7. **前端容器 Up 但 `localhost` 拒绝连接**：先执行 `docker port dynamic-form-frontend`。若无输出，说明容器没有真正发布 80 端口（旧容器/重建时端口未生效），执行 `docker compose -f deploy/docker-compose.yml up -d --force-recreate frontend` 重建即可。

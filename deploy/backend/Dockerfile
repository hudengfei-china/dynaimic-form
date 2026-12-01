# syntax=docker/dockerfile:1
# ============================================================
# 后端镜像：JDK25 + Spring Boot 4 + Maven 多阶段构建
# 构建上下文必须是项目根目录（dynamic-form/），与前端 Dockerfile 保持一致：
#   docker build -f deploy/backend/Dockerfile -t dynamic-form-backend:latest .
# ============================================================

# ---------- 阶段 1：编译打包 ----------
FROM maven:3.9.16-eclipse-temurin-25 AS builder

WORKDIR /build

# 先只拷贝 pom，利用 Docker 层缓存（依赖不变时不重新下载）
COPY backend/pom.xml ./
COPY backend/yudao-dependencies/pom.xml yudao-dependencies/pom.xml
COPY backend/yudao-framework/pom.xml yudao-framework/pom.xml
COPY backend/yudao-server/pom.xml yudao-server/pom.xml
COPY backend/yudao-module-system/pom.xml yudao-module-system/pom.xml
COPY backend/yudao-module-infra/pom.xml yudao-module-infra/pom.xml
COPY backend/yudao-module-bpm/pom.xml yudao-module-bpm/pom.xml
COPY backend/yudao-module-form/pom.xml yudao-module-form/pom.xml

# 预热依赖（失败也继续，保证后续源码齐全后能真正构建）
RUN mvn -B -q dependency:go-offline -DskipTests || true

# 拷贝全部源码后打包（跳过测试，CI 里可另行执行测试）
COPY backend/ ./
RUN mvn -B -q -pl yudao-server -am -DskipTests clean package

# ---------- 阶段 2：运行镜像 ----------
FROM eclipse-temurin:25-jre

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms512m -Xmx1024m -Djava.security.egd=file:/dev/./urandom"

WORKDIR /app
COPY --from=builder /build/yudao-server/target/yudao-server.jar app.jar

EXPOSE 8088

# 通过环境变量覆盖配置：SPRING_PROFILES_ACTIVE、DB_HOST、REDIS_HOST 等
# application-docker.yaml 会读取这些环境变量
ENTRYPOINT ["sh", "-c", "exec java ${JAVA_OPTS} -jar app.jar --spring.profiles.active=${SPRING_PROFILES_ACTIVE:-docker} $ARGS"]

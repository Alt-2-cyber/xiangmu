# Policy Manager Service
FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="OmniTrust Team"
LABEL version="1.0.0"
LABEL description="Policy Management Service with OPA Integration"

# 设置工作目录
WORKDIR /app

# 安装必要工具
RUN apk add --no-cache curl

# 复制 jar 文件
COPY target/policy-manager-1.0.0.jar app.jar

# 创建非 root 用户
RUN addgroup -S omnitrust && adduser -S omnitrust -G omnitrust
USER omnitrust

# 暴露端口
EXPOSE 8082

# JVM 参数
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8082/actuator/health || exit 1

# 启动命令
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Djava.security.egd=file:/dev/./urandom -jar /app/app.jar"]

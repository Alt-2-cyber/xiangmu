# Blockchain Service
FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="OmniTrust Team"
LABEL version="1.0.0"
LABEL description="Blockchain Service with Hyperledger Fabric Integration"

# 设置工作目录
WORKDIR /app

# 安装必要工具
RUN apk add --no-cache curl

# 复制 jar 文件
COPY target/blockchain-service-1.0.0.jar app.jar

# 创建非 root 用户
RUN addgroup -S omnitrust && adduser -S omnitrust -G omnitrust
USER omnitrust

# 暴露端口
EXPOSE 8083

# JVM 参数
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC"

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8083/actuator/health || exit 1

# 启动命令
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Djava.security.egd=file:/dev/./urandom -jar /app/app.jar"]

# 多阶段构建 - 构建阶段
FROM openjdk:17-jdk-slim AS builder

WORKDIR /build

# 复制Maven配置文件
COPY pom.xml .
COPY ../pom.xml ../pom.xml

# 复制源代码
COPY src ./src

# 构建应用（跳过测试以加速构建）
RUN apt-get update && apt-get install -y maven && \
    mvn clean package -DskipTests

# 运行阶段
FROM openjdk:17-jre-slim

# 设置工作目录
WORKDIR /app

# 创建非root用户
RUN groupadd -r omnitrust && useradd -r -g omnitrust omnitrust

# 从构建阶段复制JAR文件
COPY --from=builder /build/target/*.jar app.jar

# 创建日志目录
RUN mkdir -p /app/logs && chown -R omnitrust:omnitrust /app

# 切换到非root用户
USER omnitrust

# 暴露端口
EXPOSE 8080 9090

# 健康检查
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1

# JVM参数
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

# 启动应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Djava.security.egd=file:/dev/./urandom -jar app.jar"]

# 测试运行指南

## 测试分类

本项目包含三类测试：

1. **单元测试** - 不需要外部依赖，快速执行
2. **集成测试** - 需要 Docker 环境，使用 Testcontainers
3. **性能测试** - 用于验证性能指标

## 运行测试

### 1. 运行单元测试（推荐）

单元测试不需要任何外部依赖，可以快速执行：

```bash
# 使用 Maven 运行（自动排除集成测试和性能测试）
mvn test

# 或者明确指定
mvn test -DexcludedGroups="integration | performance"
```

**预期结果：**
- ✅ DataNormalizerTest - 通过
- ✅ KafkaProducerServiceTest - 通过
- ✅ DataServiceGrpcImplTest - 通过
- ✅ HealthCheckTest - 通过
- ⏭️ DataCollectorIntegrationTest - 跳过
- ⏭️ PerformanceTest - 跳过

### 2. 运行集成测试

集成测试需要 Docker 环境：

#### 步骤：

1. **启动 Docker Desktop**
   - Windows: 打开 Docker Desktop 应用
   - Mac: 打开 Docker Desktop 应用
   - Linux: 确保 Docker daemon 正在运行

2. **等待 Docker 完全启动**
   - 系统托盘图标显示绿色
   - 运行 `docker info` 确认

3. **运行集成测试**

```bash
# 运行所有测试（包括集成测试）
mvn test -DexcludedGroups=

# 只运行集成测试
mvn test -Dgroups=integration
```

**预期结果：**
- ✅ DataCollectorIntegrationTest - 通过（需要约 1-2 分钟）

### 3. 运行性能测试

性能测试用于验证系统是否达到性能指标：

```bash
# 运行性能测试
mvn test -Dgroups=performance

# 运行所有测试（包括性能测试）
mvn test -DexcludedGroups=integration
```

**预期结果：**
```
========================================
数据标准化性能测试结果:
处理数量: 10000
处理时间: 856 ms
实际QPS: 11682.24
目标QPS: 10000
========================================
```

### 4. 运行所有测试

运行所有测试（需要 Docker）：

```bash
# 1. 确保 Docker 正在运行
docker info

# 2. 运行所有测试
mvn test -DexcludedGroups=
```

## IDE 配置

### IntelliJ IDEA

#### 运行单元测试（排除集成测试）

1. 打开 Run/Debug Configurations
2. 点击 "+" 添加新的 JUnit 配置
3. 配置如下：
   - Name: "Unit Tests"
   - Test kind: Tags
   - Tag expression: `!integration & !performance`
   - Class: `com.omnitrust.collector.*`

#### 运行集成测试

1. 确保 Docker Desktop 正在运行
2. 创建新的 JUnit 配置：
   - Name: "Integration Tests"
   - Test kind: Tags
   - Tag expression: `integration`

### Eclipse

#### 运行单元测试

1. 右键项目 → Run As → Maven test
2. 配置 Maven goals: `test -DexcludedGroups="integration | performance"`

## 测试覆盖率

### 生成覆盖率报告

```bash
# 运行测试并生成覆盖率报告
mvn test jacoco:report

# 查看报告
# 打开 target/site/jacoco/index.html
```

### 覆盖率目标

- 总覆盖率: > 80%
- 行覆盖率: > 80%
- 分支覆盖率: > 70%

## 常见问题

### 1. Docker 相关错误

**错误信息：**
```
java.lang.IllegalStateException: Could not find a valid Docker environment
```

**解决方案：**
- 启动 Docker Desktop
- 等待 Docker 完全启动
- 或者运行单元测试：`mvn test`

### 2. 端口被占用

**错误信息：**
```
Port 9090 already in use
```

**解决方案：**
```bash
# 查找占用端口的进程
netstat -ano | findstr :9090

# 结束进程（Windows）
taskkill /PID <进程ID> /F
```

### 3. 内存不足

**错误信息：**
```
java.lang.OutOfMemoryError: Java heap space
```

**解决方案：**
```bash
# 设置 Maven 内存
set MAVEN_OPTS=-Xmx1024m

# 或者在运行测试时指定
mvn test -DargLine="-Xmx1024m"
```

### 4. 测试超时

**错误信息：**
```
org.junit.jupiter.api.timeout.TimeoutException
```

**解决方案：**
- 检查网络连接（集成测试需要下载 Docker 镜像）
- 增加超时时间
- 使用更快的网络或本地 Docker 镜像

## CI/CD 配置

### GitHub Actions

```yaml
name: Test

on: [push, pull_request]

jobs:
  unit-test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-java@v3
        with:
          java-version: '17'
      - run: mvn test

  integration-test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-java@v3
        with:
          java-version: '17'
      - name: Run integration tests
        run: mvn test -Dgroups=integration
```

### Jenkins Pipeline

```groovy
pipeline {
    agent any
    
    stages {
        stage('Unit Tests') {
            steps {
                sh 'mvn test'
            }
        }
        
        stage('Integration Tests') {
            steps {
                sh 'mvn test -Dgroups=integration'
            }
        }
    }
    
    post {
        always {
            junit '**/target/surefire-reports/*.xml'
        }
    }
}
```

## 测试最佳实践

1. **本地开发** - 频繁运行单元测试，快速反馈
2. **提交前** - 运行所有单元测试
3. **PR/MR** - CI 自动运行所有测试
4. **发布前** - 运行性能测试验证性能指标

## 测试命令速查

```bash
# 快速单元测试
mvn test

# 完整测试（需要 Docker）
mvn test -DexcludedGroups=

# 集成测试
mvn test -Dgroups=integration

# 性能测试
mvn test -Dgroups=performance

# 特定测试类
mvn test -Dtest=DataNormalizerTest

# 特定测试方法
mvn test -Dtest=DataNormalizerTest#testNormalizeBasicRequest

# 生成覆盖率报告
mvn test jacoco:report
```

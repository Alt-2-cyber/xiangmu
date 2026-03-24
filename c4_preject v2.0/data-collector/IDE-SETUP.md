# IDE 测试配置指南

## 问题说明

当在 IDE 中直接运行测试时，可能会尝试运行所有测试（包括需要 Docker 的集成测试），导致以下错误：

```
java.lang.IllegalStateException: Could not find a valid Docker environment
```

## 解决方案

### 方案 1：使用 Maven 运行测试（推荐）

在 IDE 中使用 Maven 插件运行测试：

#### IntelliJ IDEA

1. 打开 Maven 工具窗口（View → Tool Windows → Maven）
2. 展开 data-collector → Lifecycle
3. 双击 `test`

或者在 Maven 插件中配置：
1. 打开 Run/Debug Configurations
2. 点击 "+" → Maven
3. 配置：
   - Name: "Unit Tests"
   - Working directory: `$MODULE_WORKING_DIR$`
   - Command line: `test`
   - Profiles: （留空）

#### Eclipse

1. 右键项目 → Run As → Maven build...
2. Goals: `test`
3. 点击 Run

### 方案 2：配置 IDE 排除集成测试

#### IntelliJ IDEA

**方法 A：创建测试配置**

1. Run → Edit Configurations
2. 点击 "+" → JUnit
3. 配置：
   - Name: "Unit Tests Only"
   - Test kind: Tags
   - Tag expression: `!integration & !performance`
   - Class: `com.omnitrust.collector.*`

**方法 B：排除测试类**

1. Run → Edit Configurations
2. 点击 "+" → JUnit
3. 配置：
   - Name: "Unit Tests"
   - Test kind: Pattern
   - Pattern: `!*IntegrationTest,!*PerformanceTest`

**方法 C：使用测试套件**

创建测试套件类：

```java
package com.omnitrust.collector;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.SuiteDisplayName;

@Suite
@SuiteDisplayName("Unit Tests Suite")
@SelectClasses({
    com.omnitrust.collector.service.DataNormalizerTest.class,
    com.omnitrust.collector.service.KafkaProducerServiceTest.class,
    com.omnitrust.collector.service.grpc.DataServiceGrpcImplTest.class,
    com.omnitrust.collector.controller.HealthCheckTest.class
})
public class UnitTestSuite {
}
```

然后运行这个测试套件。

#### Eclipse

1. 右键项目 → Run As → Run Configurations
2. 选择 JUnit
3. 点击 "New launch configuration"
4. 配置：
   - Name: "Unit Tests"
   - Test method: 选择 "Include all test methods"
   - 在 "Include" 标签页添加：`com.omnitrust.collector.service.*`
   - 在 "Exclude" 标签页添加：`*IntegrationTest`, `*PerformanceTest`

### 方案 3：运行集成测试（需要 Docker）

如果需要运行集成测试：

1. **启动 Docker Desktop**
   - Windows: 打开 Docker Desktop 应用
   - Mac: 打开 Docker Desktop 应用
   - Linux: 确保 Docker daemon 正在运行

2. **等待 Docker 完全启动**
   - 系统托盘图标显示绿色
   - 运行 `docker info` 确认

3. **运行集成测试**

#### IntelliJ IDEA

1. Run → Edit Configurations
2. 点击 "+" → JUnit
3. 配置：
   - Name: "Integration Tests"
   - Test kind: Tags
   - Tag expression: `integration`

#### Maven

```bash
mvn test -Dgroups=integration
```

### 方案 4：临时禁用集成测试

如果不想配置，可以临时重命名集成测试：

```java
// 将 @Test 注解注释掉
// @Test
@DisplayName("集成测试：单条数据采集")
void testCollectSingleEvent() {
    // ...
}
```

## 快速测试命令

### Maven 命令

```bash
# 运行单元测试（推荐）
mvn test

# 运行特定测试类
mvn test -Dtest=DataNormalizerTest

# 运行特定测试方法
mvn test -Dtest=DataNormalizerTest#testNormalizeBasicRequest

# 运行集成测试（需要 Docker）
mvn test -Dgroups=integration

# 运行性能测试
mvn test -Dgroups=performance

# 运行所有测试（需要 Docker）
mvn test -DexcludedGroups=
```

### IDE 快捷键

#### IntelliJ IDEA

- `Ctrl+Shift+F10` - 运行当前测试方法
- `Shift+F10` - 运行上次测试
- `Alt+Shift+F10` - 选择运行配置

#### Eclipse

- `Alt+Shift+X, T` - 运行测试
- `Ctrl+F11` - 运行上次测试

## 验证配置

运行以下命令验证配置是否正确：

```bash
# 检查 Maven 配置
mvn help:effective-pom | grep -A 5 "maven-surefire-plugin"

# 运行单元测试
mvn test

# 检查测试结果
# 应该看到：Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
```

## 常见问题

### 1. IDE 中仍然运行集成测试

**解决方案：**
- 使用 Maven 插件运行测试
- 或创建专门的测试配置（见方案 2）

### 2. 测试运行缓慢

**解决方案：**
- 只运行单元测试：`mvn test`
- 或在 IDE 中运行单个测试类

### 3. 找不到测试类

**解决方案：**
```bash
# 重新编译
mvn clean compile test-compile

# 刷新 IDE 项目
# IntelliJ: File → Invalidate Caches / Restart
# Eclipse: Project → Clean
```

## 推荐工作流

### 日常开发

1. 编写代码
2. 运行单个测试方法（IDE 快捷键）
3. 提交前运行所有单元测试：`mvn test`

### 完整验证

1. 启动 Docker Desktop
2. 运行所有测试：`mvn test -DexcludedGroups=`
3. 检查测试覆盖率：`mvn test jacoco:report`

### CI/CD

```bash
# 单元测试（快速）
mvn test

# 集成测试（需要 Docker）
mvn test -Dgroups=integration

# 性能测试
mvn test -Dgroups=performance
```

## 测试分类

| 测试类型 | 标签 | 需要 Docker | 运行频率 |
|---------|------|------------|---------|
| 单元测试 | 无 | ❌ | 每次提交 |
| 集成测试 | integration | ✅ | PR/MR |
| 性能测试 | performance | ❌ | 发布前 |

## 总结

**最简单的方法：使用 Maven 运行测试**

```bash
mvn test
```

这将自动跳过需要 Docker 的集成测试，只运行快速的单元测试。

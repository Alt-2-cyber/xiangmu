# Java 23 支持说明

## 问题

当使用 Java 23 运行测试时，可能会遇到以下错误：

```
java.lang.IllegalArgumentException: Java 23 (67) is not supported by the current version of Byte Buddy which officially supports Java 22 (66)
```

这是因为 Mockito 依赖的 Byte Buddy 版本不支持 Java 23。

## 解决方案

### 已完成的配置

1. **升级 Byte Buddy 版本**
   - 版本：1.15.10（支持 Java 23）
   - 添加到 `data-collector/pom.xml`

2. **启用实验性功能**
   - 添加 JVM 参数：`-Dnet.bytebuddy.experimental=true`
   - 配置在 Maven Surefire Plugin

### 配置详情

#### pom.xml 配置

```xml
<!-- Byte Buddy for Java 23 support -->
<dependency>
    <groupId>net.bytebuddy</groupId>
    <artifactId>byte-buddy</artifactId>
    <version>1.15.10</version>
    <scope>test</scope>
</dependency>
```

#### Maven Surefire 配置

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <argLine>-Dnet.bytebuddy.experimental=true</argLine>
    </configuration>
</plugin>
```

## 运行测试

现在可以正常使用 Java 23 运行测试：

```bash
# 清理并重新编译
mvn clean compile

# 运行测试
mvn test
```

## 其他解决方案

### 方案 2：使用 Java 17（项目推荐）

项目配置的 Java 版本是 17，建议使用 Java 17：

1. 安装 Java 17
2. 设置 JAVA_HOME 环境变量
3. 运行测试

```bash
# Windows
set JAVA_HOME=C:\Program Files\Java\jdk-17
mvn test

# Linux/Mac
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
mvn test
```

### 方案 3：在 IDE 中配置

#### IntelliJ IDEA

1. File → Project Structure → Project
2. SDK: 选择 Java 17 或 Java 23
3. Language level: 17

#### Eclipse

1. Window → Preferences → Java → Installed JREs
2. 添加 Java 17 JRE
3. 项目右键 → Properties → Java Compiler
4. Compiler compliance level: 17

## 验证配置

运行以下命令验证配置：

```bash
# 检查 Java 版本
java -version

# 检查 Maven 使用的 Java
mvn -version

# 运行测试
mvn test
```

## 常见问题

### 1. 仍然报错

如果仍然报错，尝试：

```bash
# 清理 Maven 缓存
mvn clean

# 删除本地仓库的 byte-buddy
rm -rf ~/.m2/repository/net/bytebuddy

# 重新下载依赖
mvn dependency:resolve

# 运行测试
mvn test
```

### 2. IDE 中运行测试报错

在 IDE 运行配置中添加 VM 参数：

```
-Dnet.bytebuddy.experimental=true
```

### 3. 警告信息

以下警告可以忽略：

```
WARNING: A Java agent has been loaded dynamically
WARNING: Dynamic loading of agents will be disallowed by default in a future release
```

这是 Java 23 的新安全特性，不影响测试运行。

## 技术说明

### Byte Buddy 版本兼容性

| Byte Buddy 版本 | 支持的 Java 版本 |
|----------------|-----------------|
| 1.14.x         | Java 8 - Java 22 |
| 1.15.x         | Java 8 - Java 23+ |

### Mockito 版本兼容性

| Mockito 版本 | Byte Buddy 版本 |
|-------------|----------------|
| 5.11.0      | 1.14.x (默认)   |
| 5.11.0      | 1.15.x (手动指定) |

## 参考资料

- [Byte Buddy 官方文档](https://bytebuddy.net/)
- [Mockito 官方文档](https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html)
- [Java 23 发布说明](https://openjdk.org/projects/jdk/23/)

# JWT Secret Key 使用指南

## 什么是 JWT Secret Key？

JWT Secret Key 是用于**签名和验证** JWT token 的密钥：
- **签名**：生成 token 时使用 secret key 进行签名
- **验证**：验证 token 时使用相同的 secret key 验证签名

## 安全要求

⚠️ **重要：生产环境必须使用强密钥！**

1. **长度要求**：至少 256 位（32 字节）
2. **复杂度**：使用随机生成的强密钥
3. **保密性**：不要在代码或配置文件中硬编码
4. **环境变量**：使用环境变量设置

## 如何生成 Secret Key？

### 方法 1：使用 OpenSSL（推荐）

```bash
# 生成 256 位随机密钥（Base64 编码）
openssl rand -base64 32

# 示例输出：
# 7Kx8mN2pQ5rT9vW3yZ6aB1cD4eF7gH0iJ3kL6mN9oP2qR5sT8uV1wX4yZ
```

### 方法 2：使用 Java

```java
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import java.util.Base64;

SecretKey key = Keys.secretKeyFor(SignatureAlgorithm.HS256);
String secret = Base64.getEncoder().encodeToString(key.getEncoded());
System.out.println(secret);
```

### 方法 3：使用 UUID

```java
String secret = UUID.randomUUID().toString() + UUID.randomUUID().toString();
```

### 方法 4：运行 JwtUtil 工具类

```bash
cd d:/table/c4_preject/api-gateway
mvn exec:java -Dexec.mainClass="com.omnitrust.gateway.util.JwtUtil"
```

## 如何配置？

### 方式 1：环境变量（推荐）

```bash
# Linux/Mac
export JWT_SECRET="your-very-long-and-secure-secret-key-at-least-256-bits"

# Windows PowerShell
$env:JWT_SECRET="your-very-long-and-secure-secret-key-at-least-256-bits"

# Windows CMD
set JWT_SECRET=your-very-long-and-secure-secret-key-at-least-256-bits

# Docker
docker run -e JWT_SECRET="your-secret-key" api-gateway
```

### 方式 2：application.yml（仅用于开发）

```yaml
jwt:
  enabled: true
  secret: "your-secret-key-here"  # 不推荐！
```

## 如何生成 JWT Token？

### 使用 JwtUtil 工具类

```java
import com.omnitrust.gateway.util.JwtUtil;

// 生成 token
String token = JwtUtil.generateToken(
    "user-001",           // 用户 ID
    "admin",              // 角色
    "your-secret-key"     // Secret Key
);

System.out.println("Token: " + token);
```

### 使用 curl 测试

```bash
# 假设有一个认证服务
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin"}'

# 响应示例：
# {"token":"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."}
```

## 如何使用 JWT Token？

### 在请求头中携带 Token

```bash
curl http://localhost:8080/api/v1/policies \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

### 前端使用

```javascript
// 存储 token
localStorage.setItem('token', response.data.token);

// 发送请求
fetch('/api/v1/policies', {
    headers: {
        'Authorization': 'Bearer ' + localStorage.getItem('token')
    }
});
```

## 示例：完整的认证流程

### 1. 用户登录

```bash
POST /api/v1/auth/login
{
    "username": "admin",
    "password": "admin123"
}
```

### 2. 服务器返回 Token

```json
{
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresIn": 86400
}
```

### 3. 客户端使用 Token 访问 API

```bash
GET /api/v1/policies
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

### 4. 网关验证 Token

- 验证签名
- 检查过期时间
- 提取用户信息
- 转发请求到后端服务

## 常见问题

### Q1: Token 验证失败？

**原因：**
- Secret Key 不匹配
- Token 已过期
- Token 格式错误

**解决：**
```bash
# 检查 Secret Key 是否一致
echo $JWT_SECRET

# 重新生成 Token
```

### Q2: 如何刷新 Token？

**方案：**
- 使用 Refresh Token
- 或在 Token 快过期时重新登录

### Q3: 多服务共享 Secret Key？

**方案：**
- 所有服务使用相同的 Secret Key
- 或使用统一的认证服务

## 安全建议

1. ✅ 使用强密钥（至少 256 位）
2. ✅ 使用环境变量配置
3. ✅ 定期更换 Secret Key
4. ✅ Token 有效期不宜过长
5. ✅ 使用 HTTPS 传输
6. ❌ 不要在代码中硬编码
7. ❌ 不要提交到 Git

## 测试

### 生成测试 Token

```bash
cd d:/table/c4_preject/api-gateway

# 编译
mvn clean package

# 运行 JwtUtil 生成测试 token
java -cp target/api-gateway-1.0.0.jar com.omnitrust.gateway.util.JwtUtil
```

### 验证 Token

```bash
# 使用生成的 token 访问 API
curl http://localhost:8080/api/v1/policies \
  -H "Authorization: Bearer <your-token>"
```

## 总结

**开发环境：**
- 使用默认 Secret Key（已配置）
- 或生成随机 Secret Key

**生产环境：**
- 必须使用环境变量 `JWT_SECRET`
- 使用强密钥（至少 256 位）
- 定期更换 Secret Key

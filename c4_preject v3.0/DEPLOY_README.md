# 阿里云服务器部署 - 快速指南

## 🚀 一键部署（推荐）

### 在阿里云服务器上执行：

```bash
# 1. 连接服务器
ssh root@your-server-ip

# 2. 下载并运行部署脚本
curl -o clone-and-deploy.sh https://raw.githubusercontent.com/Alt-2-cyber/xiangmu/main/clone-and-deploy.sh
chmod +x clone-and-deploy.sh
./clone-and-deploy.sh
```

### 部署脚本会自动：
1. ✅ 安装 Git、Docker、Docker Compose
2. ✅ 从 GitHub 克隆项目
3. ✅ 配置环境变量（JWT Secret、数据库密码）
4. ✅ 启动所有服务
5. ✅ 配置防火墙

## 📋 部署后配置

### 1. 配置阿里云安全组

在阿里云控制台 → 安全组 → 添加规则：

| 端口 | 协议 | 授权对象 | 说明 |
|------|------|---------|------|
| 80 | TCP | 0.0.0.0/0 | HTTP |
| 443 | TCP | 0.0.0.0/0 | HTTPS |
| 8080 | TCP | 0.0.0.0/0 | API Gateway |

### 2. 访问应用

- **前端**: http://your-server-ip
- **API**: http://your-server-ip:8080
- **账号**: admin / admin123

### 3. 查看部署信息

```bash
cat /opt/omnitrust/deploy-info.txt
```

## 🔧 常用命令

```bash
cd /opt/omnitrust

# 查看服务状态
docker-compose -f docker-compose.prod.yml ps

# 查看日志
docker-compose -f docker-compose.prod.yml logs -f

# 重启服务
docker-compose -f docker-compose.prod.yml restart

# 更新代码
git pull && docker-compose -f docker-compose.prod.yml up -d --build
```

## 📚 详细文档

- [阿里云快速开始](./ALIYUN_QUICK_START.md)
- [详细部署指南](./ALIYUN_DEPLOY.md)
- [项目说明](./README.md)

## 🐛 遇到问题？

1. 查看日志: `docker-compose logs -f`
2. 检查服务: `docker ps -a`
3. 重启服务: `docker-compose restart`
4. 查看文档: [ALIYUN_QUICK_START.md](./ALIYUN_QUICK_START.md)

---

**GitHub 仓库**: https://github.com/Alt-2-cyber/xiangmu

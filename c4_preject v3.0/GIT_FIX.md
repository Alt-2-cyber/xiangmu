# Git 克隆失败解决方案

## 问题原因
网络连接不稳定，导致 Git 克隆中断。

## 解决方案

### 方案 1：增加 Git 缓冲区（推荐）

```bash
# 配置 Git 缓冲区
git config --global http.postBuffer 524288000
git config --global http.lowSpeedLimit 0
git config --global http.lowSpeedTime 999999

# 重新克隆
git clone https://github.com/Alt-2-cyber/xiangmu.git /opt/omnitrust
```

### 方案 2：使用浅克隆

```bash
# 浅克隆（只克隆最近的提交）
git clone --depth 1 https://github.com/Alt-2-cyber/xiangmu.git /opt/omnitrust
```

### 方案 3：使用 SSH 协议

```bash
# 使用 SSH 协议克隆
git clone git@github.com:Alt-2-cyber/xiangmu.git /opt/omnitrust
```

### 方案 4：使用国内镜像

```bash
# 使用 Gitee 镜像（如果有）
git clone https://gitee.com/your-username/xiangmu.git /opt/omnitrust
```

### 方案 5：分步克隆

```bash
# 创建目录
mkdir -p /opt/omnitrust
cd /opt/omnitrust

# 初始化 Git
git init

# 添加远程仓库
git remote add origin https://github.com/Alt-2-cyber/xiangmu.git

# 分批拉取
git fetch --depth=1 origin main
git checkout main
```

### 方案 6：使用代理（如果有）

```bash
# 配置代理
git config --global http.proxy http://proxy-server:port
git config --global https.proxy https://proxy-server:port

# 克隆
git clone https://github.com/Alt-2-cyber/xiangmu.git /opt/omnitrust
```

## 完整修复脚本

```bash
#!/bin/bash

echo "修复 Git 克隆问题..."

# 配置 Git
git config --global http.postBuffer 524288000
git config --global http.lowSpeedLimit 0
git config --global http.lowSpeedTime 999999

# 删除失败的目录
rm -rf /opt/omnitrust

# 尝试浅克隆
echo "尝试浅克隆..."
if git clone --depth 1 https://github.com/Alt-2-cyber/xiangmu.git /opt/omnitrust; then
    echo "[OK] 克隆成功"
else
    echo "[失败] 浅克隆失败，尝试完整克隆..."
    git clone https://github.com/Alt-2-cyber/xiangmu.git /opt/omnitrust
fi

# 检查是否成功
if [ -d "/opt/omnitrust" ]; then
    echo "[OK] 项目克隆成功"
    cd /opt/omnitrust
    ls -la
else
    echo "[错误] 克隆失败，请检查网络连接"
fi
```

## 快速修复命令

直接在服务器执行：

```bash
# 配置 Git 缓冲区
git config --global http.postBuffer 524288000

# 删除失败的目录
rm -rf /opt/omnitrust

# 使用浅克隆
git clone --depth 1 https://github.com/Alt-2-cyber/xiangmu.git /opt/omnitrust

# 如果还是失败，尝试多次
for i in {1..3}; do
    echo "尝试 $i/3..."
    rm -rf /opt/omnitrust
    if git clone --depth 1 https://github.com/Alt-2-cyber/xiangmu.git /opt/omnitrust; then
        echo "克隆成功！"
        break
    fi
    sleep 5
done
```

## 继续部署

克隆成功后，继续执行：

```bash
cd /opt/omnitrust

# 配置环境变量
if [ ! -f .env ]; then
    JWT_SECRET=$(openssl rand -base64 32)
    DB_PASSWORD=$(openssl rand -base64 16)
    cat > .env << EOF
JWT_SECRET=$JWT_SECRET
DB_PASSWORD=$DB_PASSWORD
DEPLOY_TIME=$(date '+%Y-%m-%d %H:%M:%S')
EOF
    echo "JWT Secret: $JWT_SECRET"
    echo "数据库密码: $DB_PASSWORD"
fi

# 启动服务
if [ -f docker-compose.prod.yml ]; then
    docker-compose -f docker-compose.prod.yml up -d --build
else
    docker-compose up -d --build
fi

# 查看状态
docker-compose ps
```

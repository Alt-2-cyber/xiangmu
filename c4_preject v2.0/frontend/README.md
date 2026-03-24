# OmniTrust 前端控制台

基于 Vue 3 + TypeScript + Element Plus 的安全平台前端应用。

## 技术栈

- **Vue 3** - 渐进式 JavaScript 框架
- **TypeScript** - JavaScript 的超集
- **Vite** - 下一代前端构建工具
- **Element Plus** - Vue 3 UI 组件库
- **Pinia** - Vue 状态管理
- **Vue Router** - Vue 路由管理
- **Axios** - HTTP 请求库
- **ECharts** - 数据可视化图表库
- **WebSocket** - 实时通信

## 项目结构

```
frontend/
├── src/
│   ├── api/              # API 接口
│   ├── assets/           # 静态资源
│   ├── components/       # 公共组件
│   ├── composables/      # 组合式函数
│   ├── layouts/          # 布局组件
│   ├── router/           # 路由配置
│   ├── stores/           # Pinia 状态管理
│   ├── styles/           # 全局样式
│   ├── types/            # TypeScript 类型定义
│   ├── utils/            # 工具函数
│   ├── views/            # 页面组件
│   ├── App.vue           # 根组件
│   └── main.ts           # 入口文件
├── public/               # 公共资源
├── index.html            # HTML 模板
├── vite.config.ts        # Vite 配置
├── tsconfig.json         # TypeScript 配置
└── package.json          # 项目配置
```

## 功能页面

### 1. 仪表盘 (Dashboard)
- 实时攻击趋势图（ECharts 折线图）
- 告警级别分布（饼图）
- 攻击类型 TOP5（柱状图）
- 统计卡片：总攻击次数、已拦截、拦截率、活跃告警
- 最近告警列表

### 2. 事件监控 (Alerts)
- 实时 WebSocket 告警推送
- 告警列表展示
- 筛选：按级别、状态
- 操作：查看详情、处理、解决
- 分页

### 3. 策略管理 (Policies)
- 策略列表展示
- 创建/编辑/删除策略
- 策略类型：访问控制、数据保护、威胁检测、合规性
- 策略状态：激活、停用、草稿
- 同步到 OPA
- 版本历史查看

### 4. 区块链存证 (Evidences)
- 存证列表查询
- 按事件 ID 搜索
- 查看存证详情
- 验证存证真实性

### 5. 攻防演练 (Attacks)
- 演练报告列表
- 触发新演练
- 演练类型选择
- 查看演练报告详情
- 停止正在执行的演练

## 开发指南

### 安装依赖

```bash
npm install
```

### 启动开发服务器

```bash
npm run dev
```

访问 http://localhost:3000

### 构建生产版本

```bash
npm run build
```

### 预览生产版本

```bash
npm run preview
```

## 环境配置

### 开发环境

Vite 开发服务器已配置代理：

```typescript
server: {
  port: 3000,
  proxy: {
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true,
    },
    '/ws': {
      target: 'ws://localhost:8080',
      ws: true,
    },
  },
}
```

### 生产环境

使用 nginx 反向代理：

```nginx
# API 反向代理
location /api/ {
    proxy_pass http://gateway/api/;
}

# WebSocket 反向代理
location /ws/ {
    proxy_pass http://gateway/ws/;
    proxy_http_version 1.1;
    proxy_set_header Upgrade $http_upgrade;
    proxy_set_header Connection "upgrade";
}
```

## Docker 部署

### 构建镜像

```bash
docker build -t omnitrust-frontend:latest .
```

### 运行容器

```bash
docker run -d \
  --name frontend \
  -p 80:80 \
  --network omnitrust-network \
  omnitrust-frontend:latest
```

## 默认账号

- 用户名: `admin`
- 密码: `admin123`

## API 接口

所有 API 请求通过 API Gateway (端口 8080) 转发：

- `/api/v1/dashboard/*` - 仪表盘接口
- `/api/v1/alerts/*` - 告警接口
- `/api/v1/policies/*` - 策略接口
- `/api/v1/evidences/*` - 区块链存证接口
- `/api/v1/attacks/*` - 攻防演练接口
- `/api/v1/auth/*` - 认证接口

## WebSocket

实时告警推送：

```javascript
const ws = new WebSocket('ws://localhost:8080/ws/alerts')
ws.onmessage = (event) => {
  const alert = JSON.parse(event.data)
  // 处理告警
}
```

## 浏览器支持

- Chrome >= 87
- Firefox >= 78
- Safari >= 14
- Edge >= 88

## License

MIT

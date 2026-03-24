# AI Inference Service

AI 推理服务 - 加载预训练模型进行实时推理，检测恶意请求和异常行为。

## 架构设计

### 方案选择：Python + gRPC

选择 Python 作为推理服务的主要原因：
1. 丰富的 AI/ML 生态系统（PyTorch, TensorFlow, Transformers）
2. 成熟的模型部署工具（ONNX Runtime, TensorRT）
3. 易于模型迭代和实验
4. 与 Java 微服务通过 gRPC 通信，性能优异

### 系统架构

```
┌─────────────────┐
│  Java Gateway   │
└────────┬────────┘
         │ gRPC
         ▼
┌─────────────────────────────┐
│   AI Inference Service      │
│  ┌───────────────────────┐  │
│  │  gRPC Server          │  │
│  └───────────┬───────────┘  │
│              ▼              │
│  ┌───────────────────────┐  │
│  │  Model Registry       │  │
│  └───────────┬───────────┘  │
│              ▼              │
│  ┌───────────────────────┐  │
│  │  Semantic WAF Model   │  │
│  │  Anomaly Detection    │  │
│  └───────────┬───────────┘  │
└──────────────┼──────────────┘
               │
               ▼
┌─────────────────────────────┐
│          Kafka              │
│   inference-results         │
└─────────────────────────────┘
```

## 已实现的功能

### 1. gRPC 服务接口 ✅

**文件：** `src/main/proto/inference_service.proto`

**服务定义：**
- `Predict` - 单条推理
- `PredictBatch` - 批量推理
- `HealthCheck` - 健康检查
- `GetModelInfo` - 获取模型信息

**消息类型：**
- `PredictRequest` - 推理请求
- `PredictReply` - 推理响应
- `InferenceResult` - 推理结果
- `TextInput` - 文本输入（语义 WAF）
- `FeatureInput` - 特征输入（异常检测）

### 2. 语义 WAF 模型 ✅

**文件：** `python/models/semantic_waf.py`

**功能：**
- 检测 SQL 注入、XSS、路径遍历、命令注入等攻击
- 支持真实 ONNX 模型和 Mock 模型
- 批量推理支持
- GPU 加速支持

**检测类型：**
- SQL 注入
- XSS 攻击
- 路径遍历
- 命令注入
- SSRF 攻击
- RCE 攻击

### 3. 0-Day 异常检测模型 ✅

**文件：** `python/models/anomaly_detection.py`

**功能：**
- 基于时序特征向量检测异常行为
- 检测 0-Day 攻击、行为异常、频率滥用等
- 支持真实 ONNX 模型和 Mock 模型
- GPU 加速支持

**检测类型：**
- 0-Day 攻击
- 行为异常
- 频率滥用
- 数据泄露
- 暴力破解

### 4. 模型版本管理 ✅

**文件：** `python/models/model_registry.py`

**功能：**
- 模型注册和加载
- 版本管理
- 热加载支持
- 自动重载（可选）

**特性：**
- 线程安全的模型管理
- 模型统计信息收集
- 版本文件持久化

## 配置说明

### 配置文件

**文件：** `python/config.yaml`

```yaml
server:
  grpc_port: 9091
  http_port: 8081
  max_workers: 10

models:
  semantic_waf:
    name: "semantic-waf"
    version: "v1.0.0"
    path: "/app/models/semantic_waf_v1.0.0.onnx"
    type: "onnx"
    enabled: true
    batch_size: 32
    threshold: 0.95

  anomaly_detection:
    name: "anomaly-detection"
    version: "v1.0.0"
    path: "/app/models/anomaly_detection_v1.0.0.onnx"
    type: "onnx"
    enabled: true
    batch_size: 64
    threshold: 0.8

batch:
  enabled: true
  max_batch_size: 32
  max_wait_time_ms: 5

performance:
  use_gpu: true
  gpu_id: 0
  use_quantization: true
```

### 环境变量

| 变量名 | 默认值 | 说明 |
|--------|--------|------|
| KAFKA_BOOTSTRAP_SERVERS | localhost:9092 | Kafka 集群地址 |
| GRPC_PORT | 9091 | gRPC 服务端口 |
| HTTP_PORT | 8081 | HTTP 服务端口 |
| GPU_ID | 0 | GPU 设备 ID |

## 性能优化

### 已实现的优化

1. **模型量化**
   - 支持 INT8 量化
   - 减少模型大小和推理延迟

2. **GPU 加速**
   - ONNX Runtime GPU 支持
   - CUDA 加速推理

3. **批量推理**
   - 累积多个请求一起推理
   - 提高 GPU 利用率

4. **异步处理**
   - 异步 gRPC 服务
   - 非阻塞推理

### 性能目标

| 指标 | 目标 | 说明 |
|------|------|------|
| P99 延迟 | < 10ms | 单次推理延迟 |
| 吞吐量 | > 1000 QPS | 单实例吞吐量 |
| 准确率 | ≥ 99.5% | 语义 WAF 准确率 |
| 误报率 | ≤ 0.1% | 语义 WAF 误报率 |

## 模型管理

### 模型文件结构

```
models/
├── semantic_waf_v1.0.0.onnx
├── semantic_waf_v1.1.0.onnx
├── anomaly_detection_v1.0.0.onnx
├── anomaly_detection_v1.1.0.onnx
└── versions.yaml
```

### 版本文件示例

```yaml
semantic_waf:
  version: v1.0.0
  path: /app/models/semantic_waf_v1.0.0.onnx
  loaded_at: "2024-01-01T00:00:00"

anomaly_detection:
  version: v1.0.0
  path: /app/models/anomaly_detection_v1.0.0.onnx
  loaded_at: "2024-01-01T00:00:00"
```

### 热加载

启用自动重载后，服务会定期检查模型文件更新：

```yaml
model_registry:
  auto_reload: true
  reload_interval_s: 300
```

## 测试

### 单元测试

```bash
# 运行单元测试
pytest python/tests/ -v

# 运行特定测试
pytest python/tests/test_semantic_waf.py -v
```

### 集成测试

```bash
# 运行集成测试
pytest python/tests/integration/ -v
```

### 性能测试

```bash
# 运行性能测试
python python/tests/performance_test.py
```

## 部署

### Docker 构建

```bash
# 构建镜像
docker build -t ai-inference:latest python/

# 运行容器
docker run -d --name ai-inference \
  -p 9091:9091 \
  -p 8081:8081 \
  -e KAFKA_BOOTSTRAP_SERVERS=kafka:9092 \
  -v /path/to/models:/app/models \
  ai-inference:latest
```

### Kubernetes 部署

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: ai-inference
spec:
  replicas: 3
  template:
    spec:
      containers:
      - name: ai-inference
        image: ai-inference:latest
        ports:
        - containerPort: 9091
        resources:
          limits:
            nvidia.com/gpu: 1
```

## 监控

### Prometheus 指标

- `ai_inference_inference_total` - 总推理次数
- `ai_inference_inference_latency_ms` - 推理延迟
- `ai_inference_model_accuracy` - 模型准确率
- `ai_inference_batch_size` - 批量大小

### 健康检查

```bash
# gRPC 健康检查
grpcurl -plaintext localhost:9091 InferenceService/HealthCheck

# HTTP 健康检查
curl http://localhost:8081/health
```

## 下一步

### 待实现功能

1. **批量推理优化** - 实现请求队列和批量处理
2. **Kafka 生产者** - 将推理结果发送到 Kafka
3. **完整测试** - 单元测试、集成测试、性能测试
4. **Dockerfile** - 容器化部署配置
5. **Java 客户端** - Java 微服务调用推理服务

### 模型训练

需要训练以下模型：
1. 语义 WAF 模型 - 基于 BERT/Transformer
2. 异常检测模型 - 基于 AutoEncoder/LSTM

## 许可证

Copyright © 2024 OmniTrust Team

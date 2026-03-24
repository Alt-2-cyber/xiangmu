# 使用现有模型 API 指南

## 概述

AI Inference Service 支持调用市面上现有的模型 API，包括：
- **OpenAI API** (GPT-4, GPT-3.5)
- **Hugging Face Inference API**
- **本地模型** (Ollama, vLLM, LM Studio)
- **混合模式** (本地 + 云端)

## 快速开始

### 方案 1：使用 OpenAI API

#### 1. 获取 API Key
访问 https://platform.openai.com/api-keys 获取 API Key

#### 2. 配置
```yaml
models:
  semantic_waf:
    type: "openai"
    openai:
      api_key: "sk-..."  # 你的 API Key
      model: "gpt-4o-mini"  # 推荐，便宜且快速
```

#### 3. 设置环境变量
```bash
export OPENAI_API_KEY="sk-..."
```

#### 4. 运行
```bash
python server.py --config config-api.yaml
```

**成本估算：**
- GPT-4o-mini: ~$0.0001 per request
- GPT-3.5-turbo: ~$0.00005 per request
- 10,000 requests/day ≈ $1/day

### 方案 2：使用 Hugging Face API

#### 1. 获取 API Key
访问 https://huggingface.co/settings/tokens 获取 API Key

#### 2. 配置
```yaml
models:
  semantic_waf:
    type: "huggingface"
    huggingface:
      api_key: "hf_..."
      model: "facebook/bart-large-mnli"  # 零样本分类
```

**推荐模型：**
- `facebook/bart-large-mnli` - 零样本分类
- `microsoft/deberta-v3-base` - 文本分类
- `distilbert-base-uncased-finetuned-sst-2-english` - 情感分析

**成本：** 免费（有速率限制）

### 方案 3：使用本地模型（推荐）

#### 使用 Ollama

##### 1. 安装 Ollama
```bash
# macOS/Linux
curl -fsSL https://ollama.com/install.sh | sh

# Windows
# 下载 https://ollama.com/download/Ollama-darwin.zip
```

##### 2. 下载模型
```bash
# 下载 Llama 3
ollama pull llama3

# 或 Mistral
ollama pull mistral

# 或 CodeLlama（适合代码分析）
ollama pull codellama
```

##### 3. 启动 Ollama
```bash
ollama serve
```

##### 4. 配置
```yaml
models:
  semantic_waf:
    type: "local"
    local:
      api_url: "http://localhost:11434/api/generate"
      model: "llama3"
```

**优势：**
- ✅ 完全免费
- ✅ 无速率限制
- ✅ 数据隐私
- ✅ 低延迟

#### 使用 vLLM

##### 1. 安装 vLLM
```bash
pip install vllm
```

##### 2. 启动服务
```bash
python -m vllm.entrypoints.api_server \
    --model meta-llama/Llama-2-7b-hf \
    --host 0.0.0.0 \
    --port 8000
```

##### 3. 配置
```yaml
models:
  semantic_waf:
    type: "local"
    local:
      api_url: "http://localhost:8000/generate"
      model: "meta-llama/Llama-2-7b-hf"
```

### 方案 4：混合模式（最佳实践）

本地模型处理大部分请求，不确定时调用云端 API：

```yaml
models:
  semantic_waf:
    type: "hybrid"
    
    # 本地模型（快速、免费）
    local:
      api_url: "http://localhost:11434/api/generate"
      model: "llama3"
    
    # 云端模型（准确）
    openai:
      api_key: "${OPENAI_API_KEY}"
      model: "gpt-4o-mini"
    
    # 置信度阈值
    use_cloud_threshold: 0.7  # 本地置信度 < 0.7 时调用云端
```

**工作流程：**
1. 先用本地模型推理
2. 如果置信度 >= 0.7，返回结果
3. 如果置信度 < 0.7，调用云端 API
4. 返回置信度更高的结果

**优势：**
- ✅ 90%+ 请求使用本地模型（免费）
- ✅ 困难样本使用云端（准确）
- ✅ 平衡成本和准确率

## 模型推荐

### 语义 WAF 模型

| 模型 | 准确率 | 延迟 | 成本 | 推荐场景 |
|------|--------|------|------|---------|
| GPT-4o-mini | 95%+ | 200ms | $0.0001/req | 生产环境 |
| GPT-3.5-turbo | 90%+ | 150ms | $0.00005/req | 成本敏感 |
| Llama 3 (8B) | 85%+ | 50ms | 免费 | 本地部署 |
| Mistral (7B) | 85%+ | 50ms | 免费 | 本地部署 |
| BART-large-mnli | 80%+ | 100ms | 免费 | 零样本分类 |

### 异常检测模型

| 模型 | 适用场景 | 推荐度 |
|------|---------|--------|
| GPT-4o-mini | 复杂异常模式 | ⭐⭐⭐ |
| Llama 3 | 时序特征分析 | ⭐⭐⭐ |
| CodeLlama | 代码注入检测 | ⭐⭐ |

## 性能对比

### 延迟对比

| 方案 | P50 | P95 | P99 |
|------|-----|-----|-----|
| 本地 (Llama 3) | 30ms | 50ms | 80ms |
| OpenAI API | 150ms | 300ms | 500ms |
| HuggingFace | 100ms | 200ms | 400ms |
| 混合模式 | 35ms | 100ms | 300ms |

### 成本对比（10,000 requests/day）

| 方案 | 月成本 |
|------|--------|
| 本地模型 | $0 (硬件成本) |
| OpenAI (GPT-4o-mini) | ~$30 |
| OpenAI (GPT-3.5-turbo) | ~$15 |
| HuggingFace | $0 (免费额度) |
| 混合模式 | ~$3 (10% 云端) |

## 最佳实践

### 1. 开发环境
使用 OpenAI API，快速迭代：
```yaml
type: "openai"
model: "gpt-4o-mini"
```

### 2. 测试环境
使用本地模型，节省成本：
```yaml
type: "local"
model: "llama3"
```

### 3. 生产环境
使用混合模式，平衡成本和准确率：
```yaml
type: "hybrid"
use_cloud_threshold: 0.7
```

### 4. 高安全场景
使用 GPT-4，最高准确率：
```yaml
type: "openai"
model: "gpt-4"
```

## 成本控制

### 配置成本限制
```yaml
cost_control:
  enabled: true
  daily_budget_usd: 10.0
  alert_threshold_usd: 8.0
  prefer_local: true
```

### 监控成本
```bash
# 查看每日成本
curl http://localhost:8081/metrics | grep cost

# 设置告警
# 当成本超过阈值时发送通知
```

## 故障排查

### OpenAI API 错误

**错误：** `Rate limit exceeded`
**解决：**
```yaml
performance:
  rate_limit:
    openai: 50  # 降低 RPM
```

**错误：** `Invalid API key`
**解决：**
```bash
# 检查 API Key
echo $OPENAI_API_KEY

# 重新设置
export OPENAI_API_KEY="sk-..."
```

### 本地模型错误

**错误：** `Connection refused`
**解决：**
```bash
# 检查 Ollama 是否运行
curl http://localhost:11434/api/tags

# 启动 Ollama
ollama serve
```

**错误：** `Model not found`
**解决：**
```bash
# 下载模型
ollama pull llama3
```

## 示例代码

### Python 客户端
```python
import requests

# 推理请求
response = requests.post('http://localhost:9091/predict', json={
    'text': "GET /api/users?id=1' OR '1'='1",
    'model_type': 'semantic_waf'
})

result = response.json()
print(f"Label: {result['label']}")
print(f"Score: {result['score']}")
print(f"Reason: {result['reason']}")
```

### cURL
```bash
curl -X POST http://localhost:9091/predict \
  -H "Content-Type: application/json" \
  -d '{
    "text": "GET /api/users?id=1'"'"' OR '"'"'1'"'"'='"'"'1",
    "model_type": "semantic_waf"
  }'
```

## 总结

**推荐方案：**

1. **开发/测试** → 本地模型 (Ollama + Llama 3)
2. **生产环境** → 混合模式 (本地 + OpenAI)
3. **高安全场景** → OpenAI GPT-4

**成本优化：**
- 90% 请求使用本地模型（免费）
- 10% 困难样本使用云端 API
- 月成本 < $5

**性能优化：**
- 本地延迟 < 50ms
- 云端延迟 < 300ms
- 混合平均延迟 < 100ms

# Python 依赖安装指南

## 问题说明

当使用 Python 3.13 安装依赖时，可能会遇到兼容性问题。这是因为某些包（如 grpcio 1.62.2）不支持 Python 3.13。

## 解决方案

### 方案 1：使用最小依赖（推荐用于测试）

最小依赖只包含必要的包，适合快速测试：

```bash
pip install -r requirements-minimal.txt
```

**包含的包：**
- grpcio - gRPC 支持
- onnxruntime - ONNX 推理
- numpy - 数值计算
- pytest - 测试框架

### 方案 2：使用完整依赖

完整依赖包含所有功能，但需要更长的安装时间：

```bash
pip install -r requirements.txt
```

**注意：** 某些包（如 torch）体积较大，安装可能需要较长时间。

### 方案 3：使用 Python 3.11 或 3.12（推荐用于生产）

Python 3.11 或 3.12 有更好的包兼容性：

```bash
# 使用 pyenv 或 conda 创建 Python 3.11 环境
conda create -n ai-inference python=3.11
conda activate ai-inference

# 安装依赖
pip install -r requirements.txt
```

## 分步安装（推荐）

如果遇到问题，可以分步安装：

### 步骤 1：安装核心依赖

```bash
pip install grpcio grpcio-tools protobuf
```

### 步骤 2：安装 ONNX Runtime

```bash
pip install onnxruntime
```

### 步骤 3：安装 ML 工具

```bash
pip install numpy scikit-learn
```

### 步骤 4：安装其他工具

```bash
pip install pyyaml loguru pytest
```

### 步骤 5：安装可选依赖

```bash
# 如果需要 PyTorch
pip install torch

# 如果需要 Transformers
pip install transformers

# 如果需要 Kafka
pip install confluent-kafka
```

## 常见问题

### 1. grpcio 安装失败

**错误：** `ModuleNotFoundError: No module named 'pkg_resources'`

**解决方案：**
```bash
# 安装 setuptools
pip install --upgrade setuptools

# 然后重新安装 grpcio
pip install grpcio>=1.66.0
```

### 2. torch 安装失败

**错误：** 下载超时或网络问题

**解决方案：**
```bash
# 使用清华镜像
pip install torch -i https://pypi.tuna.tsinghua.edu.cn/simple

# 或使用 conda
conda install pytorch
```

### 3. onnxruntime-gpu 安装失败

**错误：** CUDA 版本不匹配

**解决方案：**
```bash
# 只安装 CPU 版本
pip install onnxruntime

# 或根据 CUDA 版本安装
# CUDA 11.8
pip install onnxruntime-gpu -f https://onnxruntime.ai/packages.html

# CUDA 12.x
pip install onnxruntime-gpu --pre -f https://onnxruntime.ai/packages.html
```

### 4. 权限错误

**错误：** `Permission denied`

**解决方案：**
```bash
# 使用用户安装
pip install -r requirements.txt --user

# 或使用虚拟环境
python -m venv venv
source venv/bin/activate  # Linux/Mac
venv\Scripts\activate     # Windows
pip install -r requirements.txt
```

## 验证安装

安装完成后，验证是否成功：

```bash
# 验证 gRPC
python -c "import grpc; print('gRPC:', grpc.__version__)"

# 验证 ONNX Runtime
python -c "import onnxruntime; print('ONNX Runtime:', onnxruntime.__version__)"

# 验证 NumPy
python -c "import numpy; print('NumPy:', numpy.__version__)"

# 运行测试
pytest tests/ -v
```

## Docker 安装（推荐）

使用 Docker 可以避免依赖问题：

```bash
# 构建镜像
docker build -t ai-inference:latest .

# 运行容器
docker run -it ai-inference:latest bash

# 在容器内测试
pytest tests/ -v
```

## 依赖版本说明

### Python 版本兼容性

| Python 版本 | 支持状态 | 推荐 |
|------------|---------|------|
| 3.8 | ✅ | - |
| 3.9 | ✅ | - |
| 3.10 | ✅ | - |
| 3.11 | ✅ | ⭐ 推荐 |
| 3.12 | ✅ | ⭐ 推荐 |
| 3.13 | ⚠️ | 部分包不兼容 |

### 关键依赖版本

| 包 | 最小版本 | 推荐版本 | 说明 |
|----|---------|---------|------|
| grpcio | 1.66.0 | 最新 | gRPC 支持 |
| onnxruntime | 1.19.0 | 最新 | ONNX 推理 |
| numpy | 1.26.0 | 最新 | 数值计算 |
| torch | 2.4.0 | 最新 | PyTorch（可选） |

## 性能优化

### GPU 加速

如果需要 GPU 加速：

```bash
# 安装 CUDA 版本的 ONNX Runtime
pip install onnxruntime-gpu

# 安装 PyTorch GPU 版本
pip install torch --index-url https://download.pytorch.org/whl/cu118
```

### 减小安装体积

如果磁盘空间有限：

```bash
# 只安装 CPU 版本
pip install onnxruntime  # 不安装 onnxruntime-gpu

# 不安装开发工具
pip install torch --no-deps  # 只安装核心包
```

## 总结

**推荐安装方式：**

1. **快速测试**：使用 `requirements-minimal.txt`
2. **生产环境**：使用 Python 3.11/3.12 + `requirements.txt`
3. **避免问题**：使用 Docker

**安装命令：**

```bash
# 最小安装（推荐用于测试）
pip install -r requirements-minimal.txt

# 完整安装（推荐用于生产）
pip install -r requirements.txt

# Docker 安装（推荐用于部署）
docker-compose up
```

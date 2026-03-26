"""
语义 WAF 模型推理服务

使用预训练模型检测 HTTP 请求中的恶意模式
"""

import time
import numpy as np
from typing import Dict, List, Tuple, Optional
from loguru import logger
from pathlib import Path
import onnxruntime as ort


class SemanticWAFModel:
    """语义 WAF 模型"""
    
    def __init__(self, config: Dict):
        self.config = config
        self.model_name = config['name']
        self.model_version = config['version']
        self.model_path = config['path']
        self.labels = config['labels']
        self.threshold = config['threshold']
        self.batch_size = config['batch_size']
        
        self.session = None
        self.is_loaded = False
        self.load_time_ms = 0
        self.inference_count = 0
        self.total_latency_ms = 0.0
        
        logger.info(f"Initializing SemanticWAFModel: {self.model_name} v{self.model_version}")
    
    def load(self) -> bool:
        """加载模型"""
        try:
            start_time = time.time()
            
            # 检查模型文件是否存在
            if not Path(self.model_path).exists():
                logger.warning(f"Model file not found: {self.model_path}, using mock model")
                self.is_loaded = True
                self.load_time_ms = int((time.time() - start_time) * 1000)
                return True
            
            # 创建 ONNX Runtime 会话
            sess_options = ort.SessionOptions()
            sess_options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
            
            # GPU 加速
            if self.config.get('use_gpu', False):
                providers = ['CUDAExecutionProvider', 'CPUExecutionProvider']
            else:
                providers = ['CPUExecutionProvider']
            
            self.session = ort.InferenceSession(
                self.model_path,
                sess_options=sess_options,
                providers=providers
            )
            
            self.is_loaded = True
            self.load_time_ms = int((time.time() - start_time) * 1000)
            
            logger.info(f"Model loaded successfully: {self.model_name} in {self.load_time_ms}ms")
            return True
            
        except Exception as e:
            logger.error(f"Failed to load model: {e}")
            self.is_loaded = False
            return False
    
    def predict(self, text: str) -> Tuple[str, float, str]:
        """
        单条推理
        
        Args:
            text: HTTP 请求文本
            
        Returns:
            (label, score, reason)
        """
        start_time = time.time()
        
        try:
            if not self.is_loaded:
                return "error", 0.0, "Model not loaded"
            
            # 使用真实模型或 mock
            if self.session is None:
                label, score, reason = self._mock_predict(text)
            else:
                label, score, reason = self._real_predict(text)
            
            # 更新统计
            latency_ms = (time.time() - start_time) * 1000
            self.inference_count += 1
            self.total_latency_ms += latency_ms
            
            return label, score, reason
            
        except Exception as e:
            logger.error(f"Prediction failed: {e}")
            return "error", 0.0, str(e)
    
    def predict_batch(self, texts: List[str]) -> List[Tuple[str, float, str]]:
        """批量推理"""
        results = []
        for text in texts:
            results.append(self.predict(text))
        return results
    
    def _mock_predict(self, text: str) -> Tuple[str, float, str]:
        """Mock 预测（用于测试）"""
        text_lower = text.lower()
        
        # SQL 注入检测（优先级最高）
        sql_patterns = ["' or '", "' or 1=1", "union select", "union all", 
                       "drop table", "drop database", "insert into", 
                       "delete from", "update set", "--", "/*", "*/"]
        if any(pattern in text_lower for pattern in sql_patterns):
            return "sql_injection", 0.98, "Detected SQL injection patterns"
        
        # XSS 检测
        xss_patterns = ['<script', 'javascript:', 'onerror=', 'onload=', 
                       'alert(', 'document.cookie', '<img', '<iframe']
        if any(pattern in text_lower for pattern in xss_patterns):
            return "xss", 0.97, "Detected XSS attack patterns"
        
        # 路径遍历检测
        if '../' in text or '..\\' in text:
            return "path_traversal", 0.95, "Detected path traversal attempt"
        
        # 命令注入检测
        cmd_patterns = ['| cat', '| ls', '; cat', '; ls', '&& cat', '|| cat',
                       '$(whoami)', '`whoami`', '${', '$(cat']
        if any(pattern in text_lower for pattern in cmd_patterns):
            return "command_injection", 0.94, "Detected command injection patterns"
        
        # SSRF 检测
        ssrf_patterns = ['http://', 'https://', 'ftp://', 'file://', 'gopher://']
        if any(pattern in text_lower for pattern in ssrf_patterns):
            return "ssrf", 0.93, "Detected SSRF attempt"
        
        # 正常请求
        return "normal", 0.99, "Request appears normal"
    
    def _real_predict(self, text: str) -> Tuple[str, float, str]:
        """真实模型预测"""
        # 预处理
        input_data = self._preprocess(text)
        
        # 推理
        outputs = self.session.run(None, input_data)
        
        # 后处理
        label, score = self._postprocess(outputs)
        
        reason = f"Model prediction: {label} with confidence {score:.4f}"
        return label, score, reason
    
    def _preprocess(self, text: str) -> Dict[str, np.ndarray]:
        """预处理"""
        # 这里需要根据实际模型实现预处理逻辑
        # 示例：将文本转换为模型输入格式
        max_length = 512
        tokens = text[:max_length].encode('utf-8')
        input_ids = np.array([tokens], dtype=np.int64)
        attention_mask = np.ones_like(input_ids)
        
        return {
            'input_ids': input_ids,
            'attention_mask': attention_mask
        }
    
    def _postprocess(self, outputs: List[np.ndarray]) -> Tuple[str, float]:
        """后处理"""
        # 获取预测结果
        logits = outputs[0]
        probs = self._softmax(logits)
        
        # 获取最高概率的标签
        pred_idx = np.argmax(probs)
        score = float(probs[pred_idx])
        label = self.labels[pred_idx] if pred_idx < len(self.labels) else "unknown"
        
        return label, score
    
    @staticmethod
    def _softmax(x: np.ndarray) -> np.ndarray:
        """Softmax 函数"""
        exp_x = np.exp(x - np.max(x))
        return exp_x / exp_x.sum()
    
    def get_stats(self) -> Dict:
        """获取统计信息"""
        avg_latency = (self.total_latency_ms / self.inference_count 
                      if self.inference_count > 0 else 0.0)
        
        return {
            'model_name': self.model_name,
            'model_version': self.model_version,
            'is_loaded': self.is_loaded,
            'load_time_ms': self.load_time_ms,
            'inference_count': self.inference_count,
            'avg_latency_ms': avg_latency
        }
    
    def unload(self):
        """卸载模型"""
        if self.session:
            del self.session
            self.session = None
        self.is_loaded = False
        logger.info(f"Model unloaded: {self.model_name}")

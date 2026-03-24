"""
0-Day 异常检测模型推理服务

使用时序特征向量检测异常行为
"""

import time
import numpy as np
from typing import Dict, List, Tuple, Optional
from loguru import logger
from pathlib import Path
import onnxruntime as ort
from sklearn.preprocessing import StandardScaler


class AnomalyDetectionModel:
    """0-Day 异常检测模型"""
    
    def __init__(self, config: Dict):
        self.config = config
        self.model_name = config['name']
        self.model_version = config['version']
        self.model_path = config['path']
        self.feature_dim = config['feature_dim']
        self.threshold = config['threshold']
        self.batch_size = config['batch_size']
        
        self.session = None
        self.scaler = StandardScaler()
        self.is_loaded = False
        self.load_time_ms = 0
        self.inference_count = 0
        self.total_latency_ms = 0.0
        
        logger.info(f"Initializing AnomalyDetectionModel: {self.model_name} v{self.model_version}")
    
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
    
    def predict(self, features: List[float]) -> Tuple[float, str, str]:
        """
        单条推理
        
        Args:
            features: 特征向量
            
        Returns:
            (anomaly_score, anomaly_type, reason)
        """
        start_time = time.time()
        
        try:
            if not self.is_loaded:
                return 0.0, "error", "Model not loaded"
            
            # 使用真实模型或 mock
            if self.session is None:
                score, anomaly_type, reason = self._mock_predict(features)
            else:
                score, anomaly_type, reason = self._real_predict(features)
            
            # 更新统计
            latency_ms = (time.time() - start_time) * 1000
            self.inference_count += 1
            self.total_latency_ms += latency_ms
            
            return score, anomaly_type, reason
            
        except Exception as e:
            logger.error(f"Prediction failed: {e}")
            return 0.0, "error", str(e)
    
    def predict_batch(self, features_batch: List[List[float]]) -> List[Tuple[float, str, str]]:
        """批量推理"""
        results = []
        for features in features_batch:
            results.append(self.predict(features))
        return results
    
    def _mock_predict(self, features: List[float]) -> Tuple[float, str, str]:
        """Mock 预测（用于测试）"""
        # 基于特征的简单异常检测
        features_array = np.array(features)
        
        # 计算异常分数（基于特征的统计特性）
        mean = np.mean(features_array)
        std = np.std(features_array)
        max_val = np.max(features_array)
        min_val = np.min(features_array)
        
        # 异常检测规则
        anomaly_score = 0.0
        anomaly_type = "normal"
        reason = "Normal behavior detected"
        
        # 检查极端值（优先级最高）
        if max_val > 1000.0 or min_val < -1000.0:
            anomaly_score = 0.9
            anomaly_type = "zero_day"
            reason = "Detected extreme feature values"
        
        # 检查特定模式（优先级次高）
        elif len(features) >= 10:
            # 检查频率异常（第一个特征是请求频率）
            if features[0] > 100:
                anomaly_score = 0.88
                anomaly_type = "rate_abuse"
                reason = "Detected abnormal request rate"
            
            # 检查数据泄露模式（第6个特征是数据传输量）
            elif features[5] > 50:
                anomaly_score = 0.87
                anomaly_type = "data_exfiltration"
                reason = "Detected potential data exfiltration"
            
            # 检查高方差
            elif std > 2.0:
                anomaly_score = 0.85
                anomaly_type = "behavioral"
                reason = "Detected high variance in features"
            
            # 检查异常均值
            elif abs(mean) > 1.5:
                anomaly_score = 0.8
                anomaly_type = "behavioral"
                reason = "Detected abnormal mean value"
        
        # 检查高方差（如果没有特定模式）
        elif std > 2.0:
            anomaly_score = 0.85
            anomaly_type = "behavioral"
            reason = "Detected high variance in features"
        
        # 检查异常均值
        elif abs(mean) > 1.5:
            anomaly_score = 0.8
            anomaly_type = "behavioral"
            reason = "Detected abnormal mean value"
        
        return anomaly_score, anomaly_type, reason
    
    def _real_predict(self, features: List[float]) -> Tuple[float, str, str]:
        """真实模型预测"""
        # 预处理
        input_data = self._preprocess(features)
        
        # 推理
        outputs = self.session.run(None, input_data)
        
        # 后处理
        score = self._postprocess(outputs)
        
        # 确定异常类型
        if score > 0.9:
            anomaly_type = "zero_day"
            reason = "High confidence anomaly detected"
        elif score > 0.8:
            anomaly_type = "behavioral"
            reason = "Behavioral anomaly detected"
        else:
            anomaly_type = "normal"
            reason = "Normal behavior"
        
        return score, anomaly_type, reason
    
    def _preprocess(self, features: List[float]) -> Dict[str, np.ndarray]:
        """预处理"""
        # 标准化特征
        features_array = np.array(features, dtype=np.float32)
        
        # 填充或截断到固定维度
        if len(features_array) < self.feature_dim:
            padding = np.zeros(self.feature_dim - len(features_array), dtype=np.float32)
            features_array = np.concatenate([features_array, padding])
        else:
            features_array = features_array[:self.feature_dim]
        
        # 添加 batch 维度
        features_array = features_array.reshape(1, -1)
        
        return {'features': features_array}
    
    def _postprocess(self, outputs: List[np.ndarray]) -> float:
        """后处理"""
        # 获取异常分数
        score = float(outputs[0][0])
        
        # 确保分数在 [0, 1] 范围内
        score = max(0.0, min(1.0, score))
        
        return score
    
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

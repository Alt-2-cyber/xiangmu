"""
异常检测模型单元测试
"""

import pytest
import numpy as np
from models.anomaly_detection import AnomalyDetectionModel


class TestAnomalyDetectionModel:
    """异常检测模型测试"""
    
    @pytest.fixture
    def model_config(self):
        """模型配置"""
        return {
            'name': 'anomaly-detection',
            'version': 'v1.0.0',
            'path': '/app/models/anomaly_detection_v1.0.0.onnx',
            'type': 'onnx',
            'feature_dim': 128,
            'threshold': 0.8,
            'batch_size': 64,
            'use_gpu': False
        }
    
    @pytest.fixture
    def model(self, model_config):
        """创建模型实例"""
        model = AnomalyDetectionModel(model_config)
        model.load()
        return model
    
    def test_model_initialization(self, model_config):
        """测试模型初始化"""
        model = AnomalyDetectionModel(model_config)
        
        assert model.model_name == 'anomaly-detection'
        assert model.model_version == 'v1.0.0'
        assert model.feature_dim == 128
        assert model.threshold == 0.8
        assert not model.is_loaded
    
    def test_model_load(self, model_config):
        """测试模型加载"""
        model = AnomalyDetectionModel(model_config)
        success = model.load()
        
        assert success
        assert model.is_loaded
    
    def test_normal_behavior(self, model):
        """测试正常行为"""
        # 正常特征向量
        features = [0.1, 0.2, 0.3, 0.4, 0.5] + [0.0] * 123
        
        score, anomaly_type, reason = model.predict(features)
        
        assert score < 0.8
        assert anomaly_type == "normal"
        assert "normal" in reason.lower()
    
    def test_extreme_values(self, model):
        """测试极端值检测"""
        # 包含极端值的特征向量
        features = [5000.0, -4000.0, 0.1, 0.2, 0.3] + [0.0] * 123
        
        score, anomaly_type, reason = model.predict(features)
        
        assert score > 0.8
        assert anomaly_type == "zero_day"
        assert "extreme" in reason.lower()
    
    def test_high_variance(self, model):
        """测试高方差检测"""
        # 高方差特征向量
        features = [3.0, -3.0, 2.5, -2.5, 2.0, -2.0, 1.5, -1.5] + [0.0] * 120
        
        score, anomaly_type, reason = model.predict(features)
        
        assert score > 0.8
        assert anomaly_type == "behavioral"
        assert "variance" in reason.lower()
    
    def test_abnormal_mean(self, model):
        """测试异常均值检测"""
        # 异常均值特征向量
        features = [2.0, 1.8, 1.9, 2.1, 1.7, 2.0, 1.8, 1.9] + [0.0] * 120
        
        score, anomaly_type, reason = model.predict(features)
        
        assert score > 0.7
        assert anomaly_type == "behavioral"
        assert "mean" in reason.lower()
    
    def test_rate_abuse(self, model):
        """测试频率滥用检测"""
        # 高请求频率特征（第一个特征是频率，其他保持正常范围）
        features = [150.0, 0.1, 0.2, 0.3, 0.4, 0.5, 0.1, 0.1] + [0.0] * 120
        
        score, anomaly_type, reason = model.predict(features)
        
        assert score > 0.8
        assert anomaly_type == "rate_abuse"
        assert "rate" in reason.lower()
    
    def test_data_exfiltration(self, model):
        """测试数据泄露检测"""
        # 高数据传输量特征（第6个特征是传输量，其他保持正常范围）
        features = [10.0, 0.1, 0.2, 0.3, 0.4, 60.0, 0.1, 0.1] + [0.0] * 120
        
        score, anomaly_type, reason = model.predict(features)
        
        assert score > 0.8
        assert anomaly_type == "data_exfiltration"
        assert "exfiltration" in reason.lower()
    
    def test_batch_prediction(self, model):
        """测试批量预测"""
        features_batch = [
            [0.1, 0.2, 0.3] + [0.0] * 125,  # 正常
            [5000.0, -4000.0, 0.1] + [0.0] * 125,  # 极端值
            [150.0, 0.1, 0.2, 0.3, 0.4, 0.5, 0.1, 0.1] + [0.0] * 120,  # 频率滥用
        ]
        
        results = model.predict_batch(features_batch)
        
        assert len(results) == 3
        assert results[0][1] == "normal"
        assert results[1][1] == "zero_day"
        assert results[2][1] == "rate_abuse"
    
    def test_feature_padding(self, model):
        """测试特征填充"""
        # 短特征向量
        features = [0.1, 0.2, 0.3]
        
        score, anomaly_type, reason = model.predict(features)
        
        # 应该自动填充到 feature_dim
        assert score >= 0.0
        assert anomaly_type in ["normal", "behavioral", "zero_day"]
    
    def test_feature_truncation(self, model):
        """测试特征截断"""
        # 长特征向量
        features = [0.1] * 200
        
        score, anomaly_type, reason = model.predict(features)
        
        # 应该自动截断到 feature_dim
        assert score >= 0.0
        assert anomaly_type in ["normal", "behavioral", "zero_day"]
    
    def test_model_stats(self, model):
        """测试模型统计"""
        # 执行一些推理
        model.predict([0.1, 0.2, 0.3] + [0.0] * 125)
        model.predict([5.0, -4.0, 0.1] + [0.0] * 125)
        
        stats = model.get_stats()
        
        assert stats['model_name'] == 'anomaly-detection'
        assert stats['model_version'] == 'v1.0.0'
        assert stats['is_loaded'] is True
        assert stats['inference_count'] == 2
        assert stats['avg_latency_ms'] > 0
    
    def test_model_unload(self, model):
        """测试模型卸载"""
        assert model.is_loaded
        
        model.unload()
        
        assert not model.is_loaded
        assert model.session is None
    
    def test_predict_without_load(self, model_config):
        """测试未加载时推理"""
        model = AnomalyDetectionModel(model_config)
        # 不加载模型
        
        score, anomaly_type, reason = model.predict([0.1, 0.2, 0.3])
        
        assert score == 0.0
        assert anomaly_type == "error"
        assert "not loaded" in reason.lower()
    
    def test_empty_features(self, model):
        """测试空特征向量"""
        features = []
        
        score, anomaly_type, reason = model.predict(features)
        
        # 应该处理空特征向量
        assert score >= 0.0
        assert anomaly_type in ["normal", "behavioral", "zero_day", "error"]
    
    def test_numpy_array_input(self, model):
        """测试 numpy 数组输入"""
        features = np.array([0.1, 0.2, 0.3] + [0.0] * 125)
        
        score, anomaly_type, reason = model.predict(features.tolist())
        
        assert score >= 0.0
        assert anomaly_type in ["normal", "behavioral", "zero_day"]

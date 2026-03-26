"""
语义 WAF 模型单元测试
"""

import pytest
from models.semantic_waf import SemanticWAFModel


class TestSemanticWAFModel:
    """语义 WAF 模型测试"""
    
    @pytest.fixture
    def model_config(self):
        """模型配置"""
        return {
            'name': 'semantic-waf',
            'version': 'v1.0.0',
            'path': '/app/models/semantic_waf_v1.0.0.onnx',
            'type': 'onnx',
            'labels': [
                'normal',
                'sql_injection',
                'xss',
                'path_traversal',
                'command_injection',
                'ssrf',
                'rce'
            ],
            'threshold': 0.95,
            'batch_size': 32,
            'use_gpu': False
        }
    
    @pytest.fixture
    def model(self, model_config):
        """创建模型实例"""
        model = SemanticWAFModel(model_config)
        model.load()
        return model
    
    def test_model_initialization(self, model_config):
        """测试模型初始化"""
        model = SemanticWAFModel(model_config)
        
        assert model.model_name == 'semantic-waf'
        assert model.model_version == 'v1.0.0'
        assert model.threshold == 0.95
        assert not model.is_loaded
    
    def test_model_load(self, model_config):
        """测试模型加载"""
        model = SemanticWAFModel(model_config)
        success = model.load()
        
        assert success
        assert model.is_loaded
    
    def test_normal_request(self, model):
        """测试正常请求"""
        text = "GET /api/users?id=123 HTTP/1.1"
        label, score, reason = model.predict(text)
        
        assert label == "normal"
        assert score > 0.9
        assert "normal" in reason.lower()
    
    def test_sql_injection(self, model):
        """测试 SQL 注入检测"""
        # 基础 SQL 注入
        text1 = "GET /api/users?id=1' OR '1'='1"
        label1, score1, reason1 = model.predict(text1)
        
        assert label1 == "sql_injection"
        assert score1 > 0.9
        assert "sql" in reason1.lower()
        
        # UNION 注入
        text2 = "GET /api/users?id=1 UNION SELECT * FROM users--"
        label2, score2, reason2 = model.predict(text2)
        
        assert label2 == "sql_injection"
        assert score2 > 0.9
        
        # DROP TABLE
        text3 = "POST /api/data HTTP/1.1\n\nid=1; DROP TABLE users;"
        label3, score3, reason3 = model.predict(text3)
        
        assert label3 == "sql_injection"
        assert score3 > 0.9
    
    def test_xss_detection(self, model):
        """测试 XSS 检测"""
        # Script 标签
        text1 = "GET /page?content=<script>alert('XSS')</script>"
        label1, score1, reason1 = model.predict(text1)
        
        assert label1 == "xss"
        assert score1 > 0.9
        assert "xss" in reason1.lower()
        
        # JavaScript 协议
        text2 = "GET /page?link=javascript:alert(document.cookie)"
        label2, score2, reason2 = model.predict(text2)
        
        assert label2 == "xss"
        assert score2 > 0.9
        
        # 事件处理器
        text3 = "POST /comment HTTP/1.1\n\n<img src=x onerror=alert(1)>"
        label3, score3, reason3 = model.predict(text3)
        
        assert label3 == "xss"
        assert score3 > 0.9
    
    def test_path_traversal(self, model):
        """测试路径遍历检测"""
        # Unix 路径遍历
        text1 = "GET /files?path=../../../etc/passwd"
        label1, score1, reason1 = model.predict(text1)
        
        assert label1 == "path_traversal"
        assert score1 > 0.9
        assert "path" in reason1.lower()
        
        # Windows 路径遍历
        text2 = "GET /files?path=..\\..\\..\\windows\\system32\\config\\sam"
        label2, score2, reason2 = model.predict(text2)
        
        assert label2 == "path_traversal"
        assert score2 > 0.9
    
    def test_command_injection(self, model):
        """测试命令注入检测"""
        # 管道符
        text1 = "GET /ping?host=localhost | cat /etc/passwd"
        label1, score1, reason1 = model.predict(text1)
        
        assert label1 == "command_injection"
        assert score1 > 0.9
        assert "command" in reason1.lower()
        
        # 分号
        text2 = "GET /exec?cmd=ls; cat /etc/shadow"
        label2, score2, reason2 = model.predict(text2)
        
        assert label2 == "command_injection"
        assert score2 > 0.9
        
        # 反引号
        text3 = "POST /run HTTP/1.1\n\ncmd=`whoami`"
        label3, score3, reason3 = model.predict(text3)
        
        assert label3 == "command_injection"
        assert score3 > 0.9
    
    def test_ssrf_detection(self, model):
        """测试 SSRF 检测"""
        # HTTP SSRF
        text1 = "GET /fetch?url=http://internal-server/admin"
        label1, score1, reason1 = model.predict(text1)
        
        assert label1 == "ssrf"
        assert score1 > 0.9
        assert "ssrf" in reason1.lower()
        
        # File 协议
        text2 = "GET /read?file=file:///etc/passwd"
        label2, score2, reason2 = model.predict(text2)
        
        assert label2 == "ssrf"
        assert score2 > 0.9
    
    def test_batch_prediction(self, model):
        """测试批量预测"""
        texts = [
            "GET /api/users HTTP/1.1",
            "GET /api/users?id=1' OR '1'='1",
            "GET /page?content=<script>alert(1)</script>",
            "GET /files?path=../../../etc/passwd"
        ]
        
        results = model.predict_batch(texts)
        
        assert len(results) == 4
        assert results[0][0] == "normal"
        assert results[1][0] == "sql_injection"
        assert results[2][0] == "xss"
        assert results[3][0] == "path_traversal"
    
    def test_model_stats(self, model):
        """测试模型统计"""
        # 执行一些推理
        model.predict("GET /api/users HTTP/1.1")
        model.predict("GET /api/users?id=1' OR '1'='1")
        
        stats = model.get_stats()
        
        assert stats['model_name'] == 'semantic-waf'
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
        model = SemanticWAFModel(model_config)
        # 不加载模型
        
        label, score, reason = model.predict("GET /api/users HTTP/1.1")
        
        assert label == "error"
        assert score == 0.0
        assert "not loaded" in reason.lower()

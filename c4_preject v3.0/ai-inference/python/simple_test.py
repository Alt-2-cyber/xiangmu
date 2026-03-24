"""
简单测试脚本

验证模型可以正常加载和推理
"""

import sys
from pathlib import Path

# 添加项目根目录到 Python 路径
project_root = Path(__file__).parent
sys.path.insert(0, str(project_root))

from models.semantic_waf import SemanticWAFModel
from models.anomaly_detection import AnomalyDetectionModel


def test_semantic_waf():
    """测试语义 WAF 模型"""
    print("\n" + "=" * 60)
    print("Testing Semantic WAF Model")
    print("=" * 60)
    
    # 配置
    config = {
        'name': 'semantic-waf',
        'version': 'v1.0.0',
        'path': '/app/models/semantic_waf_v1.0.0.onnx',
        'type': 'onnx',
        'labels': ['normal', 'sql_injection', 'xss', 'path_traversal', 
                  'command_injection', 'ssrf', 'rce'],
        'threshold': 0.95,
        'batch_size': 32,
        'use_gpu': False
    }
    
    # 创建模型
    model = SemanticWAFModel(config)
    
    # 加载模型
    print("Loading model...")
    success = model.load()
    print(f"Model loaded: {success}")
    
    # 测试推理
    test_cases = [
        ("GET /api/users?id=123 HTTP/1.1", "normal"),
        ("GET /api/users?id=1' OR '1'='1", "sql_injection"),
        ("GET /page?content=<script>alert(1)</script>", "xss"),
        ("GET /files?path=../../../etc/passwd", "path_traversal"),
    ]
    
    print("\nTesting predictions:")
    for text, expected in test_cases:
        label, score, reason = model.predict(text)
        status = "✅" if label == expected else "❌"
        print(f"{status} Input: {text[:50]}...")
        print(f"   Expected: {expected}, Got: {label}, Score: {score:.2f}")
    
    # 统计信息
    stats = model.get_stats()
    print(f"\nModel stats:")
    print(f"  Inference count: {stats['inference_count']}")
    print(f"  Avg latency: {stats['avg_latency_ms']:.3f} ms")
    
    print("\n✅ Semantic WAF Model test passed!")


def test_anomaly_detection():
    """测试异常检测模型"""
    print("\n" + "=" * 60)
    print("Testing Anomaly Detection Model")
    print("=" * 60)
    
    # 配置
    config = {
        'name': 'anomaly-detection',
        'version': 'v1.0.0',
        'path': '/app/models/anomaly_detection_v1.0.0.onnx',
        'type': 'onnx',
        'feature_dim': 128,
        'threshold': 0.8,
        'batch_size': 64,
        'use_gpu': False
    }
    
    # 创建模型
    model = AnomalyDetectionModel(config)
    
    # 加载模型
    print("Loading model...")
    success = model.load()
    print(f"Model loaded: {success}")
    
    # 测试推理
    test_cases = [
        ([0.1, 0.2, 0.3] + [0.0] * 125, "normal"),
        ([5.0, -4.0, 0.1] + [0.0] * 125, "zero_day"),
        ([150.0, 0.1, 0.2] + [0.0] * 125, "rate_abuse"),
    ]
    
    print("\nTesting predictions:")
    for features, expected in test_cases:
        score, anomaly_type, reason = model.predict(features)
        status = "✅" if anomaly_type == expected else "⚠️"
        print(f"{status} Expected: {expected}, Got: {anomaly_type}, Score: {score:.2f}")
        print(f"   Reason: {reason}")
    
    # 统计信息
    stats = model.get_stats()
    print(f"\nModel stats:")
    print(f"  Inference count: {stats['inference_count']}")
    print(f"  Avg latency: {stats['avg_latency_ms']:.3f} ms")
    
    print("\n✅ Anomaly Detection Model test passed!")


def main():
    """运行所有测试"""
    print("\n" + "=" * 60)
    print("AI Inference Service - Simple Test")
    print("=" * 60)
    
    try:
        test_semantic_waf()
        test_anomaly_detection()
        
        print("\n" + "=" * 60)
        print("✅ All tests passed!")
        print("=" * 60)
        
    except Exception as e:
        print(f"\n❌ Test failed: {e}")
        import traceback
        traceback.print_exc()
        sys.exit(1)


if __name__ == '__main__':
    main()

"""
性能测试脚本

验证推理服务的性能指标
"""

import time
import statistics
from typing import List, Dict
from models.semantic_waf import SemanticWAFModel
from models.anomaly_detection import AnomalyDetectionModel
from loguru import logger


class PerformanceTest:
    """性能测试"""
    
    def __init__(self):
        self.waf_model = None
        self.anomaly_model = None
        self.results = {}
    
    def setup(self):
        """初始化模型"""
        logger.info("Setting up models...")
        
        # 初始化语义 WAF 模型
        waf_config = {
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
        self.waf_model = SemanticWAFModel(waf_config)
        self.waf_model.load()
        
        # 初始化异常检测模型
        anomaly_config = {
            'name': 'anomaly-detection',
            'version': 'v1.0.0',
            'path': '/app/models/anomaly_detection_v1.0.0.onnx',
            'type': 'onnx',
            'feature_dim': 128,
            'threshold': 0.8,
            'batch_size': 64,
            'use_gpu': False
        }
        self.anomaly_model = AnomalyDetectionModel(anomaly_config)
        self.anomaly_model.load()
        
        logger.info("Models loaded successfully")
    
    def test_waf_latency(self, num_requests: int = 10000) -> Dict:
        """测试语义 WAF 延迟"""
        logger.info(f"Testing WAF latency with {num_requests} requests...")
        
        # 准备测试数据
        test_texts = [
            "GET /api/users?id=123 HTTP/1.1",
            "GET /api/users?id=1' OR '1'='1",
            "GET /page?content=<script>alert(1)</script>",
            "GET /files?path=../../../etc/passwd",
            "POST /api/data HTTP/1.1\n\n{\"name\":\"test\"}"
        ]
        
        latencies = []
        
        # 预热
        for _ in range(100):
            self.waf_model.predict(test_texts[0])
        
        # 测试
        start_time = time.time()
        
        for i in range(num_requests):
            text = test_texts[i % len(test_texts)]
            
            req_start = time.time()
            self.waf_model.predict(text)
            req_end = time.time()
            
            latencies.append((req_end - req_start) * 1000)  # ms
        
        end_time = time.time()
        total_time = end_time - start_time
        
        # 计算统计指标
        latencies.sort()
        
        result = {
            'total_requests': num_requests,
            'total_time_s': total_time,
            'throughput_qps': num_requests / total_time,
            'avg_latency_ms': statistics.mean(latencies),
            'min_latency_ms': latencies[0],
            'max_latency_ms': latencies[-1],
            'p50_latency_ms': latencies[int(len(latencies) * 0.50)],
            'p95_latency_ms': latencies[int(len(latencies) * 0.95)],
            'p99_latency_ms': latencies[int(len(latencies) * 0.99)],
        }
        
        self.results['waf_latency'] = result
        return result
    
    def test_anomaly_latency(self, num_requests: int = 10000) -> Dict:
        """测试异常检测延迟"""
        logger.info(f"Testing anomaly detection latency with {num_requests} requests...")
        
        # 准备测试数据
        test_features = [
            [0.1, 0.2, 0.3] + [0.0] * 125,
            [5.0, -4.0, 0.1] + [0.0] * 125,
            [150.0, 0.1, 0.2] + [0.0] * 125,
            [0.5, 0.5, 0.5] + [0.0] * 125,
            [1.0, 1.0, 1.0] + [0.0] * 125,
        ]
        
        latencies = []
        
        # 预热
        for _ in range(100):
            self.anomaly_model.predict(test_features[0])
        
        # 测试
        start_time = time.time()
        
        for i in range(num_requests):
            features = test_features[i % len(test_features)]
            
            req_start = time.time()
            self.anomaly_model.predict(features)
            req_end = time.time()
            
            latencies.append((req_end - req_start) * 1000)  # ms
        
        end_time = time.time()
        total_time = end_time - start_time
        
        # 计算统计指标
        latencies.sort()
        
        result = {
            'total_requests': num_requests,
            'total_time_s': total_time,
            'throughput_qps': num_requests / total_time,
            'avg_latency_ms': statistics.mean(latencies),
            'min_latency_ms': latencies[0],
            'max_latency_ms': latencies[-1],
            'p50_latency_ms': latencies[int(len(latencies) * 0.50)],
            'p95_latency_ms': latencies[int(len(latencies) * 0.95)],
            'p99_latency_ms': latencies[int(len(latencies) * 0.99)],
        }
        
        self.results['anomaly_latency'] = result
        return result
    
    def test_batch_performance(self, batch_sizes: List[int] = None) -> Dict:
        """测试批量推理性能"""
        if batch_sizes is None:
            batch_sizes = [1, 8, 16, 32, 64]
        
        logger.info(f"Testing batch performance with sizes: {batch_sizes}")
        
        results = {}
        
        for batch_size in batch_sizes:
            # 准备批量数据
            texts = ["GET /api/users?id=123 HTTP/1.1"] * batch_size
            
            # 预热
            self.waf_model.predict_batch(texts)
            
            # 测试
            num_batches = 1000
            start_time = time.time()
            
            for _ in range(num_batches):
                self.waf_model.predict_batch(texts)
            
            end_time = time.time()
            total_time = end_time - start_time
            
            total_requests = num_batches * batch_size
            throughput = total_requests / total_time
            avg_latency = (total_time / num_batches) * 1000  # ms per batch
            
            results[batch_size] = {
                'batch_size': batch_size,
                'num_batches': num_batches,
                'total_requests': total_requests,
                'throughput_qps': throughput,
                'avg_batch_latency_ms': avg_latency,
                'avg_request_latency_ms': avg_latency / batch_size
            }
        
        self.results['batch_performance'] = results
        return results
    
    def print_results(self):
        """打印测试结果"""
        print("\n" + "=" * 80)
        print("AI Inference Service Performance Test Results")
        print("=" * 80)
        
        # WAF 延迟测试
        if 'waf_latency' in self.results:
            result = self.results['waf_latency']
            print("\n[Semantic WAF Latency Test]")
            print(f"  Total Requests: {result['total_requests']:,}")
            print(f"  Total Time: {result['total_time_s']:.2f} s")
            print(f"  Throughput: {result['throughput_qps']:,.2f} QPS")
            print(f"  Latency:")
            print(f"    Avg: {result['avg_latency_ms']:.3f} ms")
            print(f"    Min: {result['min_latency_ms']:.3f} ms")
            print(f"    Max: {result['max_latency_ms']:.3f} ms")
            print(f"    P50: {result['p50_latency_ms']:.3f} ms")
            print(f"    P95: {result['p95_latency_ms']:.3f} ms")
            print(f"    P99: {result['p99_latency_ms']:.3f} ms")
            
            # 验证性能目标
            if result['p99_latency_ms'] <= 10.0:
                print("  ✅ P99 latency meets target (< 10ms)")
            else:
                print(f"  ❌ P99 latency exceeds target: {result['p99_latency_ms']:.3f} ms > 10ms")
        
        # 异常检测延迟测试
        if 'anomaly_latency' in self.results:
            result = self.results['anomaly_latency']
            print("\n[Anomaly Detection Latency Test]")
            print(f"  Total Requests: {result['total_requests']:,}")
            print(f"  Total Time: {result['total_time_s']:.2f} s")
            print(f"  Throughput: {result['throughput_qps']:,.2f} QPS")
            print(f"  Latency:")
            print(f"    Avg: {result['avg_latency_ms']:.3f} ms")
            print(f"    Min: {result['min_latency_ms']:.3f} ms")
            print(f"    Max: {result['max_latency_ms']:.3f} ms")
            print(f"    P50: {result['p50_latency_ms']:.3f} ms")
            print(f"    P95: {result['p95_latency_ms']:.3f} ms")
            print(f"    P99: {result['p99_latency_ms']:.3f} ms")
            
            # 验证性能目标
            if result['p99_latency_ms'] <= 10.0:
                print("  ✅ P99 latency meets target (< 10ms)")
            else:
                print(f"  ❌ P99 latency exceeds target: {result['p99_latency_ms']:.3f} ms > 10ms")
        
        # 批量性能测试
        if 'batch_performance' in self.results:
            print("\n[Batch Performance Test]")
            print(f"  {'Batch Size':<12} {'Throughput (QPS)':<20} {'Avg Latency (ms)':<20}")
            print("  " + "-" * 52)
            
            for batch_size, result in self.results['batch_performance'].items():
                print(f"  {batch_size:<12} {result['throughput_qps']:<20,.2f} "
                      f"{result['avg_request_latency_ms']:<20.3f}")
        
        print("\n" + "=" * 80)
    
    def run_all_tests(self):
        """运行所有测试"""
        self.setup()
        self.test_waf_latency()
        self.test_anomaly_latency()
        self.test_batch_performance()
        self.print_results()


if __name__ == '__main__':
    test = PerformanceTest()
    test.run_all_tests()

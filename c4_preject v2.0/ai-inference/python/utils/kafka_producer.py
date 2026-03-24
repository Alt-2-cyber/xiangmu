"""
Kafka 生产者服务

将推理结果发送到 Kafka
"""

import json
import time
from typing import Dict, Optional, List
from loguru import logger
from confluent_kafka import Producer, KafkaException
from dataclasses import dataclass


@dataclass
class InferenceResult:
    """推理结果"""
    request_id: str
    label: str
    score: float
    risk_level: str
    anomaly_type: str
    reason: str
    model_version: str
    timestamp: float
    processing_time_ms: float
    metadata: Dict


class KafkaProducerService:
    """Kafka 生产者服务"""
    
    def __init__(self, config: Dict):
        """
        初始化 Kafka 生产者
        
        Args:
            config: Kafka 配置
        """
        self.config = config
        self.enabled = config.get('enabled', False)
        self.topic = config.get('topic', 'inference-results')
        self.batch_size = config.get('batch_size', 100)
        self.linger_ms = config.get('linger_ms', 5)
        self.compression_type = config.get('compression_type', 'lz4')
        self.acks = config.get('acks', 1)
        
        self.producer: Optional[Producer] = None
        self.message_count = 0
        self.error_count = 0
        
        if self.enabled:
            self._init_producer()
        
        logger.info(f"KafkaProducerService initialized: enabled={self.enabled}, topic={self.topic}")
    
    def _init_producer(self):
        """初始化 Kafka 生产者"""
        try:
            bootstrap_servers = self.config.get('bootstrap_servers', 'localhost:9092')
            
            producer_config = {
                'bootstrap.servers': bootstrap_servers,
                'batch.size': self.batch_size,
                'linger.ms': self.linger_ms,
                'compression.type': self.compression_type,
                'acks': self.acks,
                'queue.buffering.max.messages': 10000,
                'message.send.max.retries': 3,
                'retry.backoff.ms': 100,
            }
            
            self.producer = Producer(producer_config)
            logger.info(f"Kafka producer initialized: {bootstrap_servers}")
            
        except Exception as e:
            logger.error(f"Failed to initialize Kafka producer: {e}")
            self.enabled = False
    
    def send_result(self, result: InferenceResult) -> bool:
        """
        发送推理结果
        
        Args:
            result: 推理结果
            
        Returns:
            是否成功
        """
        if not self.enabled or not self.producer:
            logger.debug("Kafka producer disabled, skipping send")
            return False
        
        try:
            # 构建消息
            message = {
                'request_id': result.request_id,
                'label': result.label,
                'score': result.score,
                'risk_level': result.risk_level,
                'anomaly_type': result.anomaly_type,
                'reason': result.reason,
                'model_version': result.model_version,
                'timestamp': result.timestamp,
                'processing_time_ms': result.processing_time_ms,
                'metadata': result.metadata,
                'sent_at': time.time()
            }
            
            # 序列化消息
            message_bytes = json.dumps(message).encode('utf-8')
            
            # 发送消息
            self.producer.produce(
                topic=self.topic,
                key=result.request_id.encode('utf-8'),
                value=message_bytes,
                callback=self._delivery_callback
            )
            
            self.message_count += 1
            
            # 定期刷新
            if self.message_count % 100 == 0:
                self.producer.flush(timeout=1.0)
            
            logger.debug(f"Sent inference result: request_id={result.request_id}")
            return True
            
        except KafkaException as e:
            logger.error(f"Kafka error: {e}")
            self.error_count += 1
            return False
        except Exception as e:
            logger.error(f"Failed to send result: {e}")
            self.error_count += 1
            return False
    
    def send_results_batch(self, results: List[InferenceResult]) -> int:
        """
        批量发送推理结果
        
        Args:
            results: 推理结果列表
            
        Returns:
            成功发送的数量
        """
        success_count = 0
        
        for result in results:
            if self.send_result(result):
                success_count += 1
        
        # 刷新所有消息
        if self.enabled and self.producer:
            self.producer.flush(timeout=5.0)
        
        return success_count
    
    def _delivery_callback(self, err, msg):
        """消息发送回调"""
        if err:
            logger.error(f"Message delivery failed: {err}")
            self.error_count += 1
        else:
            logger.debug(f"Message delivered: topic={msg.topic()}, "
                        f"partition={msg.partition()}, offset={msg.offset()}")
    
    def flush(self, timeout: float = 10.0):
        """刷新所有待发送消息"""
        if self.enabled and self.producer:
            remaining = self.producer.flush(timeout=timeout)
            if remaining > 0:
                logger.warning(f"{remaining} messages still pending after flush")
    
    def get_stats(self) -> Dict:
        """获取统计信息"""
        return {
            'enabled': self.enabled,
            'topic': self.topic,
            'message_count': self.message_count,
            'error_count': self.error_count,
            'success_rate': (self.message_count - self.error_count) / self.message_count 
                           if self.message_count > 0 else 0.0
        }
    
    def close(self):
        """关闭生产者"""
        if self.producer:
            self.flush(timeout=10.0)
            logger.info("Kafka producer closed")


class HighRiskResultHandler:
    """高风险结果处理器"""
    
    def __init__(self, kafka_producer: KafkaProducerService, config: Dict):
        """
        初始化高风险结果处理器
        
        Args:
            kafka_producer: Kafka 生产者
            config: 配置
        """
        self.kafka_producer = kafka_producer
        self.config = config
        self.high_risk_threshold = config.get('high_risk_threshold', 0.8)
        self.high_risk_levels = config.get('high_risk_levels', ['high', 'critical'])
        
        logger.info(f"HighRiskResultHandler initialized: threshold={self.high_risk_threshold}")
    
    def handle_result(self, result: InferenceResult) -> bool:
        """
        处理推理结果
        
        Args:
            result: 推理结果
            
        Returns:
            是否发送到 Kafka
        """
        # 检查是否为高风险
        is_high_risk = self._is_high_risk(result)
        
        if is_high_risk:
            # 发送到 Kafka
            success = self.kafka_producer.send_result(result)
            
            logger.warning(f"High risk detected: request_id={result.request_id}, "
                          f"label={result.label}, score={result.score}, "
                          f"risk_level={result.risk_level}")
            
            return success
        
        return False
    
    def _is_high_risk(self, result: InferenceResult) -> bool:
        """判断是否为高风险"""
        # 检查分数
        if result.score >= self.high_risk_threshold:
            return True
        
        # 检查风险等级
        if result.risk_level.lower() in self.high_risk_levels:
            return True
        
        # 检查异常类型
        if result.anomaly_type and result.anomaly_type != 'normal':
            return True
        
        return False

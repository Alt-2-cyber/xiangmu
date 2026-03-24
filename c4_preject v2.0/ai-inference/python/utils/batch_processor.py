"""
批量推理处理器

累积多个请求一起推理，提高 GPU 利用率
"""

import time
import threading
import queue
from typing import List, Dict, Callable, Optional, Tuple
from loguru import logger
from dataclasses import dataclass
from concurrent.futures import Future


@dataclass
class BatchRequest:
    """批量请求"""
    request_id: str
    data: any
    future: Future
    timestamp: float


class BatchProcessor:
    """批量推理处理器"""
    
    def __init__(
        self,
        predict_fn: Callable,
        max_batch_size: int = 32,
        max_wait_time_ms: int = 5,
        num_workers: int = 4
    ):
        """
        初始化批量处理器
        
        Args:
            predict_fn: 推理函数
            max_batch_size: 最大批量大小
            max_wait_time_ms: 最大等待时间（毫秒）
            num_workers: 工作线程数
        """
        self.predict_fn = predict_fn
        self.max_batch_size = max_batch_size
        self.max_wait_time = max_wait_time_ms / 1000.0  # 转换为秒
        self.num_workers = num_workers
        
        self.request_queue = queue.Queue()
        self.workers: List[threading.Thread] = []
        self.running = False
        self.stats = {
            'total_requests': 0,
            'total_batches': 0,
            'total_latency_ms': 0.0
        }
        self._lock = threading.Lock()
        
        logger.info(f"BatchProcessor initialized: batch_size={max_batch_size}, "
                   f"wait_time={max_wait_time_ms}ms, workers={num_workers}")
    
    def start(self):
        """启动批量处理器"""
        if self.running:
            logger.warning("BatchProcessor already running")
            return
        
        self.running = True
        
        # 启动工作线程
        for i in range(self.num_workers):
            worker = threading.Thread(
                target=self._worker_loop,
                name=f"BatchWorker-{i}",
                daemon=True
            )
            worker.start()
            self.workers.append(worker)
        
        logger.info(f"BatchProcessor started with {self.num_workers} workers")
    
    def stop(self):
        """停止批量处理器"""
        if not self.running:
            return
        
        self.running = False
        
        # 等待工作线程结束
        for worker in self.workers:
            worker.join(timeout=5)
        
        self.workers.clear()
        logger.info("BatchProcessor stopped")
    
    def predict(self, request_id: str, data: any) -> Future:
        """
        提交推理请求
        
        Args:
            request_id: 请求ID
            data: 输入数据
            
        Returns:
            Future: 异步结果
        """
        future = Future()
        request = BatchRequest(
            request_id=request_id,
            data=data,
            future=future,
            timestamp=time.time()
        )
        
        self.request_queue.put(request)
        
        with self._lock:
            self.stats['total_requests'] += 1
        
        return future
    
    def predict_sync(self, request_id: str, data: any, timeout: float = 10.0) -> any:
        """
        同步推理（等待结果）
        
        Args:
            request_id: 请求ID
            data: 输入数据
            timeout: 超时时间（秒）
            
        Returns:
            推理结果
        """
        future = self.predict(request_id, data)
        return future.result(timeout=timeout)
    
    def _worker_loop(self):
        """工作线程循环"""
        logger.debug(f"Worker started: {threading.current_thread().name}")
        
        while self.running:
            try:
                # 收集批量请求
                batch = self._collect_batch()
                
                if not batch:
                    continue
                
                # 执行批量推理
                self._process_batch(batch)
                
            except Exception as e:
                logger.error(f"Worker error: {e}")
        
        logger.debug(f"Worker stopped: {threading.current_thread().name}")
    
    def _collect_batch(self) -> List[BatchRequest]:
        """收集批量请求"""
        batch = []
        deadline = time.time() + self.max_wait_time
        
        while len(batch) < self.max_batch_size:
            remaining_time = deadline - time.time()
            
            if remaining_time <= 0:
                break
            
            try:
                # 等待请求或超时
                request = self.request_queue.get(timeout=remaining_time)
                batch.append(request)
            except queue.Empty:
                break
        
        return batch
    
    def _process_batch(self, batch: List[BatchRequest]):
        """处理批量请求"""
        if not batch:
            return
        
        start_time = time.time()
        
        try:
            # 提取数据
            request_ids = [req.request_id for req in batch]
            data_list = [req.data for req in batch]
            
            # 执行批量推理
            results = self.predict_fn(data_list)
            
            # 设置结果
            for req, result in zip(batch, results):
                req.future.set_result(result)
            
            # 更新统计
            latency_ms = (time.time() - start_time) * 1000
            with self._lock:
                self.stats['total_batches'] += 1
                self.stats['total_latency_ms'] += latency_ms
            
            logger.debug(f"Processed batch: size={len(batch)}, latency={latency_ms:.2f}ms")
            
        except Exception as e:
            logger.error(f"Batch processing failed: {e}")
            
            # 设置异常
            for req in batch:
                req.future.set_exception(e)
    
    def get_stats(self) -> Dict:
        """获取统计信息"""
        with self._lock:
            stats = dict(self.stats)
        
        if stats['total_batches'] > 0:
            stats['avg_batch_size'] = stats['total_requests'] / stats['total_batches']
            stats['avg_latency_ms'] = stats['total_latency_ms'] / stats['total_batches']
        else:
            stats['avg_batch_size'] = 0.0
            stats['avg_latency_ms'] = 0.0
        
        stats['queue_size'] = self.request_queue.qsize()
        
        return stats


class DynamicBatchProcessor(BatchProcessor):
    """动态批量处理器（根据负载自动调整批量大小）"""
    
    def __init__(
        self,
        predict_fn: Callable,
        min_batch_size: int = 8,
        max_batch_size: int = 64,
        max_wait_time_ms: int = 5,
        num_workers: int = 4,
        target_latency_ms: float = 10.0
    ):
        super().__init__(
            predict_fn,
            max_batch_size,
            max_wait_time_ms,
            num_workers
        )
        
        self.min_batch_size = min_batch_size
        self.target_latency_ms = target_latency_ms
        self.current_batch_size = max_batch_size
        self.latency_history: List[float] = []
        self.history_size = 100
    
    def _process_batch(self, batch: List[BatchRequest]):
        """处理批量请求（带动态调整）"""
        super()._process_batch(batch)
        
        # 动态调整批量大小
        self._adjust_batch_size()
    
    def _adjust_batch_size(self):
        """根据延迟动态调整批量大小"""
        with self._lock:
            if self.stats['total_batches'] == 0:
                return
            
            avg_latency = self.stats['total_latency_ms'] / self.stats['total_batches']
        
        # 记录延迟历史
        self.latency_history.append(avg_latency)
        if len(self.latency_history) > self.history_size:
            self.latency_history.pop(0)
        
        # 计算平均延迟
        recent_avg = sum(self.latency_history) / len(self.latency_history)
        
        # 调整批量大小
        if recent_avg > self.target_latency_ms * 1.2:
            # 延迟过高，减小批量大小
            self.current_batch_size = max(
                self.min_batch_size,
                int(self.current_batch_size * 0.9)
            )
        elif recent_avg < self.target_latency_ms * 0.8:
            # 延迟较低，增大批量大小
            self.current_batch_size = min(
                self.max_batch_size,
                int(self.current_batch_size * 1.1)
            )
        
        logger.debug(f"Adjusted batch size: {self.current_batch_size} "
                    f"(latency={recent_avg:.2f}ms, target={self.target_latency_ms}ms)")
    
    def _collect_batch(self) -> List[BatchRequest]:
        """收集批量请求（使用动态批量大小）"""
        batch = []
        deadline = time.time() + self.max_wait_time
        target_size = self.current_batch_size
        
        while len(batch) < target_size:
            remaining_time = deadline - time.time()
            
            if remaining_time <= 0:
                break
            
            try:
                request = self.request_queue.get(timeout=remaining_time)
                batch.append(request)
            except queue.Empty:
                break
        
        return batch

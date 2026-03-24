"""
模型版本管理器

管理模型版本、加载、卸载和热加载
"""

import time
import yaml
import threading
from typing import Dict, Optional
from pathlib import Path
from loguru import logger
from datetime import datetime

from models.semantic_waf import SemanticWAFModel
from models.anomaly_detection import AnomalyDetectionModel


class ModelRegistry:
    """模型注册表"""
    
    def __init__(self, config: Dict):
        self.config = config
        self.base_path = Path(config.get('base_path', '/app/models'))
        self.version_file = Path(config.get('version_file', '/app/models/versions.yaml'))
        self.auto_reload = config.get('auto_reload', False)
        self.reload_interval = config.get('reload_interval_s', 300)
        
        self.models: Dict[str, any] = {}
        self.model_configs: Dict[str, Dict] = {}
        self.load_times: Dict[str, datetime] = {}
        
        self._lock = threading.Lock()
        self._reload_thread: Optional[threading.Thread] = None
        self._stop_reload = threading.Event()
        
        logger.info(f"ModelRegistry initialized: base_path={self.base_path}")
    
    def register_model(self, model_name: str, model_config: Dict) -> bool:
        """注册模型配置"""
        try:
            with self._lock:
                self.model_configs[model_name] = model_config
                logger.info(f"Model registered: {model_name}")
                return True
        except Exception as e:
            logger.error(f"Failed to register model {model_name}: {e}")
            return False
    
    def load_model(self, model_name: str) -> bool:
        """加载模型"""
        try:
            if model_name not in self.model_configs:
                logger.error(f"Model {model_name} not registered")
                return False
            
            config = self.model_configs[model_name]
            model_type = config.get('type', 'onnx')
            
            # 根据模型类型创建实例
            if model_name == 'semantic_waf':
                model = SemanticWAFModel(config)
            elif model_name == 'anomaly_detection':
                model = AnomalyDetectionModel(config)
            else:
                logger.error(f"Unknown model type: {model_name}")
                return False
            
            # 加载模型
            if not model.load():
                logger.error(f"Failed to load model: {model_name}")
                return False
            
            with self._lock:
                self.models[model_name] = model
                self.load_times[model_name] = datetime.now()
            
            logger.info(f"Model loaded successfully: {model_name}")
            return True
            
        except Exception as e:
            logger.error(f"Failed to load model {model_name}: {e}")
            return False
    
    def unload_model(self, model_name: str) -> bool:
        """卸载模型"""
        try:
            with self._lock:
                if model_name not in self.models:
                    logger.warning(f"Model {model_name} not loaded")
                    return False
                
                model = self.models[model_name]
                model.unload()
                
                del self.models[model_name]
                if model_name in self.load_times:
                    del self.load_times[model_name]
            
            logger.info(f"Model unloaded: {model_name}")
            return True
            
        except Exception as e:
            logger.error(f"Failed to unload model {model_name}: {e}")
            return False
    
    def reload_model(self, model_name: str) -> bool:
        """重新加载模型"""
        logger.info(f"Reloading model: {model_name}")
        
        # 先卸载
        self.unload_model(model_name)
        
        # 再加载
        return self.load_model(model_name)
    
    def get_model(self, model_name: str):
        """获取模型实例"""
        with self._lock:
            return self.models.get(model_name)
    
    def get_model_version(self, model_name: str) -> Optional[str]:
        """获取模型版本"""
        model = self.get_model(model_name)
        if model:
            return model.model_version
        return None
    
    def get_all_models(self) -> Dict[str, any]:
        """获取所有模型"""
        with self._lock:
            return dict(self.models)
    
    def get_model_stats(self) -> Dict[str, Dict]:
        """获取所有模型统计信息"""
        stats = {}
        with self._lock:
            for name, model in self.models.items():
                stats[name] = model.get_stats()
        return stats
    
    def load_all_models(self) -> Dict[str, bool]:
        """加载所有注册的模型"""
        results = {}
        for model_name in self.model_configs:
            results[model_name] = self.load_model(model_name)
        return results
    
    def start_auto_reload(self):
        """启动自动重载线程"""
        if not self.auto_reload:
            return
        
        if self._reload_thread and self._reload_thread.is_alive():
            logger.warning("Auto reload thread already running")
            return
        
        self._stop_reload.clear()
        self._reload_thread = threading.Thread(target=self._auto_reload_worker, daemon=True)
        self._reload_thread.start()
        logger.info("Auto reload thread started")
    
    def stop_auto_reload(self):
        """停止自动重载线程"""
        if self._reload_thread:
            self._stop_reload.set()
            self._reload_thread.join(timeout=5)
            logger.info("Auto reload thread stopped")
    
    def _auto_reload_worker(self):
        """自动重载工作线程"""
        while not self._stop_reload.wait(self.reload_interval):
            try:
                # 检查模型文件是否有更新
                self._check_model_updates()
            except Exception as e:
                logger.error(f"Auto reload error: {e}")
    
    def _check_model_updates(self):
        """检查模型更新"""
        for model_name, config in self.model_configs.items():
            model_path = Path(config.get('path', ''))
            
            if not model_path.exists():
                continue
            
            # 检查文件修改时间
            mod_time = datetime.fromtimestamp(model_path.stat().st_mtime)
            load_time = self.load_times.get(model_name)
            
            if load_time and mod_time > load_time:
                logger.info(f"Model file updated: {model_name}, reloading...")
                self.reload_model(model_name)
    
    def load_versions_from_file(self) -> bool:
        """从版本文件加载模型版本信息"""
        try:
            if not self.version_file.exists():
                logger.warning(f"Version file not found: {self.version_file}")
                return False
            
            with open(self.version_file, 'r') as f:
                versions = yaml.safe_load(f)
            
            # 更新模型配置中的版本
            for model_name, version_info in versions.items():
                if model_name in self.model_configs:
                    self.model_configs[model_name]['version'] = version_info.get('version')
                    self.model_configs[model_name]['path'] = version_info.get('path')
            
            logger.info(f"Loaded versions from file: {self.version_file}")
            return True
            
        except Exception as e:
            logger.error(f"Failed to load versions: {e}")
            return False
    
    def save_versions_to_file(self) -> bool:
        """保存模型版本信息到文件"""
        try:
            versions = {}
            for model_name, model in self.models.items():
                versions[model_name] = {
                    'version': model.model_version,
                    'path': model.model_path,
                    'loaded_at': self.load_times[model_name].isoformat()
                }
            
            with open(self.version_file, 'w') as f:
                yaml.dump(versions, f, default_flow_style=False)
            
            logger.info(f"Saved versions to file: {self.version_file}")
            return True
            
        except Exception as e:
            logger.error(f"Failed to save versions: {e}")
            return False

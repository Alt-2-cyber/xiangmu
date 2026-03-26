"""
基于现有模型 API 的推理服务

支持调用 OpenAI、Claude、本地模型等 API 进行推理
"""

import time
import json
import requests
from typing import Dict, List, Tuple, Optional
from loguru import logger
from abc import ABC, abstractmethod


class BaseModelAPI(ABC):
    """模型 API 基类"""
    
    @abstractmethod
    def predict(self, text: str) -> Tuple[str, float, str]:
        """推理方法"""
        pass


class OpenAIModelAPI(BaseModelAPI):
    """OpenAI API 模型"""
    
    def __init__(self, config: Dict):
        self.api_key = config.get('api_key')
        self.model = config.get('model', 'gpt-4')
        self.api_url = config.get('api_url', 'https://api.openai.com/v1/chat/completions')
        self.max_tokens = config.get('max_tokens', 100)
        self.temperature = config.get('temperature', 0.1)
        
        logger.info(f"OpenAI API initialized: model={self.model}")
    
    def predict(self, text: str) -> Tuple[str, float, str]:
        """使用 OpenAI API 进行推理"""
        try:
            prompt = self._build_prompt(text)
            
            headers = {
                'Authorization': f'Bearer {self.api_key}',
                'Content-Type': 'application/json'
            }
            
            data = {
                'model': self.model,
                'messages': [
                    {'role': 'system', 'content': 'You are a security expert analyzing HTTP requests for malicious patterns.'},
                    {'role': 'user', 'content': prompt}
                ],
                'max_tokens': self.max_tokens,
                'temperature': self.temperature
            }
            
            response = requests.post(self.api_url, headers=headers, json=data, timeout=5)
            response.raise_for_status()
            
            result = response.json()
            content = result['choices'][0]['message']['content']
            
            return self._parse_response(content)
            
        except Exception as e:
            logger.error(f"OpenAI API error: {e}")
            return "error", 0.0, str(e)
    
    def _build_prompt(self, text: str) -> str:
        """构建提示词"""
        return f"""Analyze the following HTTP request for security threats:

{text}

Classify the request into one of these categories:
- normal: Safe request
- sql_injection: SQL injection attack
- xss: Cross-site scripting attack
- path_traversal: Path traversal attack
- command_injection: Command injection attack
- ssrf: Server-side request forgery
- rce: Remote code execution

Respond in JSON format:
{{"label": "category", "score": 0.0-1.0, "reason": "explanation"}}"""
    
    def _parse_response(self, content: str) -> Tuple[str, float, str]:
        """解析响应"""
        try:
            # 尝试提取 JSON
            if '{' in content and '}' in content:
                json_str = content[content.find('{'):content.rfind('}')+1]
                result = json.loads(json_str)
                return result['label'], result['score'], result['reason']
        except:
            pass
        
        # 默认返回
        return "normal", 0.5, content


class LocalModelAPI(BaseModelAPI):
    """本地模型 API（如 Ollama, vLLM）"""
    
    def __init__(self, config: Dict):
        self.api_url = config.get('api_url', 'http://localhost:11434/api/generate')
        self.model = config.get('model', 'llama2')
        self.timeout = config.get('timeout', 10)
        
        logger.info(f"Local API initialized: model={self.model}, url={self.api_url}")
    
    def predict(self, text: str) -> Tuple[str, float, str]:
        """使用本地模型 API 进行推理"""
        try:
            prompt = self._build_prompt(text)
            
            data = {
                'model': self.model,
                'prompt': prompt,
                'stream': False
            }
            
            response = requests.post(self.api_url, json=data, timeout=self.timeout)
            response.raise_for_status()
            
            result = response.json()
            content = result.get('response', '')
            
            return self._parse_response(content)
            
        except Exception as e:
            logger.error(f"Local API error: {e}")
            return "error", 0.0, str(e)
    
    def _build_prompt(self, text: str) -> str:
        """构建提示词"""
        return f"""Analyze this HTTP request for security threats. Classify as: normal, sql_injection, xss, path_traversal, command_injection, ssrf, or rce.

Request: {text}

Respond in JSON: {{"label": "category", "score": 0.0-1.0, "reason": "explanation"}}"""
    
    def _parse_response(self, content: str) -> Tuple[str, float, str]:
        """解析响应"""
        try:
            if '{' in content and '}' in content:
                json_str = content[content.find('{'):content.rfind('}')+1]
                result = json.loads(json_str)
                return result.get('label', 'normal'), result.get('score', 0.5), result.get('reason', '')
        except:
            pass
        
        return "normal", 0.5, content


class HuggingFaceAPI(BaseModelAPI):
    """Hugging Face Inference API"""
    
    def __init__(self, config: Dict):
        self.api_key = config.get('api_key')
        self.model = config.get('model', 'facebook/bart-large-mnli')
        self.api_url = f"https://api-inference.huggingface.co/models/{self.model}"
        
        logger.info(f"HuggingFace API initialized: model={self.model}")
    
    def predict(self, text: str) -> Tuple[str, float, str]:
        """使用 Hugging Face API 进行推理"""
        try:
            headers = {'Authorization': f'Bearer {self.api_key}'}
            
            # 使用零样本分类
            candidate_labels = [
                'normal request',
                'sql injection attack',
                'xss attack',
                'path traversal attack',
                'command injection attack',
                'ssrf attack',
                'remote code execution'
            ]
            
            data = {
                'inputs': text,
                'parameters': {'candidate_labels': candidate_labels}
            }
            
            response = requests.post(self.api_url, headers=headers, json=data, timeout=10)
            response.raise_for_status()
            
            result = response.json()
            
            # 解析结果
            if 'labels' in result and 'scores' in result:
                label = result['labels'][0]
                score = result['scores'][0]
                
                # 映射标签
                label_map = {
                    'normal request': 'normal',
                    'sql injection attack': 'sql_injection',
                    'xss attack': 'xss',
                    'path traversal attack': 'path_traversal',
                    'command injection attack': 'command_injection',
                    'ssrf attack': 'ssrf',
                    'remote code execution': 'rce'
                }
                
                return label_map.get(label, 'normal'), score, f"Classified as {label}"
            
            return "normal", 0.5, "Unable to classify"
            
        except Exception as e:
            logger.error(f"HuggingFace API error: {e}")
            return "error", 0.0, str(e)


class HybridModelAPI(BaseModelAPI):
    """混合模型 API（本地 + 云端）"""
    
    def __init__(self, config: Dict):
        self.local_api = LocalModelAPI(config.get('local', {}))
        self.cloud_api = None
        
        # 如果配置了云端 API，则初始化
        if config.get('openai', {}).get('api_key'):
            self.cloud_api = OpenAIModelAPI(config['openai'])
        elif config.get('huggingface', {}).get('api_key'):
            self.cloud_api = HuggingFaceAPI(config['huggingface'])
        
        self.use_cloud_threshold = config.get('use_cloud_threshold', 0.7)
        
        logger.info("Hybrid API initialized")
    
    def predict(self, text: str) -> Tuple[str, float, str]:
        """混合推理：先用本地模型，不确定时调用云端"""
        # 先用本地模型
        label, score, reason = self.local_api.predict(text)
        
        # 如果置信度低且有云端 API，则调用云端
        if score < self.use_cloud_threshold and self.cloud_api:
            logger.debug(f"Low confidence ({score}), using cloud API")
            cloud_label, cloud_score, cloud_reason = self.cloud_api.predict(text)
            
            # 如果云端置信度更高，使用云端结果
            if cloud_score > score:
                return cloud_label, cloud_score, f"Cloud: {cloud_reason}"
        
        return label, score, f"Local: {reason}"


class ModelAPIFactory:
    """模型 API 工厂"""
    
    @staticmethod
    def create(config: Dict) -> BaseModelAPI:
        """创建模型 API 实例"""
        api_type = config.get('type', 'local')
        
        if api_type == 'openai':
            return OpenAIModelAPI(config)
        elif api_type == 'huggingface':
            return HuggingFaceAPI(config)
        elif api_type == 'local':
            return LocalModelAPI(config)
        elif api_type == 'hybrid':
            return HybridModelAPI(config)
        else:
            logger.warning(f"Unknown API type: {api_type}, using local")
            return LocalModelAPI(config)

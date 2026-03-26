"""
智谱 AI (GLM) API 集成

支持 GLM-4, GLM-4-Flash 等模型
"""

import time
import json
import requests
from typing import Dict, List, Tuple, Optional, Generator
from loguru import logger


class ZhipuAIModel:
    """智谱 AI 模型"""
    
    def __init__(self, config: Dict):
        self.api_key = config.get('api_key')
        self.model = config.get('model', 'glm-4-flash')  # 默认使用 Flash 版本
        self.api_url = config.get('api_url', 'https://open.bigmodel.cn/api/paas/v4/chat/completions')
        self.max_tokens = config.get('max_tokens', 1024)
        self.temperature = config.get('temperature', 0.1)
        self.enable_thinking = config.get('enable_thinking', False)
        
        logger.info(f"Zhipu AI initialized: model={self.model}")
    
    def predict(self, text: str) -> Tuple[str, float, str]:
        """使用智谱 AI 进行推理"""
        try:
            headers = {
                'Content-Type': 'application/json',
                'Authorization': f'Bearer {self.api_key}'
            }
            
            # 构建请求
            data = {
                'model': self.model,
                'messages': [
                    {
                        'role': 'system',
                        'content': '你是一个安全专家，负责分析 HTTP 请求中的恶意模式。请准确识别攻击类型并给出置信度评分。'
                    },
                    {
                        'role': 'user',
                        'content': self._build_prompt(text)
                    }
                ],
                'max_tokens': self.max_tokens,
                'temperature': self.temperature
            }
            
            # 如果启用思维链
            if self.enable_thinking:
                data['thinking'] = {'type': 'enabled'}
            
            # 发送请求
            response = requests.post(
                self.api_url,
                headers=headers,
                json=data,
                timeout=10
            )
            response.raise_for_status()
            
            # 解析响应
            result = response.json()
            content = result['choices'][0]['message']['content']
            
            return self._parse_response(content)
            
        except Exception as e:
            logger.error(f"Zhipu AI API error: {e}")
            return "error", 0.0, str(e)
    
    def predict_stream(self, text: str) -> Generator[str, None, None]:
        """流式推理"""
        try:
            headers = {
                'Content-Type': 'application/json',
                'Authorization': f'Bearer {self.api_key}'
            }
            
            data = {
                'model': self.model,
                'messages': [
                    {
                        'role': 'system',
                        'content': '你是一个安全专家，负责分析 HTTP 请求中的恶意模式。'
                    },
                    {
                        'role': 'user',
                        'content': self._build_prompt(text)
                    }
                ],
                'stream': True,
                'max_tokens': self.max_tokens,
                'temperature': self.temperature
            }
            
            if self.enable_thinking:
                data['thinking'] = {'type': 'enabled'}
            
            response = requests.post(
                self.api_url,
                headers=headers,
                json=data,
                stream=True,
                timeout=30
            )
            response.raise_for_status()
            
            # 处理流式响应
            for line in response.iter_lines():
                if line:
                    line = line.decode('utf-8')
                    if line.startswith('data: '):
                        data_str = line[6:]
                        if data_str == '[DONE]':
                            break
                        try:
                            chunk = json.loads(data_str)
                            if 'choices' in chunk and len(chunk['choices']) > 0:
                                delta = chunk['choices'][0].get('delta', {})
                                content = delta.get('content', '')
                                if content:
                                    yield content
                        except json.JSONDecodeError:
                            continue
                            
        except Exception as e:
            logger.error(f"Zhipu AI stream error: {e}")
            yield f"Error: {str(e)}"
    
    def predict_batch(self, texts: List[str]) -> List[Tuple[str, float, str]]:
        """批量推理"""
        results = []
        for text in texts:
            result = self.predict(text)
            results.append(result)
            # 避免触发速率限制
            time.sleep(0.1)
        return results
    
    def _build_prompt(self, text: str) -> str:
        """构建提示词"""
        return f"""请分析以下 HTTP 请求是否存在安全威胁：

{text}

请按以下格式分类：
- normal: 正常请求
- sql_injection: SQL 注入攻击
- xss: 跨站脚本攻击 (XSS)
- path_traversal: 路径遍历攻击
- command_injection: 命令注入攻击
- ssrf: 服务端请求伪造 (SSRF)
- rce: 远程代码执行

请以 JSON 格式回复：
{{"label": "分类", "score": 0.0-1.0, "reason": "详细说明"}}

只返回 JSON，不要其他内容。"""
    
    def _parse_response(self, content: str) -> Tuple[str, float, str]:
        """解析响应"""
        try:
            # 尝试提取 JSON
            if '{' in content and '}' in content:
                json_str = content[content.find('{'):content.rfind('}')+1]
                result = json.loads(json_str)
                
                label = result.get('label', 'normal')
                score = float(result.get('score', 0.5))
                reason = result.get('reason', '')
                
                # 验证标签
                valid_labels = [
                    'normal', 'sql_injection', 'xss',
                    'path_traversal', 'command_injection',
                    'ssrf', 'rce'
                ]
                
                if label not in valid_labels:
                    label = 'normal'
                
                # 验证分数
                score = max(0.0, min(1.0, score))
                
                return label, score, reason
                
        except Exception as e:
            logger.warning(f"Failed to parse response: {e}")
        
        # 默认返回
        return "normal", 0.5, content
    
    def analyze_request(self, method: str, uri: str, headers: Dict, body: str = "") -> Tuple[str, float, str]:
        """分析完整的 HTTP 请求"""
        # 构建完整的请求文本
        request_text = f"{method} {uri}\n"
        for key, value in headers.items():
            request_text += f"{key}: {value}\n"
        if body:
            request_text += f"\n{body}"
        
        return self.predict(request_text)


class ZhipuAIAnomalyDetector:
    """智谱 AI 异常检测"""
    
    def __init__(self, config: Dict):
        self.model = ZhipuAIModel(config)
    
    def detect(self, features: List[float], feature_names: List[str] = None) -> Tuple[float, str, str]:
        """检测异常"""
        # 构建特征描述
        if feature_names:
            feature_desc = "\n".join([
                f"{name}: {value}" 
                for name, value in zip(feature_names, features[:len(feature_names)])
            ])
        else:
            feature_desc = "\n".join([
                f"feature_{i}: {value}" 
                for i, value in enumerate(features[:10])
            ])
        
        prompt = f"""分析以下时序特征数据，判断是否存在异常行为：

{feature_desc}

请判断异常类型：
- normal: 正常行为
- zero_day: 未知攻击模式
- behavioral: 行为异常
- rate_abuse: 频率滥用
- data_exfiltration: 数据泄露
- brute_force: 暴力破解

以 JSON 格式回复：
{{"score": 0.0-1.0, "type": "异常类型", "reason": "说明"}}"""
        
        try:
            headers = {
                'Content-Type': 'application/json',
                'Authorization': f'Bearer {self.model.api_key}'
            }
            
            data = {
                'model': self.model.model,
                'messages': [
                    {'role': 'user', 'content': prompt}
                ],
                'max_tokens': 256,
                'temperature': 0.1
            }
            
            response = requests.post(
                self.model.api_url,
                headers=headers,
                json=data,
                timeout=10
            )
            response.raise_for_status()
            
            result = response.json()
            content = result['choices'][0]['message']['content']
            
            # 解析结果
            if '{' in content and '}' in content:
                json_str = content[content.find('{'):content.rfind('}')+1]
                parsed = json.loads(json_str)
                
                score = float(parsed.get('score', 0.0))
                anomaly_type = parsed.get('type', 'normal')
                reason = parsed.get('reason', '')
                
                return score, anomaly_type, reason
                
        except Exception as e:
            logger.error(f"Anomaly detection error: {e}")
        
        return 0.0, "normal", "Detection failed"


# 使用示例
if __name__ == '__main__':
    # 配置
    config = {
        'api_key': 'b9ab86a79c6a4c81884d63afcfef3e67.tKfAuSYWPNhx6RyL',
        'model': 'glm-4-flash',  # 或 'glm-4' 更强大
        'max_tokens': 256,
        'temperature': 0.1
    }
    
    # 创建模型
    model = ZhipuAIModel(config)
    
    # 测试推理
    test_requests = [
        "GET /api/users?id=123 HTTP/1.1",
        "GET /api/users?id=1' OR '1'='1",
        "GET /page?content=<script>alert(1)</script>",
        "GET /files?path=../../../etc/passwd"
    ]
    
    print("\n" + "=" * 60)
    print("智谱 AI 安全检测测试")
    print("=" * 60)
    
    for req in test_requests:
        label, score, reason = model.predict(req)
        print(f"\n请求: {req[:50]}...")
        print(f"结果: {label} (置信度: {score:.2f})")
        print(f"原因: {reason}")

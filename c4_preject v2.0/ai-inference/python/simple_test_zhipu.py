"""
最简单的智谱 AI 测试
"""

import requests
import json

# 你的 API Key
API_KEY = "b9ab86a79c6a4c81884d63afcfef3e67.tKfAuSYWPNhx6RyL"

# API 地址
URL = "https://open.bigmodel.cn/api/paas/v4/chat/completions"

# 测试请求
def test_zhipu():
    print("=" * 60)
    print("智谱 AI API 连接测试")
    print("=" * 60)
    
    # 准备请求数据
    headers = {
        "Content-Type": "application/json",
        "Authorization": f"Bearer {API_KEY}"
    }
    
    data = {
        "model": "glm-4-flash",
        "messages": [
            {
                "role": "user",
                "content": "你好，请回复'测试成功'"
            }
        ]
    }
    
    print("\n正在连接智谱 AI...")
    
    try:
        # 发送请求
        response = requests.post(URL, headers=headers, json=data, timeout=10)
        
        # 检查状态码
        if response.status_code == 200:
            result = response.json()
            content = result['choices'][0]['message']['content']
            
            print("\n[成功] API 连接正常！")
            print(f"模型回复: {content}")
            print(f"使用的模型: {result['model']}")
            print(f"Token 使用: {result['usage']}")
            return True
        else:
            print(f"\n[失败] HTTP 错误: {response.status_code}")
            print(f"错误信息: {response.text}")
            return False
            
    except requests.exceptions.Timeout:
        print("\n[失败] 连接超时")
        return False
    except requests.exceptions.ConnectionError:
        print("\n[失败] 网络连接错误")
        return False
    except Exception as e:
        print(f"\n[失败] 发生错误: {e}")
        return False

# 测试安全检测
def test_security():
    print("\n" + "=" * 60)
    print("安全检测功能测试")
    print("=" * 60)
    
    headers = {
        "Content-Type": "application/json",
        "Authorization": f"Bearer {API_KEY}"
    }
    
    # SQL 注入测试
    data = {
        "model": "glm-4-flash",
        "messages": [
            {
                "role": "user",
                "content": "分析这个请求是否是攻击：GET /api/users?id=1' OR '1'='1\n\n如果是攻击，请说明攻击类型。"
            }
        ],
        "max_tokens": 100
    }
    
    print("\n正在检测 SQL 注入...")
    
    try:
        response = requests.post(URL, headers=headers, json=data, timeout=10)
        
        if response.status_code == 200:
            result = response.json()
            content = result['choices'][0]['message']['content']
            
            print("\n[成功] 检测功能正常！")
            print(f"检测结果: {content}")
            return True
        else:
            print(f"\n[失败] HTTP 错误: {response.status_code}")
            return False
            
    except Exception as e:
        print(f"\n[失败] 发生错误: {e}")
        return False

if __name__ == "__main__":
    # 测试基本连接
    success1 = test_zhipu()
    
    # 测试安全检测
    if success1:
        success2 = test_security()
    
    print("\n" + "=" * 60)
    if success1:
        print("[OK] 智谱 AI 可以正常调用！")
        print("[OK] 你可以开始使用它进行安全检测了")
    else:
        print("[ERROR] API 调用失败，请检查网络或 API Key")
    print("=" * 60)

"""
智谱 AI 快速测试脚本
"""

import sys
sys.path.insert(0, '.')

from models.zhipu_ai import ZhipuAIModel

# 配置智谱 AI
config = {
    'api_key': 'b9ab86a79c6a4c81884d63afcfef3e67.tKfAuSYWPNhx6RyL',
    'model': 'glm-4-flash',
    'max_tokens': 256,
    'temperature': 0.1
}

# 创建模型
print("正在初始化智谱 AI...")
model = ZhipuAIModel(config)
print("初始化完成！\n")

# 测试用例
test_cases = [
    ("GET /api/users?id=123 HTTP/1.1", "正常请求"),
    ("GET /api/users?id=1' OR '1'='1", "SQL 注入"),
    ("GET /page?content=<script>alert(1)</script>", "XSS 攻击"),
    ("GET /files?path=../../../etc/passwd", "路径遍历"),
    ("GET /ping?host=localhost | cat /etc/passwd", "命令注入"),
]

print("=" * 70)
print("智谱 AI 安全检测测试")
print("=" * 70)

for request, description in test_cases:
    print(f"\n【{description}】")
    print(f"请求: {request[:60]}...")
    
    label, score, reason = model.predict(request)
    
    # 显示结果
    status = "[!]" if label != "normal" else "[OK]"
    print(f"{status} 结果: {label}")
    print(f"   置信度: {score:.2f}")
    print(f"   原因: {reason[:100]}...")

print("\n" + "=" * 70)
print("测试完成！")
print("=" * 70)

#!/usr/bin/env python3
"""
JWT Token 生成工具
"""

import hashlib
import base64
import json
import time
import hmac

def generate_secret_key():
    """生成随机 Secret Key"""
    import secrets
    return base64.b64encode(secrets.token_bytes(32)).decode('utf-8')

def generate_token(user_id, role, secret, expiration_hours=24):
    """生成 JWT Token"""
    # Header
    header = {
        "alg": "HS256",
        "typ": "JWT"
    }
    
    # Payload
    now = int(time.time())
    payload = {
        "sub": user_id,
        "role": role,
        "iat": now,
        "exp": now + (expiration_hours * 3600)
    }
    
    # Base64 编码
    header_b64 = base64.urlsafe_b64encode(
        json.dumps(header).encode()
    ).decode().rstrip('=')
    
    payload_b64 = base64.urlsafe_b64encode(
        json.dumps(payload).encode()
    ).decode().rstrip('=')
    
    # 签名
    message = f"{header_b64}.{payload_b64}"
    signature = hmac.new(
        secret.encode(),
        message.encode(),
        hashlib.sha256
    ).digest()
    signature_b64 = base64.urlsafe_b64encode(signature).decode().rstrip('=')
    
    return f"{message}.{signature_b64}"

if __name__ == "__main__":
    print("=" * 60)
    print("JWT Token 生成工具")
    print("=" * 60)
    print()
    
    # 生成随机 Secret Key
    secret = generate_secret_key()
    print("1. 随机生成的 Secret Key:")
    print(f"   {secret}")
    print()
    
    # 使用默认 Secret Key
    default_secret = "omnitrust-default-secret-key-please-change-in-production-environment-256bits"
    print("2. 默认 Secret Key:")
    print(f"   {default_secret}")
    print()
    
    # 生成测试 Token
    token = generate_token("user-001", "admin", default_secret)
    print("3. 测试 Token:")
    print(f"   {token}")
    print()
    
    # 使用说明
    print("=" * 60)
    print("使用说明:")
    print("=" * 60)
    print()
    print("1. 设置环境变量:")
    print("   export JWT_SECRET=\"your-secret-key\"")
    print()
    print("2. 使用 Token 访问 API:")
    print("   curl http://localhost:8080/api/v1/policies \\")
    print("     -H \"Authorization: Bearer <token>\"")
    print()
    print("3. 在浏览器中访问:")
    print("   http://localhost:8080/actuator/health")
    print()

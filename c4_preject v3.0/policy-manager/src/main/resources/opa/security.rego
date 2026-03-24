# OPA 策略 - 安全决策引擎
package security

# ==================== 默认决策 ====================

# 默认允许
default decision = {"action": "ALLOW", "reason": "Default allow"}

# 决策结果
decision = result {
    not deny
    result := {
        "action": "ALLOW",
        "reason": "No deny rules matched"
    }
}

decision = result {
    deny[msg]
    result := {
        "action": "BLOCK",
        "reason": msg,
        "policy_id": "default_deny"
    }
}

# ==================== 黑名单规则 ====================

# IP 黑名单
blacklist_ips = {
    "192.168.1.100",
    "10.0.0.50",
    "172.16.0.100"
}

deny[msg] {
    input.source_ip in blacklist_ips
    msg := sprintf("IP %s is in blacklist", [input.source_ip])
}

# 用户黑名单
blacklist_users = {
    "attacker",
    "malicious_user"
}

deny[msg] {
    input.user_id in blacklist_users
    msg := sprintf("User %s is in blacklist", [input.user_id])
}

# ==================== 白名单规则 ====================

# IP 白名单（优先级最高）
whitelist_ips = {
    "127.0.0.1",
    "10.0.0.1"
}

allow {
    input.source_ip in whitelist_ips
}

# ==================== WAF 规则 ====================

# WAF 置信度阈值
waf_threshold = 0.8

# 检测到的攻击类型
attack_types = {
    "sql_injection",
    "xss",
    "path_traversal",
    "command_injection",
    "ssrf",
    "rce"
}

# WAF 规则 - 高置信度攻击直接阻断
deny[msg] {
    input.attack_type in attack_types
    input.confidence >= waf_threshold
    msg := sprintf("WAF: %s attack detected (confidence: %.2f)", [input.attack_type, input.confidence])
}

# WAF 规则 - 中等置信度进入沙箱模式
sandbox[msg] {
    input.attack_type in attack_types
    input.confidence >= 0.5
    input.confidence < waf_threshold
    msg := sprintf("WAF: Potential %s attack, entering sandbox mode", [input.attack_type])
}

# ==================== 限流规则 ====================

# 限流阈值（每分钟请求数）
rate_limit_threshold = 100

# 限流规则（需要外部计数器支持）
deny[msg] {
    rate_exceeded[input.source_ip]
    msg := sprintf("Rate limit exceeded for IP %s", [input.source_ip])
}

# ==================== 路径规则 ====================

# 敏感路径
sensitive_paths = {
    "/admin",
    "/config",
    "/debug",
    "/metrics"
}

# 敏感路径访问控制
deny[msg] {
    path := sensitive_paths[_]
    startswith(input.uri, path)
    not input.user_id == "admin"
    msg := sprintf("Access to sensitive path %s denied", [input.uri])
}

# ==================== 方法规则 ====================

# 危险方法
dangerous_methods = {
    "DELETE",
    "PUT",
    "PATCH"
}

# 危险方法需要特殊权限
deny[msg] {
    input.method in dangerous_methods
    not input.user_id == "admin"
    msg := sprintf("Method %s requires admin privileges", [input.method])
}

# ==================== 组合规则 ====================

# 多重攻击检测
deny[msg] {
    input.attack_type in attack_types
    input.method in dangerous_methods
    msg := sprintf("Multiple attack indicators: %s attack with %s method", [input.attack_type, input.method])
}

# ==================== 沙箱模式 ====================

# 沙箱决策
decision = result {
    not deny
    sandbox[msg]
    result := {
        "action": "SANDBOX",
        "reason": msg,
        "policy_id": "sandbox_mode"
    }
}

# ==================== 辅助函数 ====================

# 检查字符串是否包含子串
contains(str, substr) {
    indexof(str, substr) >= 0
}

# 检查路径是否以指定前缀开头
startswith(str, prefix) {
    prefix == substring(str, 0, count(prefix))
}

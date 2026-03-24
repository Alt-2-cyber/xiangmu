package com.omnitrust.attack.model;

/**
 * 攻击类型
 */
public enum AttackType {
    /**
     * SQL 注入
     */
    SQL_INJECTION,

    /**
     * XSS 攻击
     */
    XSS,

    /**
     * 路径遍历
     */
    PATH_TRAVERSAL,

    /**
     * 命令注入
     */
    COMMAND_INJECTION,

    /**
     * SSRF
     */
    SSRF,

    /**
     * XXE
     */
    XXE,

    /**
     * Prompt 注入
     */
    PROMPT_INJECTION,

    /**
     * LDAP 注入
     */
    LDAP_INJECTION,

    /**
     * 自定义
     */
    CUSTOM
}

package com.galaxy.sso.enums;

import lombok.Getter;

/**
 * 认证类型枚举
 *
 * @author liyy
 * @date: 2026/5/6 15:50
 * @since 0.0.1
 */
@Getter
public enum AuthType {

    /**
     * 登录认证
     */
    LOGIN("login", "登录"),

    /**
     * 票据验证
     */
    VALIDATE("validate", "票据验证"),

    /**
     * 登出
     */
    LOGOUT("logout", "登出"),

    /**
     * OAuth2授权确认
     */
    CONSENT("consent", "授权确认");

    private final String code;
    private final String desc;

    AuthType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

}

package com.galaxy.sso.domain.dto;

import com.galaxy.common.core.domain.model.PasswordLoginBody;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SSO统一登录请求体
 * 继承 PasswordLoginBody（包含 username、password、clientId、grantType、code、uuid）
 *
 * @author galaxy
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SsoLoginBody extends PasswordLoginBody {

    // ========== CAS模式参数 ==========
    /**
     * CAS服务URL
     */
    private String service;

    // ========== OAuth2模式参数 ==========
    /**
     * OAuth2客户端ID
     * 注意：与父类 clientId 区分
     * - clientId: Sa-Token 客户端（如 pc、app）
     * - oauthClientId: OAuth2 协议的 client_id
     */
    private String oauthClientId;

    /**
     * OAuth2重定向URI
     */
    private String redirectUri;

    /**
     * OAuth2授权范围
     */
    private String scope;

    /**
     * OAuth2状态参数
     */
    private String state;
}
package com.galaxy.sso.domain.dto;

import lombok.Data;

/**
 * OAuth2授权确认请求
 *
 * @author galaxy
 */
@Data
public class ConsentRequest {

    /**
     * OAuth2客户端ID
     */
    private String oauthClientId;

    /**
     * 重定向URI
     */
    private String redirectUri;

    /**
     * 授权范围
     */
    private String scope;

    /**
     * 状态参数
     */
    private String state;

    /**
     * 是否同意授权
     */
    private Boolean approved;
}
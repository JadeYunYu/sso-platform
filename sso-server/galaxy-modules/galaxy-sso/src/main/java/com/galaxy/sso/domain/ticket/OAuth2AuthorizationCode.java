package com.galaxy.sso.domain.ticket;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * OAuth2 授权码
 *
 * @author galaxy
 */
@Data
public class OAuth2AuthorizationCode implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 授权码
     */
    private String code;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 客户端ID
     */
    private String clientId;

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
     * nonce（OIDC）
     */
    private String nonce;

    /**
     * 认证级别
     */
    private String authLevel;

    /**
     * 关联的TGT ID
     */
    private String tgtId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 是否已使用
     */
    private Boolean used = false;

    /**
     * 是否已过期
     */
    public boolean isExpired() {
        return expireTime != null && LocalDateTime.now().isAfter(expireTime);
    }

    /**
     * 是否可用
     */
    public boolean isAvailable() {
        return !isExpired() && !used;
    }

}
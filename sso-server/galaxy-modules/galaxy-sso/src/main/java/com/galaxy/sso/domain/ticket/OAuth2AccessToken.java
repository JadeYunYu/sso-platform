package com.galaxy.sso.domain.ticket;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * OAuth2 Access Token
 *
 * @author galaxy
 */
@Data
public class OAuth2AccessToken implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Token唯一标识
     */
    private String tokenId;

    /**
     * Access Token值
     */
    private String accessToken;

    /**
     * Refresh Token值
     */
    private String refreshToken;

    /**
     * ID Token值（OIDC）
     */
    private String idToken;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 客户端ID
     */
    private String clientId;

    /**
     * 授权范围
     */
    private String scope;

    /**
     * Token类型
     */
    private String tokenType = "Bearer";

    /**
     * 有效期（秒）
     */
    private Long expiresIn;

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
     * 撤销时间
     */
    private LocalDateTime revokeTime;

    /**
     * IP地址
     */
    private String ipAddress;

    /**
     * 是否已过期
     */
    public boolean isExpired() {
        return expireTime != null && LocalDateTime.now().isAfter(expireTime);
    }

    /**
     * 是否已撤销
     */
    public boolean isRevoked() {
        return revokeTime != null;
    }

    /**
     * 是否可用
     */
    public boolean isAvailable() {
        return !isExpired() && !isRevoked();
    }

}
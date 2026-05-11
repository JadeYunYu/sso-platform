package com.galaxy.sso.domain.ticket;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Proxy Ticket (PT)
 * 代理票据，一次性使用
 * 用于代理应用代表用户访问目标后端服务
 *
 * @author galaxy
 */
@Data
public class ProxyTicket implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * PT ID (PT-{uuid})
     */
    private String id;

    /**
     * 关联的PGT ID
     */
    private String pgtId;

    /**
     * 关联的TGT ID（通过PGT间接关联）
     */
    private String tgtId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 目标服务URL（要访问的后端服务）
     */
    private String targetServiceUrl;

    /**
     * 代理应用服务URL（发起代理请求的应用）
     */
    private String proxyServiceUrl;

    /**
     * 目标服务应用ID
     */
    private Long appId;

    /**
     * 目标服务应用编码
     */
    private String appCode;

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
     * 使用时间
     */
    private LocalDateTime usedTime;

    /**
     * 是否已过期
     */
    public boolean isExpired() {
        return expireTime != null && LocalDateTime.now().isAfter(expireTime);
    }

    /**
     * 是否可用（未过期且未使用）
     */
    public boolean isAvailable() {
        return !isExpired() && !Boolean.TRUE.equals(used);
    }

}
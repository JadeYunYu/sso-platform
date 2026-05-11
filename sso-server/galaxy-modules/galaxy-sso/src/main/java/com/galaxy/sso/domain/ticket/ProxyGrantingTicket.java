package com.galaxy.sso.domain.ticket;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Proxy Granting Ticket (PGT)
 * 代理授权凭证，关联TGT
 * 用于代理应用获取代理票据(PT)访问后端服务
 *
 * @author galaxy
 */
@Data
public class ProxyGrantingTicket implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * PGT ID (PGT-{uuid})
     */
    private String id;

    /**
     * PGTIOU (PGTIOU-{uuid}) - 用于回调传递PGT
     */
    private String pgtIou;

    /**
     * 关联的TGT ID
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
     * 代理应用服务URL
     */
    private String serviceUrl;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用编码
     */
    private String appCode;

    /**
     * 已发放的PT列表
     */
    private Set<String> proxyTickets = new HashSet<>();

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 最后访问时间
     */
    private LocalDateTime lastAccessTime;

    /**
     * 是否已过期
     */
    public boolean isExpired() {
        return expireTime != null && LocalDateTime.now().isAfter(expireTime);
    }

    /**
     * 添加已发放的PT
     */
    public void addProxyTicket(String ptId) {
        if (this.proxyTickets == null) {
            this.proxyTickets = new HashSet<>();
        }
        this.proxyTickets.add(ptId);
    }

    /**
     * 移除已使用的PT
     */
    public void removeProxyTicket(String ptId) {
        if (this.proxyTickets != null) {
            this.proxyTickets.remove(ptId);
        }
    }

}
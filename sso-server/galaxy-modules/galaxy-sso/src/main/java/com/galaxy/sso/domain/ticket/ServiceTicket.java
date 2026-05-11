package com.galaxy.sso.domain.ticket;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Service Ticket (ST)
 * 服务票据，一次性使用
 *
 * @author galaxy
 */
@Data
public class ServiceTicket implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * ST ID
     */
    private String id;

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
     * 服务URL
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
     * 是否可用
     */
    public boolean isAvailable() {
        return !isExpired() && !used;
    }

}
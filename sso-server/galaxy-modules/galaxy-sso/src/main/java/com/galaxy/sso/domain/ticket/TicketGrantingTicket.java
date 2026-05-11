package com.galaxy.sso.domain.ticket;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Ticket Granting Ticket (TGT)
 * 登录票据，存储用户会话信息
 *
 * @author galaxy
 */
@Data
public class TicketGrantingTicket implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * TGT ID
     */
    private String id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 用户类型（用于构造 Sa-Token loginId）
     */
    private String userType;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 部门ID
     */
    private Long deptId;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 认证级别
     */
    private String authLevel;

    /**
     * 认证方式列表
     */
    private Set<String> authMethods = new HashSet<>();

    /**
     * 已发放的ST列表
     */
    private Set<String> serviceTickets = new HashSet<>();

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
     * 添加已发放的ST
     */
    public void addServiceTicket(String stId) {
        this.serviceTickets.add(stId);
    }

    /**
     * 移除已使用的ST
     */
    public void removeServiceTicket(String stId) {
        this.serviceTickets.remove(stId);
    }

}
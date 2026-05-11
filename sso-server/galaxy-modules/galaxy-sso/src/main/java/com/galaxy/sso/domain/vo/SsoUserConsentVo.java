package com.galaxy.sso.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户授权确认记录视图对象
 *
 * @author galaxy
 */
@Data
@AutoMapper(target = com.galaxy.sso.domain.SsoUserConsent.class)
public class SsoUserConsentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 记录ID
     */
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 客户端ID
     */
    private String clientId;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 授权范围
     */
    private String scopes;

    /**
     * 状态：0有效 1已撤销
     */
    private String status;

    /**
     * 授权时间
     */
    private LocalDateTime consentTime;

    /**
     * 过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 撤销时间
     */
    private LocalDateTime revokeTime;

    /**
     * 授权时的IP地址
     */
    private String ipaddr;

}
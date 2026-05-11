package com.galaxy.sso.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户授权确认记录对象 sso_user_consent
 *
 * @author galaxy
 */
@Data
@TableName("sso_user_consent")
public class SsoUserConsent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 记录ID
     */
    @TableId(value = "id", type = IdType.AUTO)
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
     * OAuth2客户端ID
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

    /**
     * 授权时的User-Agent
     */
    private String userAgent;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

}
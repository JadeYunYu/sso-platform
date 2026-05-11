package com.galaxy.sso.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SSO认证日志视图对象 sso_auth_log
 *
 * @author galaxy
 */
@Data
@AutoMapper(target = com.galaxy.sso.domain.SsoAuthLog.class)
public class SsoAuthLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日志ID
     */
    private Long id;

    // ========== 用户信息 ==========

    private Long userId;
    private String username;
    private String realName;
    private Long deptId;
    private String deptName;

    // ========== 应用信息 ==========

    private Long appId;
    private String appCode;
    private String appName;

    // ========== 认证信息 ==========

    private String authType;
    private String protocol;
    private String authLevel;

    // ========== 票据信息 ==========

    private String tgtId;
    private String ticketId;
    private String scope;

    // ========== 请求信息 ==========

    private String serviceUrl;
    private String ipaddr;
    private String loginLocation;
    private String browser;
    private String os;
    private String deviceType;

    // ========== 结果信息 ==========

    private String status;
    private String errorCode;
    private String errorMsg;

    // ========== 时间信息 ==========

    private LocalDateTime authTime;
    private Integer durationMs;

}
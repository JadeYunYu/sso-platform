package com.galaxy.sso.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SSO认证日志对象 sso_auth_log
 *
 * @author galaxy
 */
@Data
@TableName("sso_auth_log")
public class SsoAuthLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日志ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    // ========== 用户信息 ==========

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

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

    // ========== 应用信息 ==========

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用编码
     */
    private String appCode;

    /**
     * 应用名称
     */
    private String appName;

    // ========== 认证信息 ==========

    /**
     * 认证类型：login/validate/logout/consent
     */
    private String authType;

    /**
     * 协议：cas/oauth2/direct
     */
    private String protocol;

    /**
     * 认证级别：L1/L2/L3
     */
    private String authLevel;

    // ========== 票据信息 ==========

    /**
     * TGT ID
     */
    private String tgtId;

    /**
     * ST/Code ID
     */
    private String ticketId;

    /**
     * OAuth2授权范围
     */
    private String scope;

    // ========== 请求信息 ==========

    /**
     * CAS服务URL
     */
    private String serviceUrl;

    /**
     * IP地址
     */
    private String ipaddr;

    /**
     * 登录地点
     */
    private String loginLocation;

    /**
     * 浏览器
     */
    private String browser;

    /**
     * 操作系统
     */
    private String os;

    /**
     * 设备类型
     */
    private String deviceType;

    // ========== 结果信息 ==========

    /**
     * 状态：0成功 1失败
     */
    private String status;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 错误消息
     */
    private String errorMsg;

    // ========== 时间信息 ==========

    /**
     * 认证时间
     */
    private LocalDateTime authTime;

    /**
     * 耗时（毫秒）
     */
    private Integer durationMs;

}
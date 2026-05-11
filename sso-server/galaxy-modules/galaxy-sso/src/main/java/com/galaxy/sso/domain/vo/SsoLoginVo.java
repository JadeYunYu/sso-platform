package com.galaxy.sso.domain.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.galaxy.system.domain.vo.LoginVo;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SSO统一登录返回
 * 继承 LoginVo，添加 CAS/OAuth2 相关字段
 *
 * @author galaxy
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SsoLoginVo extends LoginVo {

    /**
     * 登录模式：direct/cas/oauth2
     */
    private String loginMode;

    /**
     * TGT ID（所有模式返回）
     */
    private String tgtId;

    // ========== CAS模式字段 ==========
    /**
     * Service Ticket
     */
    private String ticket;

    /**
     * 重定向URL（CAS/OAuth2模式返回）
     */
    private String redirectUrl;

    // ========== OAuth2模式字段 ==========
    /**
     * 授权码
     */
    private String code;

    /**
     * 是否需要授权确认
     */
    private Boolean needConsent;

    /**
     * 客户端名称（授权确认时显示）
     */
    private String clientName;

    /**
     * 授权范围
     */
    private String scope;
}